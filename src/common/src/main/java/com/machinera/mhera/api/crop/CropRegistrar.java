package com.machinera.mhera.api.crop;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * A per-provider staging area for {@link
 * com.machinera.mhera.api.MachineraExtensionProvider#registerCrops}. Registration runs once at
 * startup. Factories run when a catalog compiles its data, and the resulting algorithms must not
 * mutate the world or retain live game objects.
 */
public final class CropRegistrar {
    /** Parses immutable parameters into a behavior for one catalog revision. */
    @FunctionalInterface
    public interface Factory<T> {
        /** Fail with an IllegalArgumentException for malformed parameters. */
        T create(Map<String, Object> parameters);
    }

    /** A complete growth algorithm. */
    @FunctionalInterface
    public interface Growth {
        /** Evaluate the current plant, including proposed changes to care and growth state. */
        GrowthResult evaluate(CropContext context, CropRandom random);
    }

    /** A complete replacement for trigger, parent choice, species selection and inheritance. */
    @FunctionalInterface
    public interface Breeding {
        /** Return {@link BreedingResult#NONE} when this attempt produces no plant. */
        BreedingResult evaluate(CropContext context, CropRandom random);
    }

    /** Inheritance delegated to by a breeding algorithm. */
    @FunctionalInterface
    public interface Inheritance {
        /** Compute a new genome for the target using any number of parents. */
        CropGenome inherit(
                CropContext context, List<PlotSnapshot> parents, String target, CropRandom random);
    }

    /** A side-effect-free harvest algorithm. */
    @FunctionalInterface
    public interface Harvest {
        /** Compute all drops and the post-harvest stage for this operation once. */
        HarvestResult evaluate(CropContext context, boolean broken, CropRandom random);
    }

    /** Validation and canonical text representation for an addon-defined genetic type. */
    @FunctionalInterface
    public interface TraitCodec {
        /** Return the normalized value or reject it with an IllegalArgumentException. */
        String canonical(Map<String, Object> definition, String value);
    }

    private static CropRegistrar installed = builtins();

    private static CropRegistrar builtins() {
        var builtins = new CropRegistrar("mhera");
        CropEngine.install(builtins);
        return builtins;
    }

    final Map<String, Factory<Growth>> growth = new TreeMap<>();
    final Map<String, Factory<Breeding>> breeding = new TreeMap<>();
    final Map<String, Factory<Inheritance>> inheritance = new TreeMap<>();
    final Map<String, Factory<Harvest>> harvest = new TreeMap<>();
    final Map<String, Factory<Predicate<CropContext>>> conditions = new TreeMap<>();
    final Map<String, TraitCodec> types = new TreeMap<>();
    final Map<String, CropModifier> modifiers = new TreeMap<>();
    final Map<String, BiConsumer<CropContext, String>> observers = new TreeMap<>();
    final Map<String, Map<String, Object>> defaults = new TreeMap<>();
    private final Map<String, String> owners = new TreeMap<>();
    private final String owner;
    private boolean closed;

    private CropRegistrar(String owner) {
        this.owner = Objects.requireNonNull(owner);
    }

    /** Register a named condition type for rule predicates. */
    public void condition(String id, Factory<Predicate<CropContext>> factory) {
        add("condition", conditions, id, factory);
    }

    /** Register a named genetic type. */
    public void traitType(String id, TraitCodec codec) {
        if (List.of(
                        "mhera:int",
                        "mhera:decimal",
                        "mhera:float",
                        "mhera:bool",
                        "mhera:boolean",
                        "mhera:enum")
                .contains(id))
            throw new IllegalArgumentException("Cannot redefine built-in trait type " + id);
        add("trait type", types, id, codec);
    }

    /** Register a growth factory, selected by its full algorithm ID. */
    public void growth(String id, Factory<Growth> factory) {
        add("growth", growth, id, factory);
    }

    /** Register a breeding factory, selected by its full algorithm ID. */
    public void breeding(String id, Factory<Breeding> factory) {
        add("breeding", breeding, id, factory);
    }

    /** Register an inheritance factory, selected by its full algorithm ID. */
    public void inheritance(String id, Factory<Inheritance> factory) {
        add("inheritance", inheritance, id, factory);
    }

    /** Register a harvest factory, selected by its full algorithm ID. */
    public void harvest(String id, Factory<Harvest> factory) {
        add("harvest", harvest, id, factory);
    }

    /** Register one composable modifier. */
    public void modifier(String id, CropModifier modifier) {
        add("modifier", modifiers, id, modifier);
    }

    /** Register an observer notified by the host only after a successful commit. */
    public void observer(String id, BiConsumer<CropContext, String> observer) {
        add("observer", observers, id, observer);
    }

    /** Contribute a declarative default. A data resource for this category and ID overrides it. */
    public void defaults(String category, String id, Map<String, Object> data) {
        if (!CropData.CATEGORIES.contains(category))
            throw new IllegalArgumentException("Unknown crop category " + category);
        int colon = CropData.id(id).indexOf(':');
        add(
                "definition",
                defaults,
                id.substring(0, colon + 1) + category + "/" + id.substring(colon + 1),
                CropData.freeze(data));
    }

    private <T> void add(String kind, Map<String, T> entries, String id, T value) {
        if (closed) throw new IllegalStateException("Crop registration is closed");
        String key = kind + " " + CropData.id(id);
        Objects.requireNonNull(value);
        if (owners.putIfAbsent(key, owner) != null)
            throw new IllegalArgumentException("Duplicate " + key + " in " + owner);
        entries.put(id, value);
    }

    /** Collects one provider's contributions and publishes all or none of the batch. */
    public static void register(String owner, Consumer<CropRegistrar> provider) {
        var staging = new CropRegistrar(owner);
        try {
            provider.accept(staging);
        } finally {
            staging.closed = true;
        }
        synchronized (CropRegistrar.class) {
            for (var key : staging.owners.keySet()) {
                var existing = installed.owners.get(key);
                if (existing != null)
                    throw new IllegalArgumentException(
                            "Duplicate " + key + " from " + existing + " and " + owner);
            }
            installed.copyFrom(staging);
        }
    }

    static CropRegistrar snapshot() {
        synchronized (CropRegistrar.class) {
            var result = new CropRegistrar("snapshot");
            result.copyFrom(installed);
            result.closed = true;
            return result;
        }
    }

    private void copyFrom(CropRegistrar source) {
        growth.putAll(source.growth);
        breeding.putAll(source.breeding);
        inheritance.putAll(source.inheritance);
        harvest.putAll(source.harvest);
        conditions.putAll(source.conditions);
        types.putAll(source.types);
        modifiers.putAll(source.modifiers);
        observers.putAll(source.observers);
        defaults.putAll(source.defaults);
        owners.putAll(source.owners);
    }

    /** Reset only for isolated tests; existing catalogs retain their own behavior snapshots. */
    public static synchronized void resetForTest() {
        installed = builtins();
    }
}
