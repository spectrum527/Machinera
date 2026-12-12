package com.machinera.mhera.network;

import com.machinera.mhera.api.crop.CropCatalog;
import com.machinera.mhera.api.crop.CropDefinition;
import com.machinera.mhera.platform.NetworkFacade;
import java.nio.BufferOverflowException;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * A complete, bounded display snapshot. It contains no world state, algorithm parameters or
 * executable behavior. Receivers replace the previous snapshot only after decoding all tables.
 */
public record CropDisplayPacket(
        Map<String, Plant> species, Map<String, Trait> traits, Map<String, List<String>> frames) {
    private static final int MAX_BYTES = 512 * 1024;
    private static final int MAX_ROWS = 8192;
    private static final int MAX_TEXT = 512;
    private static final int VERSION = 1;
    private static final Pattern ASSET = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final List<String> STICKS =
            List.of("mhera:blocks/crop/stick", "mhera:blocks/crop/stick_upgraded");

    /** Required display update, sent at login and after server resource reload. */
    public static final NetworkFacade.MessageType<CropDisplayPacket> TYPE =
            new NetworkFacade.MessageType<>(
                    "mhera:crop_displays",
                    new Codec(),
                    MAX_BYTES,
                    NetworkFacade.Direction.SERVER_TO_CLIENT);

    /** The plant's visible name, ordered traits and client resource identifiers. */
    public record Plant(
            String key,
            int maxAge,
            int scanLevels,
            boolean available,
            List<String> traits,
            List<String> textures) {
        /** Validates numeric ranges and keeps the declared order. */
        public Plant {
            if (maxAge < 0 || scanLevels < 0)
                throw new IllegalArgumentException("Invalid crop limits");
            traits = List.copyOf(traits);
            textures = checkedTextures(textures);
        }

        /** Maps an arbitrary number of growth stages onto the available artwork. */
        public String texture(int stage) {
            if (textures.isEmpty()) return "";
            int index =
                    maxAge == 0
                            ? 0
                            : (int)
                                    ((long) Math.min(maxAge, Math.max(stage, 0))
                                            * (textures.size() - 1)
                                            / maxAge);
            return textures.get(index);
        }
    }

    /** A translated label and the minimum scan progress needed to display this trait. */
    public record Trait(String key, int visibleAt) {
        /** Rejects invalid visibility levels. */
        public Trait {
            if (visibleAt < 0) throw new IllegalArgumentException("Negative crop scan level");
        }
    }

    /** Copies all maps to keep presentation data independent of reloads. */
    public CropDisplayPacket {
        species = Map.copyOf(species);
        traits = Map.copyOf(traits);
        var checkedFrames = new TreeMap<String, List<String>>();
        frames.forEach((id, textures) -> checkedFrames.put(id, checkedTextures(textures)));
        frames = Map.copyOf(checkedFrames);
    }

    /** Builds the small display projection from an authoritative registry. */
    public static CropDisplayPacket from(CropCatalog catalog) {
        var plants = new TreeMap<String, Plant>();
        var traits = new TreeMap<String, Trait>();
        var frames = new TreeMap<String, List<String>>();
        catalog.traits()
                .forEach(
                        (id, trait) ->
                                traits.put(id, new Trait(trait.nameKey(), trait.visibleAt())));
        catalog.species()
                .forEach(
                        (id, crop) ->
                                plants.put(
                                        id,
                                        new Plant(
                                                crop.nameKey(),
                                                crop.maxAge(),
                                                crop.scanLevels(),
                                                crop.available(),
                                                crop.traits(),
                                                plantTextures(catalog, crop))));
        catalog.frames()
                .forEach(
                        (id, frame) -> {
                            var current = frame;
                            var seen = new HashSet<String>();
                            while (current.appearance().get("reuse") instanceof String next) {
                                if (current.id().equals(next)) break;
                                if (!seen.add(current.id()))
                                    throw new IllegalArgumentException(
                                            "Cyclic frame appearance: " + id);
                                current = catalog.frame(next);
                                if (current == null) break;
                            }
                            var paths =
                                    current == null
                                            ? List.<String>of()
                                            : textures(current.appearance());
                            if (catalog.frameAvailable(id))
                                frames.put(id, paths.isEmpty() ? STICKS : paths);
                        });
        frames.putIfAbsent("mhera:crop_stick", STICKS);
        return new CropDisplayPacket(plants, traits, frames);
    }

    private static List<String> plantTextures(CropCatalog catalog, CropDefinition crop) {
        var seen = new HashSet<String>();
        while (crop.appearance().get("reuse") instanceof String target) {
            if (crop.id().equals(target)) break;
            if (!seen.add(crop.id()))
                throw new IllegalArgumentException("Cyclic crop appearance: " + target);
            crop = catalog.species(target);
            if (crop == null) return List.of();
        }
        var paths = textures(crop.appearance());
        if (!paths.isEmpty() || !crop.id().startsWith("mhera:") || crop.maxAge() > 7) return paths;
        var builtin = new ArrayList<String>();
        for (int i = 0; i <= crop.maxAge(); i++)
            builtin.add("mhera:blocks/crop/" + crop.id().substring(6) + "_" + i);
        return builtin;
    }

    private static List<String> textures(Map<String, Object> data) {
        if (data.get("textures") instanceof List<?> paths) {
            return paths.stream().map(Object::toString).toList();
        }
        if (data.get("texture") instanceof String path) return List.of(path);
        return List.of();
    }

    private static List<String> checkedTextures(List<String> paths) {
        for (String path : paths) {
            if (path.length() > MAX_TEXT
                    || !ASSET.matcher(path).matches()
                    || path.contains("..")
                    || path.contains("//")
                    || path.contains(":/")
                    || path.contains("/./")
                    || path.endsWith("/")) {
                throw new IllegalArgumentException("Invalid crop sprite: " + path);
            }
        }
        return List.copyOf(paths);
    }

    /** Resolves a single or crossed frame without requiring a crop to be planted. */
    public String frameTexture(String frame, boolean crossed) {
        var paths = frames.getOrDefault(frame, STICKS);
        if (paths.isEmpty()) paths = STICKS;
        return paths.get(crossed && paths.size() > 1 ? 1 : 0);
    }

    private static final class Codec implements NetworkFacade.Codec<CropDisplayPacket> {
        @Override
        public byte[] encode(CropDisplayPacket value) {
            var output = ByteBuffer.allocate(MAX_BYTES);
            try {
                output.putInt(VERSION);
                count(output, value.species.size());
                new TreeMap<>(value.species)
                        .forEach(
                                (id, plant) -> {
                                    put(output, id);
                                    put(output, plant.key);
                                    output.putInt(plant.maxAge)
                                            .putInt(plant.scanLevels)
                                            .put((byte) (plant.available ? 1 : 0));
                                    strings(output, plant.traits);
                                    strings(output, plant.textures);
                                });
                count(output, value.traits.size());
                new TreeMap<>(value.traits)
                        .forEach(
                                (id, trait) -> {
                                    put(output, id);
                                    put(output, trait.key);
                                    output.putInt(trait.visibleAt);
                                });
                count(output, value.frames.size());
                new TreeMap<>(value.frames)
                        .forEach(
                                (id, paths) -> {
                                    put(output, id);
                                    strings(output, paths);
                                });
                return Arrays.copyOf(output.array(), output.position());
            } catch (BufferOverflowException error) {
                throw new IllegalArgumentException(
                        "Crop display snapshot exceeds " + MAX_BYTES + " bytes", error);
            }
        }

        @Override
        public CropDisplayPacket decode(ByteBuffer input) {
            try {
                if (input.remaining() > MAX_BYTES || input.getInt() != VERSION)
                    throw new IllegalArgumentException("Invalid crop display header");
                var plants =
                        map(
                                input,
                                b ->
                                        new Plant(
                                                text(b),
                                                b.getInt(),
                                                b.getInt(),
                                                b.get() != 0,
                                                strings(b),
                                                strings(b)));
                var traits = map(input, b -> new Trait(text(b), b.getInt()));
                var frames = map(input, Codec::strings);
                if (input.hasRemaining())
                    throw new IllegalArgumentException("Trailing crop display data");
                return new CropDisplayPacket(plants, traits, frames);
            } catch (BufferUnderflowException error) {
                throw new IllegalArgumentException("Truncated crop display data", error);
            }
        }

        private static void count(ByteBuffer output, int size) {
            if (size > MAX_ROWS)
                throw new IllegalArgumentException("Too many crop display entries");
            output.putShort((short) size);
        }

        private static int count(ByteBuffer input) {
            int n = Short.toUnsignedInt(input.getShort());
            if (n > MAX_ROWS || n > input.remaining() / 2)
                throw new IllegalArgumentException("Invalid crop display count");
            return n;
        }

        private static void put(ByteBuffer output, String value) {
            if (value.length() > MAX_TEXT)
                throw new IllegalArgumentException("Crop display text too long");
            var bytes = value.getBytes(StandardCharsets.UTF_8);
            if (bytes.length > MAX_TEXT)
                throw new IllegalArgumentException("Crop display text too long");
            output.putShort((short) bytes.length).put(bytes);
        }

        private static String text(ByteBuffer input) {
            int n = Short.toUnsignedInt(input.getShort());
            if (n > MAX_TEXT || n > input.remaining())
                throw new IllegalArgumentException("Invalid crop display text length");
            try {
                var text =
                        StandardCharsets.UTF_8
                                .newDecoder()
                                .decode(input.slice(input.position(), n));
                input.position(input.position() + n);
                return text.toString();
            } catch (CharacterCodingException error) {
                throw new IllegalArgumentException("Invalid crop display text", error);
            }
        }

        private static void strings(ByteBuffer output, List<String> values) {
            count(output, values.size());
            values.forEach(s -> put(output, s));
        }

        private static List<String> strings(ByteBuffer input) {
            int n = count(input);
            var values = new ArrayList<String>(n);
            for (int i = 0; i < n; i++) values.add(text(input));
            return values;
        }

        private static <T> Map<String, T> map(ByteBuffer input, Function<ByteBuffer, T> decode) {
            var result = new TreeMap<String, T>();
            int n = count(input);
            for (int i = 0; i < n; i++) {
                String id = text(input);
                if (result.put(id, decode.apply(input)) != null)
                    throw new IllegalArgumentException("Duplicate display ID " + id);
            }
            return result;
        }
    }
}
