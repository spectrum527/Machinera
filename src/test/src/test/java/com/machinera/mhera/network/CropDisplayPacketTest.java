package com.machinera.mhera.network;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.api.crop.CropCatalog;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class CropDisplayPacketTest {
    private static final com.machinera.mhera.platform.NetworkFacade.Codec<CropDisplayPacket> CODEC =
            CropDisplayPacket.TYPE.codec();

    @Test
    void syncedDefinitionsPreserveAppearanceAndRevealThresholds() {
        CropCatalog catalog =
                CropCatalog.load(
                        Map.of(
                                "mhera:frames/crop_stick",
                                        Map.of(
                                                "schema",
                                                1,
                                                "appearance",
                                                Map.of("reuse", "mhera:crop_stick")),
                                "mhera:species/wheat",
                                        Map.of(
                                                "schema",
                                                1,
                                                "stages",
                                                8,
                                                "appearance",
                                                Map.of("reuse", "mhera:wheat")),
                                "garden:traits/drought",
                                        Map.of(
                                                "schema",
                                                1,
                                                "type",
                                                "mhera:int",
                                                "default",
                                                1,
                                                "range",
                                                List.of(0, 12),
                                                "visible_at",
                                                7),
                                "garden:species/dry",
                                        Map.of(
                                                "schema",
                                                1,
                                                "traits",
                                                List.of("garden:drought"),
                                                "stages",
                                                16,
                                                "name_key",
                                                "garden.crop.dry",
                                                "appearance",
                                                Map.of("reuse", "mhera:wheat")),
                                "garden:frames/bamboo",
                                        Map.of(
                                                "schema",
                                                1,
                                                "appearance",
                                                Map.of(
                                                        "textures",
                                                        List.of("garden:stem", "garden:cross")))),
                        "mhera:standard");
        var display = CropDisplayPacket.from(catalog);
        var restored = CODEC.decode(ByteBuffer.wrap(CODEC.encode(display)));
        assertEquals(display, restored);
        var plant = restored.species().get("garden:dry");
        assertEquals("garden.crop.dry", plant.key());
        assertEquals(7, plant.scanLevels());
        assertEquals("mhera:blocks/crop/wheat_0", plant.texture(0));
        assertEquals("mhera:blocks/crop/wheat_7", plant.texture(15));
        assertEquals("mhera:blocks/crop/wheat_7", plant.texture(999));
        assertEquals("garden:stem", restored.frameTexture("garden:bamboo", false));
        assertEquals("garden:cross", restored.frameTexture("garden:bamboo", true));
        assertEquals(
                "mhera:blocks/crop/stick_upgraded", restored.frameTexture("absent:frame", true));
        assertEquals(7, restored.traits().get("garden:drought").visibleAt());
    }

    @Test
    void boundedFramesRejectTruncationTrailingBytesAndInvalidResourcePaths() {
        var bytes =
                CODEC.encode(
                        new CropDisplayPacket(
                                Map.of(),
                                Map.of(),
                                Map.of("garden:frame", List.of("garden:stem"))));
        for (int i = 0; i < bytes.length; i++) {
            byte[] truncated = Arrays.copyOf(bytes, i);
            assertThrows(
                    IllegalArgumentException.class, () -> CODEC.decode(ByteBuffer.wrap(truncated)));
        }
        assertThrows(
                IllegalArgumentException.class,
                () -> CODEC.decode(ByteBuffer.wrap(Arrays.copyOf(bytes, bytes.length + 1))));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        CODEC.decode(
                                ByteBuffer.allocate(CropDisplayPacket.TYPE.maxFrameBytes() + 1)));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new CropDisplayPacket(
                                Map.of(),
                                Map.of(),
                                Map.of("garden:frame", List.of("garden:../../unsafe"))));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        CODEC.encode(
                                new CropDisplayPacket(
                                        Map.of(),
                                        Map.of(
                                                "garden:test",
                                                new CropDisplayPacket.Trait("x".repeat(513), 1)),
                                        Map.of())));
    }

    @Test
    void rejectAppearanceCyclesBeforePublishing() {
        var invalid =
                CropCatalog.load(
                        Map.of(
                                "garden:species/a",
                                        Map.of(
                                                "schema",
                                                1,
                                                "stages",
                                                2,
                                                "appearance",
                                                Map.of("reuse", "garden:b")),
                                "garden:species/b",
                                        Map.of(
                                                "schema",
                                                1,
                                                "stages",
                                                2,
                                                "appearance",
                                                Map.of("reuse", "garden:a"))),
                        "mhera:standard");
        assertThrows(IllegalArgumentException.class, () -> CropDisplayPacket.from(invalid));
    }
}
