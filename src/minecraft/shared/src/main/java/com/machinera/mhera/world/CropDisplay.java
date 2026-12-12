package com.machinera.mhera.world;

import com.machinera.mhera.api.crop.CropCatalog;
import com.machinera.mhera.api.crop.CropGenome;
import com.machinera.mhera.network.CropDisplayPacket;
import com.machinera.mhera.platform.NetworkFacade;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

/** Presentation-only registry for dynamic plots and seed bags on the two logical sides. */
public final class CropDisplay {
    private record Local(long revision, CropDisplayPacket packet, byte[] bytes) {}

    private record Remote(Thread thread, CropDisplayPacket packet) {}

    private static volatile Local local;
    private static volatile Remote remote;

    private CropDisplay() {}

    /** Binds the current connection's complete display projection before protocol negotiation. */
    public static void install(NetworkFacade network) {
        network.register(CropDisplayPacket.TYPE);
        network.bindReceiver(
                CropDisplayPacket.TYPE,
                (message, peer) -> remote = new Remote(Thread.currentThread(), message));
    }

    /** Called when a client leaves a world, including an integrated server. */
    public static void disconnected() {
        remote = null;
    }

    /** Payload already checked against the packet budget before the catalog was published. */
    public static byte[] encoded() {
        return local(CropData.catalog()).bytes().clone();
    }

    static void validate(CropCatalog catalog) {
        local(catalog);
    }

    private static Local local(CropCatalog catalog) {
        var value = local;
        if (value == null || value.revision() != catalog.revision()) {
            var packet = CropDisplayPacket.from(catalog);
            value =
                    new Local(
                            catalog.revision(),
                            packet,
                            CropDisplayPacket.TYPE.codec().encode(packet));
            local = value;
        }
        return value;
    }

    static CropDisplayPacket snapshot() {
        var view = remote;
        if (view != null && view.thread() == Thread.currentThread()) return view.packet();
        return local(CropData.catalog()).packet();
    }

    static boolean available(String id) {
        var plant = snapshot().species().get(id);
        return plant != null && plant.available();
    }

    static Component name(String id) {
        var plant = snapshot().species().get(id);
        if (plant == null || !plant.available())
            return Component.translatable("mhera.world.crop.missing", id);
        return label(plant.key(), id);
    }

    static int maxScan(String id) {
        var plant = snapshot().species().get(id);
        return plant == null ? 4 : plant.scanLevels();
    }

    private static Component label(String key, String fallback) {
        var client = remote;
        if (client != null
                && client.thread() == Thread.currentThread()
                && !Language.getInstance().has(key)) return Component.literal(fallback);
        return Component.translatable(key);
    }

    static List<Component> traits(String speciesId, CropGenome genes, int scan) {
        var catalog = snapshot();
        var plant = catalog.species().get(speciesId);
        if (plant == null) return List.of();
        var lines = new ArrayList<Component>();
        for (String id : plant.traits()) {
            var trait = catalog.traits().get(id);
            if (trait == null) {
                lines.add(Component.translatable("mhera.world.crop.missing", id));
                continue;
            }
            if (trait.visibleAt() > scan) continue;
            String value = genes.values().get(id);
            if (value == null) continue;
            var key = trait.key();
            if (key.equals("mhera.world.analyzer.growth")
                    || key.equals("mhera.world.analyzer.gain")
                    || key.equals("mhera.world.analyzer.resistance")) {
                lines.add(Component.translatable(key, value));
            } else {
                lines.add(
                        Component.translatable(
                                "mhera.world.analyzer.trait",
                                label(key, id),
                                Component.literal(value)));
            }
        }
        return List.copyOf(lines);
    }
}
