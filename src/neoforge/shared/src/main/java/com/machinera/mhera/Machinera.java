package com.machinera.mhera;

import com.machinera.mhera.api.MachineraExtensions;
import com.machinera.mhera.audio.MachineSoundConfig;
import com.machinera.mhera.audio.SoundPlatform;
import com.machinera.mhera.compat.OptionalMods;
import com.machinera.mhera.fluids.FluidContent;
import com.machinera.mhera.gameplay.IndustrialContent;
import com.machinera.mhera.industrial.BoxPlatform;
import com.machinera.mhera.industrial.ChemicalPoolPlatform;
import com.machinera.mhera.industrial.PowerPlatform;
import com.machinera.mhera.industrial.Radiation;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.machinera.mhera.lifecycle.ServerLifecycle;
import com.machinera.mhera.logistics.TransportPlatform;
import com.machinera.mhera.migration.LegacyConfig;
import com.machinera.mhera.platform.NeoForgePlatform;
import com.machinera.mhera.platform.NeoForgeVersion;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Loader entry point for Machinera. */
@Mod("mhera")
public final class Machinera {
    private static final Logger LOG = LoggerFactory.getLogger(Machinera.class);

    /** Called by NeoForge when the mod is constructed. */
    public Machinera(IEventBus modBus, ModContainer container, Dist dist) {
        LegacyConfig.prepare(FMLPaths.CONFIGDIR.get());
        modBus.addListener(
                FMLCommonSetupEvent.class,
                event ->
                        event.enqueueWork(
                                () -> LegacyConfig.rememberEcolera(FMLPaths.CONFIGDIR.get())));
        OptionalMods.install(modBus);
        var platform = new NeoForgePlatform(modBus, NeoForge.EVENT_BUS, container, dist);
        IndustrialContent.install(modBus, NeoForge.EVENT_BUS, platform.services().config(), dist);
        TransportPlatform.install(modBus);
        com.machinera.mhera.wrench.WrenchNative.install(NeoForge.EVENT_BUS);
        com.machinera.mhera.world.WorldPlatform.install(
                modBus, NeoForge.EVENT_BUS, dist == Dist.CLIENT);
        WorkshopPlatform.install(modBus);
        ChemicalPoolPlatform.install(modBus, NeoForge.EVENT_BUS);
        FluidContent.register(modBus, dist == Dist.CLIENT);
        PowerPlatform.install(modBus, platform.services().config());
        if (dist == Dist.CLIENT) com.machinera.mhera.industrial.ChargeTypes.installRenderer(modBus);
        BoxPlatform.install(modBus);
        if (dist == Dist.CLIENT) {
            BoxPlatform.installScreens(modBus);
            com.machinera.mhera.logistics.TankMenus.clients(modBus);
        }
        Radiation.install(modBus, net.neoforged.neoforge.common.NeoForge.EVENT_BUS);
        SoundPlatform.install(modBus, dist == Dist.CLIENT);
        if (dist == Dist.CLIENT) MachineSoundConfig.install(container);
        var extensions =
                MachineraExtensions.loadOnce(
                        (providerId, error) ->
                                LOG.error(
                                        "Failed to initialize MachineraExtensionProvider {}",
                                        providerId,
                                        error));
        if (!extensions.isEmpty()) {
            LOG.info("Loaded Machinera extension providers: {}", extensions);
        }
        container.registerExtensionPoint(NeoForgePlatform.class, platform);
        bindServerEvents(NeoForge.EVENT_BUS, platform);

        var metadata = container.getModInfo();
        LOG.info("Loaded {} {}", metadata.getDisplayName(), metadata.getVersion());
    }

    private static void bindServerEvents(IEventBus gameBus, NeoForgePlatform platform) {
        var lifecycle = new ServerLifecycle(platform.services().events());
        lifecycle.initialize();
        LOG.info("Machinera (mhera) platform initialized");
        gameBus.addListener(
                ServerAboutToStartEvent.class,
                event -> {
                    lifecycle.start();
                    LOG.info("Machinera server session started");
                });
        gameBus.addListener(
                LevelEvent.Load.class,
                event -> {
                    if (event.getLevel() instanceof ServerLevel level) {
                        String id = NeoForgeVersion.dimension(level);
                        if (lifecycle.loadWorldIfAbsent(id)) {
                            LOG.info("Machinera world loaded {}", id);
                        } else {
                            LOG.debug("Ignoring duplicate or inactive world load for {}", id);
                        }
                    }
                });
        gameBus.addListener(
                ServerTickEvent.Post.class,
                event -> {
                    if (lifecycle.tick() == 1) {
                        LOG.info("Machinera first server tick");
                    }
                });
        gameBus.addListener(
                LevelEvent.Unload.class,
                event -> {
                    if (event.getLevel() instanceof ServerLevel level) {
                        String id = NeoForgeVersion.dimension(level);
                        if (lifecycle.unloadWorldIfLoaded(id)) {
                            LOG.info("Machinera world unloaded {}", id);
                        } else {
                            LOG.debug("Ignoring duplicate or inactive world unload for {}", id);
                        }
                    }
                });
        gameBus.addListener(
                ServerStoppedEvent.class,
                event -> {
                    try {
                        if (lifecycle.stopIfStarted()) {
                            LOG.info("Machinera server session stopped");
                        }
                    } finally {
                        platform.hostEvents().endServerSession();
                    }
                });
    }
}
