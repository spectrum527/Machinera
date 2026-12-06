package com.machinera.mhera.power;

/**
 * Immutable specification for a wind/water kinetic rotor registered in {@link RotorRegistry}.
 *
 * @param itemId full namespaced item ID (e.g. {@code mhera:carbon_rotor} or {@code
 *     ecera:iridium_rotor}); bare paths default to {@code mhera:}
 * @param rating efficiency rating percentage (e.g. 70 wood, 100 bronze/iron, 120 steel, 150 carbon)
 * @param windDiameter swept diameter in blocks when mounted on a Wind Kinetic Generator
 * @param waterDiameter swept diameter in blocks when mounted on a Water Kinetic Generator
 * @param bladeWidth visual blade width in model pixels (9..12 for built-in rotors)
 * @param maxDurability maximum rotor wear durability in ticks/20 steps (0 means unbreakable)
 * @param maxSafeWind maximum wind strength before accelerated over-wind wear applies
 * @param waterAllowed whether this rotor may be installed in a Water Kinetic Generator
 * @param texture full or relative rotor texture location (e.g. {@code
 *     ecera:textures/item/iridium_rotor_model.png} or {@code
 *     textures/items/rotor/carbon_rotor_model.png})
 */
public record RotorSpec(
        String itemId,
        int rating,
        int windDiameter,
        int waterDiameter,
        int bladeWidth,
        int maxDurability,
        int maxSafeWind,
        boolean waterAllowed,
        String texture) {
    public RotorSpec {
        if (itemId == null || itemId.isBlank()) {
            throw new IllegalArgumentException("itemId must not be blank");
        }
        itemId = itemId.contains(":") ? itemId : "mhera:" + itemId;
        if (rating <= 0) {
            throw new IllegalArgumentException("rating must be positive");
        }
        if (windDiameter <= 0 || waterDiameter <= 0) {
            throw new IllegalArgumentException("diameters must be positive");
        }
        if (bladeWidth <= 0) {
            throw new IllegalArgumentException("bladeWidth must be positive");
        }
        if (maxDurability < 0 || maxSafeWind < 0) {
            throw new IllegalArgumentException("maxDurability and maxSafeWind must be >= 0");
        }
        if (texture == null || texture.isBlank()) {
            throw new IllegalArgumentException("texture must not be blank");
        }
    }

    /** Resource namespace of {@link #texture()}, defaulting to {@code mhera}. */
    public String textureNamespace() {
        int colon = texture.indexOf(':');
        return colon > 0 ? texture.substring(0, colon) : "mhera";
    }

    /**
     * Resource path of {@link #texture()} normalized with leading {@code textures/} and trailing
     * {@code .png} suitable for NeoForge entity render layers.
     */
    public String texturePath() {
        int colon = texture.indexOf(':');
        String raw = colon >= 0 ? texture.substring(colon + 1) : texture;
        if (!raw.startsWith("textures/")) {
            raw = "textures/" + raw;
        }
        if (!raw.endsWith(".png")) {
            raw = raw + ".png";
        }
        return raw;
    }

    /**
     * Sprite path for the block atlas (leading {@code textures/} and trailing {@code .png}
     * stripped), used on Forge 1.19.2.
     */
    public String spritePath() {
        String full = texturePath();
        return full.substring("textures/".length(), full.length() - ".png".length());
    }
}
