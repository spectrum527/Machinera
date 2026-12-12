package orchardprobe;

import com.machinera.mhera.api.MachineraExtensions;
import com.machinera.mhera.api.crop.PlotSnapshot;
import com.machinera.mhera.api.crop.minecraft.CropAccess;
import com.machinera.mhera.api.crop.minecraft.CropFrameAccess;
import com.machinera.mhera.api.crop.minecraft.CropSeedAccess;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/** Checks the installed crop API without linking against any classes in the Orchard fixture. */
@Mod("mhera_crop_checks")
public final class ForgeCropProbe {
    private final String phase = System.getProperty("mhera.crop.phase", "");
    private boolean started;

    /** Only participate in explicitly requested test launches. */
    public ForgeCropProbe() {
        if (Set.of("pack", "write", "missing-provider").contains(phase)) {
            MinecraftForge.EVENT_BUS.addListener(this::tick);
        }
    }

    private void tick(TickEvent.ServerTickEvent event) {
        if (started || event.phase != TickEvent.Phase.END) return;
        started = true;
        var server = event.getServer();
        boolean competing = phase.equals("write");
        var report = new Properties();
        report.setProperty("phase", phase);
        report.setProperty("pid", Long.toString(ProcessHandle.current().pid()));
        try {
            var providers = MachineraExtensions.loadedIds();
            check(providers.contains("mhera_crop_checks"), "Missing probe SPI");
            check(providers.contains("orchard") == competing, "Unexpected Orchard SPI state");
            check(ModList.get().isLoaded("orchard") == competing, "Unexpected Orchard mod state");
            for (String id : List.of("mhera", "mhera_crop_checks")) {
                var path = ModList.get().getModFileById(id).getFile().getFilePath();
                String name = path.getFileName().toString();
                check(Files.isSameFile(path, Path.of("mods", name)), "Wrong artifact " + path);
                report.setProperty(id, name);
            }
            var level = server.overworld();
            var catalog = CropSeedAccess.catalog();
            if (competing) {
                check(
                        catalog.data("rules")
                                .keySet()
                                .containsAll(Set.of("validation:a", "validation:z")),
                        "Missing competing rules");
                twoParents(level, "validation:open", "mhera:potato");
                report.setProperty("override-order", "passed");
            } else if (phase.equals("pack")) {
                check(
                        catalog.frame("validation:open") == null
                                && catalog.species("orchard:rain_grain") == null,
                        "Test content leaked into pack world");
                var child = twoParents(level, "mhera:crop_stick", "garden:rain_grain");
                check(
                        child.genome()
                                .values()
                                .keySet()
                                .equals(Set.of("mhera:growth", "mhera:gain")),
                        "Unexpected JSON crop traits " + child);
                report.setProperty("rain-offspring", child.speciesId());
            } else {
                missingProvider(level);
                report.setProperty("missing-provider-retained-data", "passed");
            }
            // The Orchard driver owns save and shutdown in the shared two-provider process.
            if (!competing) check(server.saveEverything(false, true, true), "World was not saved");
            report.setProperty("status", "passed");
            String filename = competing ? "competing.properties" : "crop-run.properties";
            try (var writer = Files.newBufferedWriter(Path.of(filename))) {
                report.store(writer, "Forge crop probe");
            }
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot write crop probe report", failure);
        } finally {
            if (!competing) server.halt(false);
        }
    }

    private static PlotSnapshot twoParents(ServerLevel level, String frame, String expected) {
        var center = new BlockPos(12, 110, 12);
        var random = RandomSource.create(31009);
        level.getChunkAt(center);
        level.setRainLevel(1);
        check(level.isRainingAt(center), "Rain did not reach crop");
        for (var pos : List.of(center, center.north(), center.south())) {
            level.setBlockAndUpdate(pos.below(), Blocks.FARMLAND.defaultBlockState());
            boolean empty = pos.equals(center);
            check(
                    CropFrameAccess.place(level, pos, empty ? frame : "mhera:crop_stick", empty),
                    "Frame " + pos);
            if (empty) continue;
            var id = pos.equals(center.north()) ? "mhera:wheat" : "mhera:reed";
            var seed = CropSeedAccess.create(id);
            check(CropAccess.planPlant(level, pos, seed).orElseThrow().commit(), "Plant " + id);
            int max = CropSeedAccess.catalog().species(id).maxAge();
            for (int i = 0; i < 240 && inspect(level, pos).age() < max; i++) {
                level.getBlockState(pos).randomTick(level, pos, random);
            }
            check(inspect(level, pos).age() == max, "Immature parent " + id);
        }
        for (int i = 0; i < 100 && inspect(level, center).speciesId() == null; i++) {
            level.getBlockState(center).randomTick(level, center, random);
        }
        var child = inspect(level, center);
        check(expected.equals(child.speciesId()), "Expected " + expected + " but got " + child);
        return child;
    }

    private static void missingProvider(ServerLevel level) {
        var catalog = CropSeedAccess.catalog();
        check(
                catalog.frame("orchard:trio") != null
                        && catalog.species("orchard:rain_grain") != null,
                "Orchard data removed together with its SPI");
        check(
                catalog.unresolved().stream()
                        .anyMatch(issue -> issue.contains("orchard:three_parent")),
                "Algorithm unexpectedly resolved");
        var center = new BlockPos(8, 110, 8);
        level.getChunkAt(center);
        var before = inspect(level, center);
        check(
                "orchard:trio".equals(before.frameId())
                        && "orchard:rain_grain".equals(before.speciesId())
                        && before.crossed()
                        && before.age() == 2
                        && before.nutrients() == 25
                        && before.genome()
                                .values()
                                .equals(Map.of("orchard:drought", "20", "orchard:flower", "white")),
                "Lost plot " + before);
        var random = RandomSource.create(1009);
        for (int i = 0; i < 40; i++) level.getBlockState(center).randomTick(level, center, random);
        check(
                before.equals(inspect(level, center)),
                "Unresolved frame changed " + inspect(level, center));
        check(
                CropAccess.planHarvest(level, center).isEmpty()
                        && CropAccess.planPlant(level, center, new ItemStack(Items.POTATO))
                                .isEmpty()
                        && CropAccess.planCare(level, center, new ItemStack(Items.KELP)).isEmpty(),
                "Dormant frame accepted an operation");
        // A sibling on an ordinary frame still has all its dependencies.
        var sibling = center.south();
        var active = inspect(level, sibling);
        for (int i = 0; i < 32; i++)
            level.getBlockState(sibling).randomTick(level, sibling, random);
        check(
                inspect(level, sibling).age() > active.age()
                        && CropAccess.planHarvest(level, sibling).isPresent(),
                "Independent frame incorrectly suspended");
    }

    private static PlotSnapshot inspect(ServerLevel level, BlockPos pos) {
        return CropAccess.inspect(level, pos).orElseThrow();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
