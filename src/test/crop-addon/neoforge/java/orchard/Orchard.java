package orchard;

import java.nio.file.Files;
import java.nio.file.Path;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The production-style add-on is a separate mod, never a source set inside Machinera. */
@Mod("orchard")
public final class Orchard {
    /** Only the integration runner sets this property. Discovery itself is entirely SPI-based. */
    public Orchard() {
        String phase = System.getProperty("mhera.crop.phase");
        if (phase != null) {
            NeoForge.EVENT_BUS.addListener(
                    ServerTickEvent.Post.class,
                    event -> {
                        if (started) return;
                        started = true;
                        var server = event.getServer();
                        try {
                            var path =
                                    ModList.get()
                                            .getModContainerById("orchard")
                                            .orElseThrow()
                                            .getModInfo()
                                            .getOwningFile()
                                            .getFile()
                                            .getFilePath();
                            if (!Files.isSameFile(
                                    path, Path.of("mods", path.getFileName().toString())))
                                throw new AssertionError(path);
                            CropScenario.run(server.overworld(), phase);
                            if (!server.saveEverything(false, true, true))
                                throw new AssertionError("World was not saved");
                            Files.writeString(
                                    Path.of(phase + ".passed"),
                                    Long.toString(ProcessHandle.current().pid()));
                        } catch (Exception failure) {
                            throw new IllegalStateException(failure);
                        } finally {
                            server.halt(false);
                        }
                    });
        }
    }

    private boolean started;
}
