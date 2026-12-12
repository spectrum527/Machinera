package com.machinera.mhera.api.crop;

import static com.machinera.mhera.api.crop.CropData.*;

import com.machinera.mhera.crop.CropGenomeCodec;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;

/**
 * Immutable per-server crop definitions. Construct a complete candidate before publishing it. Each
 * operation should keep the same instance until commit, even if a reload finishes meanwhile.
 */
public final class CropCatalog {
    private static final AtomicLong NEXT_REVISION = new AtomicLong();
    private final long revision = NEXT_REVISION.incrementAndGet();
    private final Map<String, Map<String, Map<String, Object>>> declarations;
    private final Map<String, CropDefinition> species;
    private final Map<String, FrameDefinition> frames;
    private final Map<String, TraitDefinition> traits;
    private final Map<String, CropTraits> codecs = new TreeMap<>();
    private final Map<String, CropGenome> defaults = new HashMap<>();
    private final Map<String, CropDefinition> seedIndex = new TreeMap<>();
    private final Map<Integer, List<String>> tierPool = new HashMap<>();
    private final CropCareRecipes care;
    final Map<String, Plant> plants = new HashMap<>();
    final List<CropModifier> modifiers;
    final List<java.util.function.BiConsumer<CropContext, String>> observers;
    final CropRules rules;
    private final List<String> missing = new ArrayList<>();

    /**
     * Loads resolved resources keyed as {@code namespace:category/path}, without a suffix. Resource
     * files override provider defaults. Invalid declarations reject this entire candidate. Missing
     * optional providers are recorded in {@link #unresolved()} and may return on reload.
     */
    public static CropCatalog load(Map<String, Map<String, Object>> files, String profile) {
        return new CropCatalog(files, profile, CropRegistrar.snapshot());
    }

    private CropCatalog(
            Map<String, Map<String, Object>> files, String profile, CropRegistrar registry) {
        modifiers = List.copyOf(registry.modifiers.values());
        observers = List.copyOf(registry.observers.values());
        var merged = new TreeMap<>(registry.defaults);
        merged.putAll(files);
        var sections = new LinkedHashMap<String, Map<String, Map<String, Object>>>();
        CATEGORIES.forEach(category -> sections.put(category, new TreeMap<>()));
        merged.forEach(
                (path, raw) -> {
                    int colon = id(path).indexOf(':');
                    int slash = path.indexOf('/', colon);
                    if (slash < 0 || !sections.containsKey(path.substring(colon + 1, slash)))
                        throw new IllegalArgumentException(
                                "Unknown crop resource category in " + path);
                    var key = path.substring(0, colon + 1) + path.substring(slash + 1);
                    try {
                        var entry = freeze(raw);
                        number(entry.get("schema"), "schema", 1, 1);
                        sections.get(path.substring(colon + 1, slash)).put(key, entry);
                    } catch (RuntimeException e) {
                        throw invalid(path, e);
                    }
                });
        sections.replaceAll((category, items) -> Collections.unmodifiableMap(items));
        declarations = Collections.unmodifiableMap(sections);
        traits =
                parse(
                        "traits",
                        (key, data) -> {
                            var codec = new CropTraits(key, data, registry);
                            codecs.put(key, codec);
                            if (!codec.available)
                                missing.add(
                                        key + " requires trait type " + codec.definition.type());
                            return codec.definition;
                        });
        frames =
                parse(
                        "frames",
                        (key, data) -> {
                            var material = id(string(data, "material", "mhera:crop_stick"));
                            var second = id(string(object(data, "crossing"), "second", material));
                            var soil = object(data, "soil");
                            if (soil.containsKey("block")) id(string(soil, "block", null));
                            if (soil.containsKey("tag")) id(string(soil, "tag", null));
                            return new FrameDefinition(
                                    key, data, material, second, object(data, "appearance"));
                        });
        species = parse("species", (key, data) -> parseSpecies(key, data, registry));
        tierPool.replaceAll((tier, ids) -> List.copyOf(ids));
        care = CropCareRecipes.parse(data("care"));
        rules = new CropRules(this, registry, id(profile), missing);
    }

