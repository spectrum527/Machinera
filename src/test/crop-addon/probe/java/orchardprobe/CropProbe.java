package orchardprobe;

import com.machinera.mhera.api.MachineraExtensions;
import com.machinera.mhera.api.crop.minecraft.CropAccess;
import com.machinera.mhera.api.crop.minecraft.CropFrameAccess;
import com.machinera.mhera.api.crop.minecraft.CropSeedAccess;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Remains installed to inspect the world while the entire provider JAR is absent. */
@Mod("mhera_crop_checks")
public final class CropProbe {
    private boolean started;

    /** Check the production artifact and the cold removal of its add-on. */
    public CropProbe() {
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, this::tick);
    }

    private void tick(ServerTickEvent.Post event) {
        if (started) return;
        started = true;
        var server = event.getServer();
        try {
            var path =
                    ModList.get()
                            .getModContainerById("mhera")
                            .orElseThrow()
                            .getModInfo()
                            .getOwningFile()
                            .getFile()
                            .getFilePath();
            if (!Files.isSameFile(path, Path.of("mods", path.getFileName().toString())))
                throw new AssertionError(path);
            Files.writeString(
                    Path.of(System.getProperty("mhera.crop.phase") + ".jar"),
                    path.getFileName().toString());
            String phase = System.getProperty("mhera.crop.phase");
            if ("pack".equals(phase)) {
                if (ModList.get().isLoaded("orchard"))
                    throw new AssertionError("Java add-on present for JSON-only test");
                twoParents(server.overworld(), "mhera:crop_stick", "garden:rain_grain");
                if (!server.saveEverything(false, true, true))
                    throw new AssertionError("World was not saved");
                Files.writeString(
                        Path.of("pack.passed"), Long.toString(ProcessHandle.current().pid()));
                server.halt(false);
                return;
            }
            if ("write".equals(phase)) {
                if (!MachineraExtensions.loadedIds().contains("mhera_crop_checks"))
                    throw new AssertionError("Second SPI provider was not discovered");
                twoParents(server.overworld(), "validation:open", "mhera:potato");
            }
            boolean retainedData = "orphan".equals(phase);
            if (!"missing".equals(phase) && !retainedData) return;
            var catalog = CropSeedAccess.catalog();
            if (MachineraExtensions.loadedIds().contains("orchard")
                    || (catalog.species("orchard:rain_grain") != null) != retainedData
                    || (catalog.frame("orchard:trio") != null) != retainedData
                    || catalog.frameAvailable("orchard:trio"))
                throw new AssertionError("Unexpected provider or data state in " + phase);
            if (retainedData
                    && catalog.unresolved().stream()
                            .noneMatch(s -> s.contains("orchard:three_parent")))
                throw new AssertionError("No diagnostic for removed algorithm");
            var level = server.overworld();
            var pos = new BlockPos(8, 110, 8);
            level.getChunkAt(pos);
            var before = CropAccess.inspect(level, pos).orElseThrow();
            if (!"orchard:trio".equals(before.frameId())
                    || !"orchard:rain_grain".equals(before.speciesId()))
                throw new AssertionError("Lost missing crop");
            var random = RandomSource.create(1009);
            for (int i = 0; i < 40; i++) level.getBlockState(pos).randomTick(level, pos, random);
            if (!before.equals(CropAccess.inspect(level, pos).orElseThrow())
                    || CropAccess.planHarvest(level, pos).isPresent()
                    || CropAccess.planCare(
                                    level,
                                    pos,
                                    new net.minecraft.world.item.ItemStack(
                                            net.minecraft.world.item.Items.KELP))
                            .isPresent()) throw new AssertionError("Dormant plot changed");
            if (!server.saveEverything(false, true, true))
                throw new AssertionError("World was not saved");
            Files.writeString(
                    Path.of(phase + ".passed"), Long.toString(ProcessHandle.current().pid()));
            server.halt(false);
        } catch (Exception error) {
            throw new IllegalStateException(error);
        }
    }

    private static void twoParents(ServerLevel level, String frame, String expected) {
        var center = new BlockPos(4, 110, 4);
        var random = RandomSource.create(31009);
        level.getChunkAt(center);
        level.setRainLevel(1);
        for (var pos : java.util.List.of(center, center.north(), center.south())) {
            level.setBlockAndUpdate(pos.below(), Blocks.FARMLAND.defaultBlockState());
            boolean empty = pos.equals(center);
            if (!CropFrameAccess.place(level, pos, empty ? frame : "mhera:crop_stick", empty))
                throw new AssertionError("Frame " + pos);
            if (empty) continue;
            var id = pos.equals(center.north()) ? "mhera:wheat" : "mhera:reed";
            var seed = CropSeedAccess.create(id);
            if (!CropAccess.planPlant(level, pos, seed).orElseThrow().commit())
                throw new AssertionError(id);
            int max = CropSeedAccess.catalog().species(id).maxAge();
            for (int i = 0;
                    i < 200 && CropAccess.inspect(level, pos).orElseThrow().age() < max;
                    i++) level.getBlockState(pos).randomTick(level, pos, random);
        }
        for (int i = 0;
                i < 100 && CropAccess.inspect(level, center).orElseThrow().speciesId() == null;
                i++) level.getBlockState(center).randomTick(level, center, random);
        var child = CropAccess.inspect(level, center).orElseThrow();
        if (!expected.equals(child.speciesId()))
            throw new AssertionError("Expected " + expected + " but got " + child);
        if (expected.equals("garden:rain_grain")
                && !child.genome()
                        .values()
                        .keySet()
                        .equals(java.util.Set.of("mhera:growth", "mhera:gain")))
            throw new AssertionError("Unexpected JSON crop genome " + child);
    }
}
