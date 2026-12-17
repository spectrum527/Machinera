package com.machinera.mhera.industrial;

import com.machinera.mhera.content.ChemicalReactionRecipe;
import com.machinera.mhera.content.ChemicalReactionRecipes;
import com.machinera.mhera.content.CompatMaterialVisibility;
import com.machinera.mhera.content.MheraDataRecipes;
import com.machinera.mhera.content.MheraDataRecipes.BlastFurnaceEntry;
import com.machinera.mhera.content.MheraDataRecipes.ChemicalSprayEntry;
import com.machinera.mhera.content.MheraDataRecipes.ElectrolyzerEntry;
import com.machinera.mhera.content.MheraDataRecipes.FermenterEntry;
import com.machinera.mhera.content.MheraDataRecipes.UuAmplifierEntry;
import com.machinera.mhera.content.PortableSprayRegistry;
import com.machinera.mhera.content.RecipePresenceFilter;
import com.machinera.mhera.content.ThermalProcessRegistry;
import com.machinera.mhera.content.UuValues;
import java.io.IOException;
import java.io.InputStream;
import java.net.JarURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loader-neutral coordinator for Machinera's bundled startup preload and server datapack reload of
 * {@code data/<ns>/chemical_reaction/*.json} and {@code data/<ns>/mhera_recipes/<category>/*.json}
 * for {@link MheraDataRecipes#ALL_CATEGORIES}.
 *
 * <p>All optional cross-mod recipes are parsed and pruned once at load/reload time via {@link
 * RecipePresenceFilter}, leaving zero dead recipes and zero per-tick filtering overhead.
 */
public final class MheraRecipeLoader {
    /** Dynamic owner namespace for Machinera's own reloadable workshop recipes. */
    public static final String DATAPACK_OWNER = "mhera:datapack";

    private static final Logger LOG = LoggerFactory.getLogger(MheraRecipeLoader.class);
    private static volatile RawBundle lastBundle;

    /** Parsed pre-pruning snapshot retained for fast in-memory re-pruning after tag updates. */
    public record RawBundle(
            List<ChemicalReactionRecipe> chemicalReactions,
            List<ElectrolyzerEntry> electrolyzer,
            List<FermenterEntry> fermenter,
            List<BlastFurnaceEntry> blastFurnace,
            List<ChemicalSprayEntry> chemicalSpray,
            List<UuAmplifierEntry> uuAmplifier,
            List<CompatMaterialVisibility.Rule> processing) {
        /** Copies all recipe lists defensively. */
        public RawBundle {
            chemicalReactions =
                    chemicalReactions == null ? List.of() : List.copyOf(chemicalReactions);
            electrolyzer = electrolyzer == null ? List.of() : List.copyOf(electrolyzer);
            fermenter = fermenter == null ? List.of() : List.copyOf(fermenter);
            blastFurnace = blastFurnace == null ? List.of() : List.copyOf(blastFurnace);
            chemicalSpray = chemicalSpray == null ? List.of() : List.copyOf(chemicalSpray);
            uuAmplifier = uuAmplifier == null ? List.of() : List.copyOf(uuAmplifier);
            processing = processing == null ? List.of() : List.copyOf(processing);
        }
    }

    private MheraRecipeLoader() {}

    /**
     * Parses raw JSON texts collected from mod bundles or a datapack {@code ResourceManager} into a
     * {@link RawBundle}, logging and skipping any malformed individual entries.
     */
    public static RawBundle parseBundle(
            Map<String, String> chemicalJson,
            Map<String, Map<String, String>> mheraRecipesByCategory) {
        var chemical = new ArrayList<ChemicalReactionRecipe>();
        if (chemicalJson != null) {
            for (var entry : chemicalJson.entrySet()) {
                try {
                    chemical.add(
                            ChemicalReactionRecipes.parseJson(entry.getKey(), entry.getValue()));
                } catch (IllegalArgumentException ex) {
                    LOG.warn(
                            "Skipping invalid chemical reaction recipe {}: {}",
                            entry.getKey(),
                            ex.getMessage());
                }
            }
        }
        var electrolyzer = new ArrayList<ElectrolyzerEntry>();
        for (var entry :
                entriesFor(mheraRecipesByCategory, MheraDataRecipes.CATEGORY_ELECTROLYZER)) {
            try {
                electrolyzer.add(
                        MheraDataRecipes.parseElectrolyzer(entry.getKey(), entry.getValue()));
            } catch (IllegalArgumentException ex) {
                LOG.warn(
                        "Skipping invalid electrolyzer recipe {}: {}",
                        entry.getKey(),
                        ex.getMessage());
            }
        }
        var fermenter = new ArrayList<FermenterEntry>();
        for (var entry : entriesFor(mheraRecipesByCategory, MheraDataRecipes.CATEGORY_FERMENTER)) {
            try {
                fermenter.add(MheraDataRecipes.parseFermenter(entry.getKey(), entry.getValue()));
            } catch (IllegalArgumentException ex) {
                LOG.warn(
                        "Skipping invalid fermenter recipe {}: {}",
                        entry.getKey(),
                        ex.getMessage());
            }
        }
        var blastFurnace = new ArrayList<BlastFurnaceEntry>();
        for (var entry :
                entriesFor(mheraRecipesByCategory, MheraDataRecipes.CATEGORY_BLAST_FURNACE)) {
            try {
                blastFurnace.add(
                        MheraDataRecipes.parseBlastFurnace(entry.getKey(), entry.getValue()));
            } catch (IllegalArgumentException ex) {
                LOG.warn(
                        "Skipping invalid blast furnace recipe {}: {}",
                        entry.getKey(),
                        ex.getMessage());
            }
        }
        var chemicalSpray = new ArrayList<ChemicalSprayEntry>();
        for (var entry :
                entriesFor(mheraRecipesByCategory, MheraDataRecipes.CATEGORY_CHEMICAL_SPRAY)) {
            try {
                chemicalSpray.add(
                        MheraDataRecipes.parseChemicalSpray(entry.getKey(), entry.getValue()));
            } catch (IllegalArgumentException ex) {
                LOG.warn(
                        "Skipping invalid chemical spray recipe {}: {}",
                        entry.getKey(),
                        ex.getMessage());
            }
        }
        var uuAmplifier = new ArrayList<UuAmplifierEntry>();
        for (var entry :
                entriesFor(mheraRecipesByCategory, MheraDataRecipes.CATEGORY_UU_AMPLIFIER)) {
            try {
                uuAmplifier.add(
                        MheraDataRecipes.parseUuAmplifier(entry.getKey(), entry.getValue()));
            } catch (IllegalArgumentException ex) {
                LOG.warn(
                        "Skipping invalid UU amplifier recipe {}: {}",
                        entry.getKey(),
                        ex.getMessage());
            }
        }
        var processing = new ArrayList<CompatMaterialVisibility.Rule>();
        for (String category : CompatMaterialVisibility.MACHINES) {
            for (var entry : entriesFor(mheraRecipesByCategory, category)) {
                try {
                    processing.add(
                            MheraDataRecipes.parseProcessing(
                                    category, entry.getKey(), entry.getValue()));
                } catch (IllegalArgumentException ex) {
                    LOG.warn(
                            "Skipping invalid {} recipe {}: {}",
                            category,
                            entry.getKey(),
                            ex.getMessage());
                }
            }
        }
        return new RawBundle(
                chemical,
                electrolyzer,
                fermenter,
                blastFurnace,
                chemicalSpray,
                uuAmplifier,
                processing);
    }

    /**
     * Prunes {@code bundle} once against {@code filter} and atomically updates all Machinera
     * data-driven recipe registries without disturbing built-in or programmatic addon recipes.
     */
    public static synchronized void applyBundle(RawBundle bundle, RecipePresenceFilter filter) {
        if (bundle == null) {
            return;
        }
        var processing =
                CompatMaterialVisibility.resolve(
                        filter == null ? RecipePresenceFilter.ALLOW_ALL : filter,
                        bundle.processing(),
                        problem -> LOG.warn("Ore processing: {}", problem));
        lastBundle = bundle;
        ChemicalReactionRecipes.applyDatapack(bundle.chemicalReactions(), filter);
        ThermalProcessRegistry.applyDatapackElectrolyzer(
                MheraDataRecipes.pruneElectrolyzer(bundle.electrolyzer(), filter));
        ThermalProcessRegistry.applyDatapackFermenter(
                MheraDataRecipes.pruneFermenter(bundle.fermenter(), filter));
        ThermalProcessRegistry.applyDatapackAmplifiers(
                MheraDataRecipes.pruneUuAmplifiers(bundle.uuAmplifier(), filter));
        PortableSprayRegistry.applyDatapackChemicalAgents(
                MheraDataRecipes.pruneChemicalSpray(bundle.chemicalSpray(), filter));
        var activeBlast = MheraDataRecipes.pruneBlastFurnace(bundle.blastFurnace(), filter);
        WorkshopRecipeRegistry.replaceDynamicRecipes(
                DATAPACK_OWNER,
                WorkshopRecipeRegistry.BLAST_FURNACE,
                toWorkshopBlastRecipes(activeBlast));
        UuValues.setPresenceFilter(filter);
        WorkshopRecipeRegistry.replaceDynamicRecipes(
                DATAPACK_OWNER,
                WorkshopRecipeRegistry.ALLOY_FURNACE,
                optionalAlloys(filter == null ? RecipePresenceFilter.ALLOW_ALL : filter));
        CompatMaterialVisibility.publish(processing);
        WorkshopRecipeRegistry.invalidateCache();
    }

    /**
     * Re-prunes the last loaded {@link RawBundle} in memory using an updated {@link
     * RecipePresenceFilter} (for example after tag binding completes on server or client).
     */
    public static synchronized void reapplyFilter(RecipePresenceFilter filter) {
        RawBundle bundle = lastBundle;
        if (bundle != null) {
            applyBundle(bundle, filter);
        } else {
            ChemicalReactionRecipes.setPresenceFilter(filter);
            UuValues.setPresenceFilter(filter);
        }
    }

    /** Clears datapack overlays and cached raw bundle; intended strictly for isolated tests. */
    public static synchronized void clearForTest() {
        lastBundle = null;
        CompatMaterialVisibility.publish(
                new CompatMaterialVisibility.Snapshot(Map.of(), Map.of(), Map.of()));
        ChemicalReactionRecipes.resetToBuiltin();
        UuValues.setPresenceFilter(null);
        ThermalProcessRegistry.clearDatapackForTest();
        PortableSprayRegistry.clearDatapackForTest();
        WorkshopRecipeRegistry.clearDynamicRecipes(DATAPACK_OWNER);
    }

    /**
     * Scans a directory representing a mod's {@code data/} root for {@code
     * data/<ns>/<folder>/*.json} entries and delivers {@code (ns:folder/stem, json)}.
     */
    public static void scanDataRootPath(
            Path dataRoot, String folder, Set<String> seen, BiConsumer<String, String> consumer)
            throws IOException {
        if (dataRoot == null || !Files.isDirectory(dataRoot)) {
            return;
        }
        String normalizedFolder =
                folder.endsWith("/") ? folder.substring(0, folder.length() - 1) : folder;
        try (var nsStream = Files.list(dataRoot)) {
            for (Path nsDir : nsStream.toList()) {
                if (!Files.isDirectory(nsDir)) continue;
                String ns = nsDir.getFileName().toString();
                Path targetDir = nsDir.resolve(normalizedFolder);
                if (!Files.isDirectory(targetDir)) continue;
                try (var walk = Files.walk(targetDir)) {
                    for (Path file : walk.toList()) {
                        if (!Files.isRegularFile(file)) continue;
                        String rel = targetDir.relativize(file).toString().replace('\\', '/');
                        if (!rel.endsWith(".json")) continue;
                        String stem = rel.substring(0, rel.length() - 5);
                        String id = ns + ":" + normalizedFolder + "/" + stem;
                        if (seen.add(id)) {
                            consumer.accept(id, Files.readString(file, StandardCharsets.UTF_8));
                        }
                    }
                }
            }
        }
    }

    /**
     * Scans a JAR/ZIP archive for {@code data/<ns>/<folder>/*.json} entries and delivers {@code
     * (ns:folder/stem, json)}.
     */
    public static void scanZipData(
            Path jarPath, String folder, Set<String> seen, BiConsumer<String, String> consumer) {
        if (jarPath == null || !Files.isRegularFile(jarPath)) {
            return;
        }
        String normalizedFolder =
                folder.endsWith("/") ? folder.substring(0, folder.length() - 1) : folder;
        String needle = "/" + normalizedFolder + "/";
        try (ZipFile zip = new ZipFile(jarPath.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) continue;
                String name = entry.getName();
                if (!name.startsWith("data/") || !name.endsWith(".json")) continue;
                int idx = name.indexOf(needle);
                if (idx <= 5) continue;
                String ns = name.substring(5, idx);
                if (ns.contains("/")) continue;
                String rel = name.substring(idx + needle.length());
                String stem = rel.substring(0, rel.length() - 5);
                String id = ns + ":" + normalizedFolder + "/" + stem;
                if (seen.add(id)) {
                    try (var stream = zip.getInputStream(entry)) {
                        consumer.accept(
                                id, new String(stream.readAllBytes(), StandardCharsets.UTF_8));
                    }
                }
            }
        } catch (IOException ignored) {
            // Non-zip or unreadable mod file path; skip safely.
        }
    }

    /**
     * Scans classpath resources under {@code data/<namespace>/<folder>} (supporting {@code file},
     * {@code union}, and {@code jar} URLs) and delivers {@code (namespace:folder/stem, json)}.
     */
    public static void scanClasspathFolder(
            ClassLoader cl,
            String namespace,
            String folder,
            Set<String> seen,
            BiConsumer<String, String> consumer) {
        if (cl == null
                || namespace == null
                || namespace.isBlank()
                || folder == null
                || folder.isBlank()) {
            return;
        }
        String normalizedFolder =
                folder.endsWith("/") ? folder.substring(0, folder.length() - 1) : folder;
        String resourceDir = "data/" + namespace + "/" + normalizedFolder;
        try {
            var urls = cl.getResources(resourceDir);
            while (urls.hasMoreElements()) {
                URL url = urls.nextElement();
                String protocol = url.getProtocol();
                if ("file".equals(protocol) || "union".equals(protocol)) {
                    try {
                        Path dir =
                                "file".equals(protocol)
                                        ? Path.of(url.toURI())
                                        : Path.of(URI.create(url.toString()));
                        if (Files.isDirectory(dir)) {
                            try (var walk = Files.walk(dir)) {
                                for (Path p : walk.toList()) {
                                    if (!Files.isRegularFile(p)) continue;
                                    String rel = dir.relativize(p).toString().replace('\\', '/');
                                    if (!rel.endsWith(".json")) continue;
                                    String stem = rel.substring(0, rel.length() - 5);
                                    String id = namespace + ":" + normalizedFolder + "/" + stem;
                                    if (seen.add(id)) {
                                        consumer.accept(
                                                id, Files.readString(p, StandardCharsets.UTF_8));
                                    }
                                }
                            }
                        }
                    } catch (Exception ignored) {
                    }
                } else if ("jar".equals(protocol)) {
                    JarURLConnection conn = (JarURLConnection) url.openConnection();
                    String prefix = resourceDir + "/";
                    try (var jar = conn.getJarFile()) {
                        var entries = jar.entries();
                        while (entries.hasMoreElements()) {
                            var entry = entries.nextElement();
                            String name = entry.getName();
                            if (!entry.isDirectory()
                                    && name.startsWith(prefix)
                                    && name.endsWith(".json")) {
                                String rel = name.substring(prefix.length());
                                String stem = rel.substring(0, rel.length() - 5);
                                String id = namespace + ":" + normalizedFolder + "/" + stem;
                                if (seen.add(id)) {
                                    try (InputStream in = jar.getInputStream(entry)) {
                                        consumer.accept(
                                                id,
                                                new String(
                                                        in.readAllBytes(), StandardCharsets.UTF_8));
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static List<Map.Entry<String, String>> entriesFor(
            Map<String, Map<String, String>> byCategory, String category) {
        if (byCategory == null) return List.of();
        var map = byCategory.get(category);
        return map == null || map.isEmpty() ? List.of() : List.copyOf(map.entrySet());
    }

    private static List<WorkshopRecipe> optionalAlloys(RecipePresenceFilter filter) {
        String type = WorkshopRecipeRegistry.ALLOY_FURNACE;
        return WorkshopRecipes.builtinForType(type).stream()
                .filter(recipe -> recipe.id().startsWith(type + "/compat_"))
                .filter(recipe -> filter.itemExists(recipe.outputs().get(0).id()))
                .filter(
                        recipe ->
                                recipe.inputs().stream()
                                        .allMatch(in -> filter.itemOrTagPresent(in.id())))
                .map(WorkshopRecipeRegistry::toPublic)
                .toList();
    }

    private static List<WorkshopRecipe> toWorkshopBlastRecipes(List<BlastFurnaceEntry> entries) {
        if (entries == null || entries.isEmpty()) return List.of();
        var result = new ArrayList<WorkshopRecipe>(entries.size());
        for (var entry : entries) {
            var inputs =
                    List.of(
                            new WorkshopIngredient(entry.gasFluid(), entry.gasAmount()),
                            new WorkshopIngredient(entry.inputItemOrTag(), entry.inputCount()));
            var outputs =
                    entry.outputs().stream()
                            .map(o -> new WorkshopOutput(o.itemId(), o.count()))
                            .toList();
            var reqs = new LinkedHashMap<String, Integer>();
            reqs.put("duration", entry.duration());
            reqs.put("fluid", entry.fluidPerTick());
            result.add(new WorkshopRecipe(entry.id(), inputs, outputs, Map.copyOf(reqs)));
        }
        return List.copyOf(result);
    }
}
