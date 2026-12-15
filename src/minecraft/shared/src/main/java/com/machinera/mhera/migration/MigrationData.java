package com.machinera.mhera.migration;

import static com.machinera.mhera.migration.MigrationTags.require;
import static com.machinera.mhera.migration.MigrationTags.wholeFe;

import com.google.gson.*;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.*;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import java.util.zip.*;

/** Converts only documented Era configuration and recipe fields. */
final class MigrationData {
    private static final Gson JSON =
            new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().serializeNulls().create();
    private static final Set<String> OBSOLETE =
            Set.of(
                    "useLinearTransferModel",
                    "roundEnetLoss",
                    "enableEnetExplosions",
                    "enableEnetCableMeltdown",
                    "minerDischargeTier",
                    "massFabricatorTier",
                    "matterFabricatorTier",
                    "logGridUpdateIssues",
                    "logEnetApiAccesses",
                    "logEnetApiAccessTraces",
                    "logGridUpdatesVerbose",
                    "logGridCalculationIssues");
    private static final Pattern SETTING =
            Pattern.compile(
                    "^(\\h*)([\\w.-]+)\\h*=\\h*([^#\\r\\n]*?)(\\h*(?:#[^\\r\\n]*)?\\r?\\n?)$");
    private static final Pattern ECERA =
            Pattern.compile(
                    "(?:(?:advanced|hybrid|ultimate|quantum)(?:SolarGenDay|SolarGenNight|SolarStorage|HelmetGenDay|HelmetGenNight)|(?:waterGas|naturalGas|biogas)(?:EnergyPerBucket|OutputEuPerTick)|waterGasSolarEuPerTick|quantumGeneratorDefaultProduction)");
    private static final Pattern ECERA_EU =
            Pattern.compile(
                    "(?m)^\\h*(?:(?:waterGas|naturalGas|biogas)OutputEuPerTick|waterGasSolarEuPerTick|quantumGeneratorDefaultTier)\\h*=");
    private static final Pattern ECERA_FE =
            Pattern.compile(
                    "(?m)^\\h*(?:(?:waterGas|naturalGas|biogas)OutputFePerTick|waterGasSolarFePerTick)\\h*=");
    private static final Set<String> RECIPE_DIRS =
            Set.of(
                    "chemical_reaction",
                    "molecular_transformer",
                    "mint_recipes",
                    "upgrades",
                    "battery_fuels",
                    "mana_fuels");
    private static final Set<String> REF_KEYS = Set.of("item", "block", "id", "machine", "icon");
    private static final Map<String, String> COSTS = new HashMap<>();

    static {
        for (String suffix :
                List.of(
                        "per_tick",
                        "per_tick_per_copy",
                        "per_bucket",
                        "per_mb",
                        "cost",
                        "capacity")) COSTS.put("eu_" + suffix, "fe_" + suffix);
        COSTS.put("energy_per_tick", "fe_per_tick");
        COSTS.put("energyEu", "fe_cost");
        for (String name :
                List.of(
                        "chunkLoaderStandbyEuPerTick",
                        "commBaseStandbyEuPerTick",
                        "terminalDispatchCostEu",
                        "defaultBoatOneWayEu",
                        "droneBand1Eu",
                        "droneBand2Eu",
                        "droneBand3Eu",
                        "energyStorageBonusEu",
                        "standbyDrainEuPerTick",
                        "euEquivalent")) {
            String snake = name.replaceAll("([A-Z])", "_$1").toLowerCase(Locale.ROOT);
            COSTS.put(name, name.replace("Eu", "Fe").replace("euEquivalent", "feEquivalent"));
            COSTS.put(snake, snake.replace("eu", "fe"));
        }
    }

    static void convert(WorldTransaction files, Path key) throws IOException {
        String name = key.getFileName().toString();
        if (name.endsWith(".json") || name.endsWith(".toml")) {
            byte[] data = AnvilMigration.readBounded(files.source(key));
            byte[] result = edit(key, data);
            if (result != data) files.stage(key, result);
        } else if (name.endsWith(".zip") && key.startsWith("datapacks")) pack(files, key);
        else if (name.matches(".*\\.(mcr|linear|ldb|sqlite|db)"))
            throw new IOException("Unsupported world storage");
        else if (name.endsWith(".mcfunction") || name.endsWith(".snbt") || name.endsWith(".txt"))
            LegacyRecords.checkText(decode(AnvilMigration.readBounded(files.source(key))));
    }

