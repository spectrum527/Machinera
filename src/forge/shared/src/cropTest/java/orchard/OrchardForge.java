package orchard;

import com.machinera.mhera.api.crop.minecraft.CropAccess;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.minecraft.core.BlockPos;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/** Dedicated-server driver for the independent SPI test add-on. */
@Mod("orchard")
public final class OrchardForge {
    private final String phase = System.getProperty("mhera.crop.phase", "");
    private boolean finished;
    private OrchardMachines machines;

    /** Only the isolated integration launch requests an automatic test and shutdown. */
    public OrchardForge() {
        if (!phase.isEmpty()) MinecraftForge.EVENT_BUS.addListener(this::tick);
    }

    private void tick(TickEvent.ServerTickEvent event) {
        if (finished || event.phase != TickEvent.Phase.END) return;
        var server = event.getServer();
        var report = new Properties();
        report.setProperty("phase", phase);
        report.setProperty("pid", Long.toString(ProcessHandle.current().pid()));
        try {
            checkInstalled("mhera", report);
            checkInstalled("orchard", report);
            var level = server.overworld();
            if (machines == null) {
                if ("restored-provider".equals(phase)) {
                    var center = new BlockPos(8, 110, 8);
                    level.getChunkAt(center);
                    var before = CropAccess.inspect(level, center).orElseThrow();
                    if (before.age() != 2 || before.nutrients() != 25)
                        throw new AssertionError("Dormant state lost " + before);
                    CropScenario.run(level, "recovered");
                    // Return to the regrowth stage for the independent data-removal test.
                    if (!CropAccess.planHarvest(level, center).orElseThrow().commit()
                            || CropAccess.inspect(level, center).orElseThrow().age() != 2)
                        throw new AssertionError("Restored provider did not resume harvest");
                    report.setProperty("restored-provider-harvest", "passed");
                } else {
                    CropScenario.run(level, phase);
                }
                if ("write".equals(phase)) {
                    machines = new OrchardMachines();
                    machines.setUp(level);
                    return;
                }
                OrchardMachines.checkTank(level);
                report.setProperty("matron-tank-reload", "passed");
                if ("read".equals(phase)) {
                    int result =
                            server.getCommands()
                                    .getDispatcher()
                                    .execute(
                                            "mhera config reload",
                                            server.createCommandSourceStack().withPermission(2));
                    if (result <= 0)
                        throw new AssertionError("Config without crops section rejected");
                    report.setProperty("legacy-config-reload", "passed");
                }
            } else if (!machines.checkTick(level, report)) {
                return;
            }
            if (!server.saveEverything(false, true, true))
                throw new AssertionError("World was not saved");
            report.setProperty("status", "passed");
        } catch (Throwable failure) {
            var trace = new StringWriter();
            failure.printStackTrace(new PrintWriter(trace));
            report.setProperty("status", "failed");
            report.setProperty("problem", trace.toString());
        }
        finished = true;
        try (var writer = Files.newBufferedWriter(Path.of("crop-run.properties"))) {
            report.store(writer, "Machinera crop integration");
        } catch (IOException failed) {
            throw new IllegalStateException("Cannot write crop integration result", failed);
        } finally {
            server.halt(false);
        }
    }

    private static void checkInstalled(String id, Properties report) throws IOException {
        var path = ModList.get().getModFileById(id).getFile().getFilePath();
        var name = path.getFileName().toString();
        if (!Files.isSameFile(path, Path.of("mods", name))) throw new AssertionError(path);
        report.setProperty(id, name);
    }
}
