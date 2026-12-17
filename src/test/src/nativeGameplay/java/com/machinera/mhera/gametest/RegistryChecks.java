package com.machinera.mhera.gametest;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** Compare each Machinera runtime registry to the complete independent repaired-game inventory. */
final class RegistryChecks {
    // The historical registry snapshot predates both the crop overhaul and the storage removal.
    private static final Set<String> REMOVED_STORAGE =
            Set.of("mhera:classic_mfe", "mhera:classic_mfsu");
    private static final Set<String> REMOVED_CROP_CONTENT =
            Set.of(
                    "mhera:classic_cropmatron",
                    "mhera:grin_powder",
                    "mhera:weed_ex",
                    "mhera:flowing_weed_ex",
                    "mhera:weed_ex_bucket",
                    "mhera:weed_ex_cell");

    private RegistryChecks() {}

    static void run(BiConsumer<String, Boolean> check) {
        var result = new JsonObject();
        try (var reader =
                new InputStreamReader(
                        Objects.requireNonNull(
                                RegistryChecks.class.getResourceAsStream(
                                        "/reference-registries.json")),
                        StandardCharsets.UTF_8)) {
            var expected =
                    JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("registries");
            for (String key : expected.keySet()) {
                Registry<?> registry =
                        switch (key) {
                            case "minecraft:item" -> BuiltInRegistries.ITEM;
                            case "minecraft:block" -> BuiltInRegistries.BLOCK;
                            case "minecraft:fluid" -> BuiltInRegistries.FLUID;
                            case "minecraft:entity_type" -> BuiltInRegistries.ENTITY_TYPE;
                            case "minecraft:mob_effect" -> BuiltInRegistries.MOB_EFFECT;
                            case "minecraft:sound_event" -> BuiltInRegistries.SOUND_EVENT;
                            default ->
                                    throw new IllegalArgumentException(
                                            "Unexpected reference registry " + key);
                        };
                var actual = new TreeSet<String>();
                registry.keySet().stream()
                        .filter(k -> k.getNamespace().equals("mhera"))
                        .forEach(k -> actual.add(k.toString()));
                var needed = new TreeSet<String>();
                expected.getAsJsonArray(key).forEach(e -> needed.add(e.getAsString()));
                if (key.equals("minecraft:item") || key.equals("minecraft:block")) {
                    needed.removeAll(REMOVED_STORAGE);
                    check.accept(
                            "removed-classic-storage-" + key.substring(10),
                            Collections.disjoint(actual, REMOVED_STORAGE));
                }
                if (key.equals("minecraft:item")
                        || key.equals("minecraft:block")
                        || key.equals("minecraft:fluid")) {
                    needed.removeAll(REMOVED_CROP_CONTENT);
                    check.accept(
                            "removed-crop-content-" + key.substring(10),
                            Collections.disjoint(actual, REMOVED_CROP_CONTENT));
                }
                if (key.equals("minecraft:item")) {
                    needed.remove("mhera:copper_ingot");
                    check.accept("removed-copper-ingot", !actual.contains("mhera:copper_ingot"));
                    needed.remove("mhera:hydrated_tin_dust");
                    check.accept(
                            "removed-hydrated-tin-dust",
                            !actual.contains("mhera:hydrated_tin_dust"));
                    check.accept("registered-biogas-cell", actual.contains("mhera:biogas_cell"));
                }
                var missing = new TreeSet<>(needed);
                missing.removeAll(actual);
                var extra = new TreeSet<>(actual);
                extra.removeAll(needed);
                var row = new JsonObject();
                row.addProperty("reference", needed.size());
                row.addProperty("registered", actual.size());
                var gson = new GsonBuilder().setPrettyPrinting().create();
                row.add("missing", gson.toJsonTree(missing));
                row.add("additional", gson.toJsonTree(extra));
                row.add("ids", gson.toJsonTree(actual));
                result.add(key, row);
            }
            Files.writeString(
                    Path.of("runtime-registries.json"),
                    new GsonBuilder().setPrettyPrinting().create().toJson(result) + "\n");
            result.entrySet()
                    .forEach(
                            e ->
                                    check.accept(
                                            "registered-" + e.getKey().substring(10),
                                            e.getValue()
                                                    .getAsJsonObject()
                                                    .getAsJsonArray("missing")
                                                    .isEmpty()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