    private static String decode(byte[] data) throws IOException {
        return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(data)).toString();
    }

    static byte[] edit(Path key, byte[] data) throws IOException {
        String name = key.getFileName().toString();
        if (name.equals("mhera-server.toml")
                || name.equals("ecera-common.toml")
                || name.startsWith("trera-") && name.endsWith(".toml"))
            return settings(name, data, Set.of());
        if (!name.endsWith(".json")) {
            if (name.endsWith(".mcfunction") || name.endsWith(".snbt"))
                LegacyRecords.checkText(decode(data));
            return data;
        }
        String raw = decode(data);
        if (!raw.contains("energy")
                && !raw.contains("Eu")
                && !raw.contains("eu")
                && !raw.contains("ATM_AUXILIARY_EU")) return data;
        boolean owned = false;
        for (Path part : key) {
            String folder = part.toString();
            if (RECIPE_DIRS.contains(folder)
                    || WorldMigration.ERA.contains(folder.split("_", 2)[0])) owned = true;
        }
        JsonElement root = parse(raw);
        boolean changed = false;
        if ((key.startsWith("stats") || key.startsWith(Path.of("players", "stats")))
                && root.isJsonObject()
                && root.getAsJsonObject().has("stats")) {
            var stats = root.getAsJsonObject().getAsJsonObject("stats");
            for (String kind :
                    List.of(
                            "minecraft:mined",
                            "minecraft:crafted",
                            "minecraft:used",
                            "minecraft:picked_up",
                            "minecraft:dropped",
                            "minecraft:broken")) {
                if (!stats.has(kind)) continue;
                var counts = stats.getAsJsonObject(kind);
                for (var entry : LegacyPalette.ADAPTERS.entrySet()) {
                    if (!counts.has(entry.getKey())) continue;
                    String replacement = entry.getValue().target();
                    long total =
                            Math.addExact(
                                    integer(counts, replacement), integer(counts, entry.getKey()));
                    counts.remove(entry.getKey());
                    counts.addProperty(replacement, Math.toIntExact(total));
                    changed = true;
                }
            }
        }
        boolean namedCost =
                key.toString().contains("molecular_transformer")
                        || key.toString().contains("mint_recipes");
        changed |= walk(root, owned, namedCost);
        String result = changed ? JSON.toJson(root) + "\n" : raw;
        LegacyRecords.checkText(result);
        if (!changed) return data;
        require(root.equals(parse(result)), "Recipe did not round-trip");
        return result.getBytes(StandardCharsets.UTF_8);
    }

    // The 3.x loader recreates deleted EU keys on downgrade, but retains the numbers
    // for keys whose names did not change. Compare those keys independently of order,
    // generated comments and unrelated settings. Explicit EuPerTick keys are always EU.
    static Map<String, BigDecimal> sharedEcoleraValues(byte[] data, boolean fe) throws IOException {
        String raw = decode(data);
        if (ECERA_EU.matcher(raw).find() == fe || ECERA_FE.matcher(raw).find() != fe)
            return Map.of();
        Map<String, BigDecimal> values = new HashMap<>();
        String section = "";
        for (String line : raw.split("\\R")) {
            if (line.strip().startsWith("[")) section = line.strip();
            var match = SETTING.matcher(line);
            if (!match.matches()) continue;
            String key = match.group(2);
            if (!ECERA.matcher(key).matches() || key.endsWith("EuPerTick")) continue;
            var number = new BigDecimal(match.group(3).replace("_", ""));
            require(
                    values.put(section + "." + key, number) == null,
                    "Duplicate config field " + key);
        }
        return values;
    }

    static byte[] settings(String name, byte[] data, Set<String> alreadyFe) throws IOException {
        boolean ecera = name.equals("ecera-common.toml"), mhera = name.equals("mhera-server.toml");
        String raw = decode(data);
        if (ecera && !ECERA_EU.matcher(raw).find()) return data;
        boolean hasFeKeys = ecera && ECERA_FE.matcher(raw).find();
        List<String> lines = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        String section = "";
        for (String line : raw.split("(?<=\\n)")) {
            if (line.strip().startsWith("[")) section = line.strip();
            var match = SETTING.matcher(line);
            if (match.matches()) {
                String key = match.group(2);
                boolean obsolete =
                        mhera && OBSOLETE.contains(key)
                                || ecera && key.equals("quantumGeneratorDefaultTier");
                boolean chunk = mhera && key.equals("euPerChunk");
                boolean energy =
                        ecera
                                ? ECERA.matcher(key).matches()
                                        && (key.endsWith("EuPerTick")
                                                || !hasFeKeys
                                                        && !alreadyFe.contains(section + "." + key))
                                : name.startsWith("trera-") && COSTS.containsKey(key);
                if (obsolete || chunk || energy) {
                    while (!lines.isEmpty() && lines.get(lines.size() - 1).strip().startsWith("#"))
                        lines.remove(lines.size() - 1);
                    if (obsolete) continue;
                    key =
                            chunk
                                    ? "chunkLoaderFePerTick"
                                    : ecera
                                            ? key.replace("EuPerTick", "FePerTick")
                                            : COSTS.get(key);
                    long amount =
                            chunk ? 32 : wholeFe(new BigDecimal(match.group(3).replace("_", "")));
                    line = match.group(1) + key + " = " + amount + match.group(4);
                }
                require(keys.add(section + "." + key), "Duplicate config field " + key);
            }
            lines.add(line);
        }
        String result = String.join("", lines);
        return result.equals(raw) ? data : result.getBytes(StandardCharsets.UTF_8);
    }

    private static JsonElement parse(String text) throws IOException {
        try (var reader = new JsonReader(new StringReader(text))) {
            var value = read(reader, 0);
            require(reader.peek() == JsonToken.END_DOCUMENT, "Trailing JSON data");
            return value;
        }
    }

    private static JsonElement read(JsonReader input, int depth) throws IOException {
        require(depth <= 128, "Excessive JSON nesting");
        return switch (input.peek()) {
            case BEGIN_OBJECT -> {
                input.beginObject();
                var obj = new JsonObject();
                while (input.hasNext()) {
                    String key = input.nextName();
                    require(!obj.has(key), "Duplicate JSON key " + key);
                    obj.add(key, read(input, depth + 1));
                }
                input.endObject();
                yield obj;
            }
            case BEGIN_ARRAY -> {
                input.beginArray();
                var list = new JsonArray();
                while (input.hasNext()) list.add(read(input, depth + 1));
                input.endArray();
                yield list;
            }
            case STRING -> new JsonPrimitive(input.nextString());
            case BOOLEAN -> new JsonPrimitive(input.nextBoolean());
            case NUMBER -> new JsonPrimitive(new BigDecimal(input.nextString()));
            case NULL -> {
                input.nextNull();
                yield JsonNull.INSTANCE;
            }
            default -> throw new IOException("Invalid JSON");
        };
    }

    private static long scale(JsonElement value) {
        require(
                value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber(),
                "Non-numeric EU setting");
        return wholeFe(value.getAsBigDecimal());
    }

    private static String string(JsonObject obj, String key) {
        return obj.has(key) && obj.get(key).isJsonPrimitive() ? obj.get(key).getAsString() : "";
    }

    private static boolean walk(JsonElement value, boolean owned, boolean namedCost) {
        boolean changed = false;
        if (value.isJsonArray()) {
            for (var child : value.getAsJsonArray()) changed |= walk(child, owned, namedCost);
        } else if (value.isJsonObject()) {
            var obj = value.getAsJsonObject();
            String kind = string(obj, "type");
            owned |= WorldMigration.ERA.contains(kind.split(":", 2)[0]);
            if (kind.equals("machine_recipe")) {
                String unit = string(obj, "energy_unit");
                if (!obj.has("energy_unit")) {
                    require(!obj.has("total_energy"), "Ambiguous wiki total");
                    if (obj.has("energy_per_tick")) {
                        Math.toIntExact(
                                obj.get("energy_per_tick").getAsBigDecimal().longValueExact());
                        obj.addProperty("energy_unit", "EU");
                        changed = true;
                    }
                } else if (unit.equals("EU")) {
                    convertWikiEnergy(obj);
                    changed = true;
                } else require(Set.of("FE", "HU", "KU").contains(unit), "Unsupported energy unit");
                long rate = integer(obj, "energy_per_tick"),
                        duration = integer(obj, "duration_ticks"),
                        total = integer(obj, "total_energy");
                long product = Math.multiplyExact(rate, Math.toIntExact(duration));
                require(total == 0 || product == 0 || product == total, "Inconsistent wiki recipe");
            } else if (owned) {
                for (String key : new ArrayList<>(obj.keySet())) {
                    String target = namedCost && key.equals("energy") ? "fe_cost" : COSTS.get(key);
                    if (target == null) continue;
                    require(
                            !obj.has(target) && !(target.equals("fe_cost") && obj.has("energyFe")),
                            "Mixed recipe units: " + target);
                    obj.addProperty(target, scale(obj.remove(key)));
                    changed = true;
                }
                if (string(obj, "target").equals("ATM_AUXILIARY_EU")) {
                    obj.addProperty("target", "ATM_AUXILIARY_FE");
                    obj.addProperty("value", scale(obj.get("value")));
                    changed = true;
                }
            }
            for (var entry : obj.entrySet()) {
                var target = LegacyPalette.ADAPTERS.get(string(obj, entry.getKey()));
                if (REF_KEYS.contains(entry.getKey()) && target != null) {
                    entry.setValue(new JsonPrimitive(target.target()));
                    changed = true;
                } else changed |= walk(entry.getValue(), owned, namedCost);
            }
        }
        return changed;
    }

    private static void convertWikiEnergy(JsonObject obj) {
        var rate = obj.get("energy_per_tick");
        var total = obj.get("total_energy");
        long ticks = integer(obj, "duration_ticks");
        long rateFe = rate == null ? 0 : scale(rate);
        if (rate != null) obj.addProperty("energy_per_tick", rateFe);
        if (total != null) {
            long totalFe = scale(total);
            // Wikiera requires a stated total to equal the integer rate times the duration.
            if (rateFe > 0 && ticks > 0 && total.getAsBigDecimal().signum() > 0) {
                require(
                        rate.getAsBigDecimal()
                                        .multiply(BigDecimal.valueOf(ticks))
                                        .compareTo(total.getAsBigDecimal())
                                == 0,
                        "Inconsistent wiki recipe");
                totalFe = Math.multiplyExact(rateFe, ticks);
            }
            obj.addProperty("total_energy", totalFe);
        }
        obj.addProperty("energy_unit", "FE");
    }

    private static long integer(JsonObject obj, String key) {
        if (!obj.has(key)) return 0;
        long result = obj.get(key).getAsBigDecimal().longValueExact();
        require(result >= 0, "Negative recipe field " + key);
        return result;
    }

    private static void pack(WorldTransaction files, Path key) throws IOException {
        Path stage = files.output(key);
        boolean changed = false;
        try (var input = new ZipFile(files.source(key).toFile());
                var output =
                        new ZipOutputStream(
                                Files.newOutputStream(stage, StandardOpenOption.CREATE_NEW))) {
            if (input.getComment() != null) output.setComment(input.getComment());
            var entries = input.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                String name = entry.getName();
                Path path = Path.of(name);
                require(
                        !path.isAbsolute()
                                && !name.contains("\\")
                                && path.normalize().equals(path)
                                && !path.startsWith(".."),
                        "Unsafe data pack path");
                byte[] bytes;
                try (var stream = input.getInputStream(entry)) {
                    bytes = stream.readNBytes(AnvilMigration.LIMIT + 1);
                }
                require(
                        bytes.length <= AnvilMigration.LIMIT && bytes.length == entry.getSize(),
                        "Invalid data pack entry " + name);
                var crc = new CRC32();
                crc.update(bytes);
                require(crc.getValue() == entry.getCrc(), "Data pack checksum mismatch " + name);
                byte[] after = edit(path, bytes);
                changed |= after != bytes;
                var copy = new ZipEntry(name);
                copy.setTime(entry.getTime());
                copy.setComment(entry.getComment());
                output.putNextEntry(copy);
                output.write(after);
                output.closeEntry();
            }
        }
        if (!changed) {
            Files.delete(stage);
            return;
        }
        try (var check = new ZipInputStream(Files.newInputStream(stage))) {
            while (check.getNextEntry() != null) check.closeEntry();
        }
        files.ready(key, WorldTransaction.hash(stage));
    }
}