    private CropDefinition parseSpecies(
            String key, Map<String, Object> data, CropRegistrar registry) {
        int stages = number(data.get("stages"), "stages", 1, 65536);
        int tier = integer(data, "tier", 1, 0, 65535);
        var traitKeys = strings(data, "traits");
        if (Set.copyOf(traitKeys).size() != traitKeys.size()) throw bad("traits", "distinct IDs");
        int scans = integer(data, "scan_levels", 4, 1, 255);
        var values = new TreeMap<String, String>();
        boolean available = true;
        for (String trait : traitKeys) {
            var codec = codecs.get(id(trait));
            if (codec == null || !codec.available) {
                available = false;
                missing.add(key + " requires trait " + trait);
            } else {
                values.put(trait, codec.definition.defaultValue());
                scans = Math.max(scans, codec.definition.visibleAt());
            }
        }
        var genome = new CropGenome(values);
        // Fail this reload before an oversized default could reach a world save or an item packet.
        CropGenomeCodec.encode(new CropGenomeCodec.Seed(key, genome, scans));
        defaults.put(key, genome);
        boolean weed = bool(data, "weed", false);
        var growth = object(data, "growth");
        var harvest = object(data, "harvest");
        var plant = new Plant(growth, harvest, stages - 1);
        plants.put(key, plant);
        if (!known(growth, "growth", key, registry.growth)
                || !known(harvest, "harvest", key, registry.harvest)
                || !known(object(data, "inheritance"), "inheritance", key, registry.inheritance))
            available = false;
        String defaultKey = "crop." + key.replace(':', '.');
        var crop =
                new CropDefinition(
                        key,
                        stages - 1,
                        tier,
                        strings(data, "seeds"),
                        traitKeys,
                        data,
                        string(data, "name_key", defaultKey),
                        object(data, "appearance"),
                        weed,
                        available,
                        scans);
        for (var seed : crop.seeds()) {
            id(seed.startsWith("#") ? seed.substring(1) : seed);
            var other = seedIndex.putIfAbsent(seed, crop);
            if (other != null)
                throw new IllegalArgumentException(
                        "Seed " + seed + " already used by " + other.id());
        }
        if (bool(data, "tier_pool", false) && !weed && available) {
            for (int target = tier - 1; target <= tier + 1; target++) {
                tierPool.computeIfAbsent(target, ignored -> new ArrayList<>()).add(key);
            }
        }
        return crop;
    }

    private boolean known(
            Map<String, Object> spec, String stage, String speciesId, Map<String, ?> providers) {
        if (!spec.containsKey("algorithm")) return true;
        var algorithm = id(string(spec, "algorithm", null));
        if (!providers.containsKey(algorithm)) {
            missing.add(speciesId + " requires " + stage + " algorithm " + algorithm);
            return false;
        }
        return true;
    }

    static IllegalArgumentException invalid(String path, RuntimeException error) {
        return new IllegalArgumentException(path + ": " + error.getMessage(), error);
    }

    private <T> Map<String, T> parse(
            String category, java.util.function.BiFunction<String, Map<String, Object>, T> parser) {
        var parsed = new LinkedHashMap<String, T>();
        data(category)
                .forEach(
                        (key, raw) -> {
                            try {
                                parsed.put(key, parser.apply(key, raw));
                            } catch (RuntimeException e) {
                                throw invalid(category + "/" + key, e);
                            }
                        });
        return Collections.unmodifiableMap(parsed);
    }

    /** Process-local revision, suitable for rejecting a stale action preview. */
    public long revision() {
        return revision;
    }

    /** Resolved, recursively immutable declarations for one category, keyed by full ID. */
    public Map<String, Map<String, Object>> data(String category) {
        return declarations.getOrDefault(category, Map.of());
    }

    /** All species in stable ID order, including species waiting for missing dependencies. */
    public Map<String, CropDefinition> species() {
        return species;
    }

    /** Returns the species, or null when its definition is missing. */
    public CropDefinition species(String id) {
        return species.get(id);
    }

