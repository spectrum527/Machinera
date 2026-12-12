package com.machinera.mhera.world;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.machinera.mhera.api.crop.CropCatalog;
import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Data-pack boundary for the active logical server. An integrated server and its client share a
 * JVM, but a remote client renders the separately synchronized display catalog.
 */
public final class CropData {
    private static final Logger LOG = LoggerFactory.getLogger(CropData.class);
    private static final String ROOT = "mhera_crops";
    private static final String STANDARD = "mhera:standard";
    private static final int MAX_FILE_BYTES = 1024 * 1024;
    private static volatile Session active = new Session(Map.of(), STANDARD, null, 0, Set.of());

    private record Session(
            Map<String, Map<String, Object>> resources,
            String profile,
            CropCatalog catalog,
            long revision,
            Set<String> unresolvedFrames) {}

    private CropData() {}

    private static class Empty {
        private static final CropCatalog CATALOG = CropCatalog.load(Map.of(), STANDARD);
    }

    /** Returns the current immutable server definitions, or an empty view before world load. */
    public static CropCatalog catalog() {
        var catalog = active.catalog();
        return catalog == null ? Empty.CATALOG : catalog;
    }

    /** Monotonic local revision invalidating action plans on reload and world close. */
    public static long revision() {
        return active.revision();
    }

    static boolean frameAvailable(String id) {
        Session session = active;
        if (session.catalog() == null
                || !session.catalog().frameAvailable(id)
                || session.unresolvedFrames().contains(id)) return false;
        // Look up tag membership only after the game has installed the current world's tags.
        // A removed tag must not make the next neighbor update destroy a dormant crop.
        var frame = session.catalog().frame(id);
        if (frame.data().get("soil") instanceof Map<?, ?> soil
                && soil.get("tag") instanceof String tag
                && !WorldNative.hasBlockTag(tag)) {
            if (!(soil.get("block") instanceof String blockId)) return false;
            var block = WorldNative.block(blockId);
            return block != null && blockId.equals(WorldNative.blockId(block));
        }
        return true;
    }

    static synchronized void reload(ResourceManager manager) {
        Map<String, Map<String, Object>> files = new TreeMap<>();
        for (var entry :
                manager.listResources(ROOT, id -> id.getPath().endsWith(".json")).entrySet()) {
            var id = entry.getKey();
            String path = id.getPath();
            String key =
                    id.getNamespace() + ":" + path.substring(ROOT.length() + 1, path.length() - 5);
            try (var input = entry.getValue().open()) {
                byte[] bytes = input.readNBytes(MAX_FILE_BYTES + 1);
                if (bytes.length > MAX_FILE_BYTES) throw new IOException("File exceeds 1 MiB");
                files.put(key, parse(new String(bytes, StandardCharsets.UTF_8)));
            } catch (IOException | RuntimeException problem) {
                throw new IllegalArgumentException(
                        "Invalid crop definition " + id + ": " + problem.getMessage(), problem);
            }
        }
        publish(Map.copyOf(files), active.profile());
    }

    /** Apply the validated profile from this world's server settings. */
    public static synchronized void selectProfile(String profile) {
        if (profile.equals(active.profile())) return;
        if (active.catalog() == null) {
            active = new Session(Map.of(), profile, null, active.revision() + 1, Set.of());
        } else {
            publish(active.resources(), profile);
        }
    }

    /** Drop the previous world's resources, including any addon callbacks captured at reload. */
    public static synchronized void stop() {
        active = new Session(Map.of(), STANDARD, null, active.revision() + 1, Set.of());
    }

    private static void publish(Map<String, Map<String, Object>> files, String profile) {
        var next = CropCatalog.load(files, profile);
        next.unresolved().stream()
                .limit(20)
                .forEach(issue -> LOG.warn("Unavailable crop dependency: {}", issue));
        CropDisplay.validate(next);
        var missingFrames = new HashSet<String>();
        for (var frame : next.frames().values()) {
            if (frame.data().get("soil") instanceof Map<?, ?> soil
                    && soil.get("block") instanceof String id
                    && !soil.containsKey("tag")) {
                var block = WorldNative.block(id);
                if (block == null || !WorldNative.blockId(block).equals(id)) {
                    missingFrames.add(frame.id());
                    LOG.warn("Crop frame {} requires missing soil {}", frame.id(), id);
                }
            }
        }
        active =
                new Session(files, profile, next, active.revision() + 1, Set.copyOf(missingFrames));
        LOG.info(
                "Loaded crop catalog {} with {} species, {} frames and {} traits (profile {})",
                active.revision(),
                next.species().size(),
                next.frames().size(),
                next.traits().size(),
                profile);
    }

    private static Map<String, Object> parse(String json) throws IOException {
        try (var reader = new JsonReader(new StringReader(json))) {
            var data = object(reader, 0);
            if (reader.peek() != JsonToken.END_DOCUMENT)
                throw new IOException("Trailing crop data at " + reader.getPath());
            return data;
        }
    }

    private static Map<String, Object> object(JsonReader in, int depth) throws IOException {
        Map<String, Object> result = new LinkedHashMap<>();
        in.beginObject();
        while (in.hasNext()) {
            String name = in.nextName();
            if (result.containsKey(name)) throw new IOException("Duplicate key " + in.getPath());
            result.put(name, read(in, depth + 1));
        }
        in.endObject();
        return Map.copyOf(result);
    }

    private static Object read(JsonReader in, int depth) throws IOException {
        if (depth > 32) throw new IOException("Nesting limit exceeded at " + in.getPath());
        return switch (in.peek()) {
            case BEGIN_OBJECT -> object(in, depth);
            case BEGIN_ARRAY -> {
                var items = new ArrayList<>();
                in.beginArray();
                while (in.hasNext()) items.add(read(in, depth + 1));
                in.endArray();
                yield java.util.List.copyOf(items);
            }
            case STRING -> in.nextString();
            case NUMBER -> {
                var value = new BigDecimal(in.nextString());
                if (!Double.isFinite(value.doubleValue()) || Math.abs((long) value.scale()) > 1024)
                    throw new IOException("Out-of-range number at " + in.getPath());
                yield value;
            }
            case BOOLEAN -> in.nextBoolean();
            default -> throw new IOException("Expected non-null value at " + in.getPath());
        };
    }
}
