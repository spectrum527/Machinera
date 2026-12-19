package com.machinera.mhera;

import com.machinera.mhera.api.MachineraExtensions;
import com.machinera.mhera.audio.MachineSoundConfig;
import com.machinera.mhera.audio.SoundPlatform;
import com.machinera.mhera.compat.OptionalMods;
import com.machinera.mhera.fluids.FluidContent;
import com.machinera.mhera.forge.ForgePlatform;
import com.machinera.mhera.forge.content.ForgeContent;
import com.machinera.mhera.industrial.BoxPlatform;
import com.machinera.mhera.industrial.ChemicalPoolPlatform;
import com.machinera.mhera.industrial.PowerPlatform;
import com.machinera.mhera.industrial.Radiation;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.machinera.mhera.lifecycle.ServerLifecycle;
import com.machinera.mhera.logistics.TransportPlatform;
import com.machinera.mhera.migration.LegacyConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Forge 1.19.2 entry point for Machinera. */
@Mod("mhera")
public final class Machinera {
    private static final Logger LOG = LoggerFactory.getLogger(Machinera.class);

    /** Constructs one platform and wires the logical server lifecycle on either physical side. */
    public Machinera(FMLJavaModLoadingContext context) {
        LegacyConfig.prepare(FMLPaths.CONFIGDIR.get());
        context.getModEventBus()
                .addListener(
                        (FMLCommonSetupEvent event) ->
                                event.enqueueWork(
                                        () ->
                                                LegacyConfig.rememberEcolera(
                                                        FMLPaths.CONFIGDIR.get())));
        OptionalMods.install(context.getModEventBus());
        var container = context.getContainer();
        var gameBus = MinecraftForge.EVENT_BUS;
        var platform =
                ForgePlatform.create(
                        context.getModEventBus(), gameBus, container, FMLEnvironment.dist);
        container.registerExtensionPoint(ForgePlatform.class, () -> platform);
        ForgeContent.register(context.getModEventBus(), gameBus, platform.services().config());
        com.machinera.mhera.forge.equipment.ForgeGear.install(context.getModEventBus(), gameBus);
        TransportPlatform.register(context.getModEventBus());
        com.machinera.mhera.wrench.WrenchNative.install(gameBus);
        com.machinera.mhera.world.WorldPlatform.install(context.getModEventBus(), gameBus);
        WorkshopPlatform.install(context.getModEventBus());
        ChemicalPoolPlatform.install(context.getModEventBus(), gameBus);
        FluidContent.register(context.getModEventBus());
        PowerPlatform.install(context.getModEventBus(), platform.services().config());
        BoxPlatform.install(context.getModEventBus());
        Radiation.install(
                context.getModEventBus(), net.minecraftforge.common.MinecraftForge.EVENT_BUS);
        SoundPlatform.install(context.getModEventBus(), FMLEnvironment.dist.isClient());
        if (FMLEnvironment.dist.isClient()) MachineSoundConfig.install(context);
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
        var lifecycle = new ServerLifecycle(platform.services().events());
        lifecycle.initialize();
        LOG.info("Machinera (mhera) platform initialized");

        gameBus.addListener(
                (ServerAboutToStartEvent event) -> {
                    lifecycle.start();
                    LOG.info("Machinera server session started");
                });
        gameBus.addListener(
                (LevelEvent.Load event) -> {
                    if (event.getLevel() instanceof ServerLevel level) {
                        String id = level.dimension().location().toString();
                        if (lifecycle.loadWorldIfAbsent(id)) {
                            LOG.info("Machinera world loaded {}", id);
                        } else {
                            LOG.debug("Ignoring duplicate or inactive world load for {}", id);
                        }
                    }
                });
        gameBus.addListener(
                (TickEvent.ServerTickEvent event) -> {
                    if (event.phase == TickEvent.Phase.END && lifecycle.tick() == 1) {
                        LOG.info("Machinera first server tick");
                    }
                });
        gameBus.addListener(
                (LevelEvent.Unload event) -> {
                    if (event.getLevel() instanceof ServerLevel level) {
                        String id = level.dimension().location().toString();
                        if (lifecycle.unloadWorldIfLoaded(id)) {
                            LOG.info("Machinera world unloaded {}", id);
                        } else {
                            LOG.debug("Ignoring duplicate or inactive world unload for {}", id);
                        }
                    }
                });
        gameBus.addListener(
                (ServerStoppedEvent event) -> {
                    try {
                        if (lifecycle.stopIfStarted()) {
                            LOG.info("Machinera server session stopped");
                        }
                    } finally {
                        platform.hostEvents().endServerSession();
                    }
                });
        var info = container.getModInfo();
        LOG.info("Loaded {} {}", info.getDisplayName(), info.getVersion());
    }
}