    /** All declared frame types. */
    public Map<String, FrameDefinition> frames() {
        return frames;
    }

    /** Returns the frame, or null when its definition is missing. */
    public FrameDefinition frame(String id) {
        return frames.get(id);
    }

    /** True when the frame is declared and all of its pinned algorithms could be bound. */
    public boolean frameAvailable(String id) {
        return frames.containsKey(id) && !rules.unavailableFrames.contains(id);
    }

    /** All declared trait types and their presentation constraints. */
    public Map<String, TraitDefinition> traits() {
        return traits;
    }

    /** Returns the trait, or null when its definition is missing. */
    public TraitDefinition trait(String id) {
        return traits.get(id);
    }

    /** Prevalidated, indexed care definitions. */
    public CropCareRecipes care() {
        return care;
    }

    /** Exact planting material lookup. Absent entries return null. */
    public CropDefinition bySeed(String id) {
        return seedIndex.get(id);
    }

    /** Prefer exact materials, then query declared seed tags deterministically. */
    public CropDefinition bySeed(String id, Predicate<String> tagged) {
        var direct = bySeed(id);
        if (direct != null) return direct;
        for (var entry : seedIndex.entrySet()) {
            var name = entry.getKey();
            if (name.startsWith("#") && tagged.test(name.substring(1))) return entry.getValue();
        }
        return null;
    }

    /** The declared defaults for a new planting. A missing species has no defaults. */
    public CropGenome defaultGenome(String id) {
        return defaults.getOrDefault(id, CropGenome.EMPTY);
    }

    /** Whether all declared traits can be read without discarding incompatible saved values. */
    public boolean available(String id, CropGenome genome) {
        var definition = species(id);
        if (definition == null || !definition.available() || genome == null) return false;
        for (String key : definition.traits()) {
            var saved = genome.values().get(key);
            if (saved != null) {
                try {
                    if (!codecs.get(key).accepts(saved)) return false;
                } catch (IllegalArgumentException ex) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Canonicalize newly generated offspring, leaving existing seed and plot data untouched. */
    CropGenome offspring(CropDefinition species, CropGenome genome) {
        var values = new TreeMap<String, String>();
        var fallback = defaultGenome(species.id()).values();
        for (String id : species.traits()) {
            String value = genome.values().get(id);
            values.put(id, value == null ? fallback.get(id) : codecs.get(id).canonical(value));
        }
        if (values.equals(genome.values())) return genome;
        return new CropGenome(values);
    }

    /** Missing-provider diagnostics for the host. These do not invalidate unrelated definitions. */
    public List<String> unresolved() {
        return List.copyOf(missing);
    }

    List<String> candidates(int targetTier) {
        return tierPool.getOrDefault(targetTier, List.of());
    }

    CropTraits codec(String id) {
        return codecs.get(id);
    }

    /** Compiled built-in growth and harvest settings. */
    static final class Plant {
        final int minLight, maxLight, points, regrow;
        final String support, supportTag;
        final boolean scaleGain;
        final List<HarvestResult.Output> outputs;

        Plant(Map<String, Object> growth, Map<String, Object> harvest, int maxAge) {
            minLight = integer(growth, "min_light", 9, 0, 15);
            maxLight = integer(growth, "max_light", 15, minLight, 15);
            points = integer(growth, "points", 20, 1, Integer.MAX_VALUE);
            support = growth.containsKey("support") ? id(string(growth, "support", null)) : null;
            supportTag =
                    growth.containsKey("support_tag")
                            ? id(string(growth, "support_tag", null))
                            : null;
            regrow = integer(harvest, "regrow_stage", Math.max(0, maxAge / 2 - 1), 0, maxAge);
            scaleGain = bool(harvest, "scale_gain", false);
            var items = new ArrayList<HarvestResult.Output>();
            for (var entry : array(harvest, "outputs")) {
                var item = object(entry, "outputs");
                items.add(
                        new HarvestResult.Output(
                                string(item, "item", null), integer(item, "count", 1, 1, 4096)));
            }
            outputs = List.copyOf(items);
        }
    }
}
