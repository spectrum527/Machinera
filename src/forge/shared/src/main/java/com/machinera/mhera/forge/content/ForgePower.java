package com.machinera.mhera.forge.content;

import com.machinera.mhera.config.ActiveConfig;
import com.machinera.mhera.energy.graph.EnergyGraph;
import com.machinera.mhera.equipment.ChemicalCloudManager;
import com.machinera.mhera.equipment.MeterSampling;
import com.machinera.mhera.platform.CapabilityFacade.Face;
import com.machinera.mhera.platform.ConfigFacade;
import com.machinera.mhera.power.FeNetwork;
import com.machinera.mhera.power.WorldPowerPort;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.IEventBus;

public final class ForgePower {
    private static ConfigFacade config;

    static void register(IEventBus bus, ConfigFacade settings) {
        config = settings;
        bus.addListener(
                (TickEvent.LevelTickEvent event) -> {
                    if (event.phase == TickEvent.Phase.END
                            && event.level instanceof ServerLevel level) {
                        FeNetwork.of(level).settle();
                        MeterSampling.finishTick(level);
                        ChemicalCloudManager.tick(level);
                    }
                });
        bus.addListener(
                (ChunkEvent.Load event) -> {
                    if (event.getLevel() instanceof ServerLevel level)
                        FeNetwork.of(level).invalidate();
                });
        bus.addListener(
                (ChunkEvent.Unload event) -> {
                    if (event.getLevel() instanceof ServerLevel level) {
                        FeNetwork.of(level).invalidate();
                    }
                });
        bus.addListener(
                (LevelEvent.Unload event) -> {
                    if (event.getLevel() instanceof ServerLevel level) {
                        FeNetwork.unload(level);
                        ChemicalCloudManager.clear(level);
                    }
                });
    }

    static <T> T setting(String path, Class<T> type, T fallback) {
        return config.current()
                .map(value -> value.get(ActiveConfig.scalarKey(path, type)))
                .orElse(fallback);
    }

    /** Adds a loaded machine or refreshes its oriented ports after a mode change. */
    public static void attach(BlockEntity entity) {
        if (entity.getLevel() instanceof ServerLevel level
                && entity instanceof WorldPowerPort port) {
            FeNetwork.of(level).attach(port);
            CableBlock.refreshNeighbors(level, entity.getBlockPos());
        }
    }

    static void refresh(BlockEntity entity) {
        attach(entity);
    }

    /** Unregisters a machine without loading adjacent chunks. */
    public static void detach(BlockEntity entity) {
        if (entity.getLevel() instanceof ServerLevel level && entity instanceof WorldPowerPort port)
            FeNetwork.of(level).detach(port);
    }

    /** Checks a currently loaded coordinate. */
    public static boolean contains(ServerLevel level, BlockPos pos) {
        return level.hasChunkAt(pos)
                && level.getBlockEntity(pos) instanceof WorldPowerPort p
                && !p.isRemoved();
    }

    static boolean connectsFace(ServerLevel level, BlockPos pos, Direction face) {
        return com.machinera.mhera.power.NativeEnergy.connected(level, pos, face);
    }

    /** Whether the meter can observe this coordinate. */
    public static boolean metered(ServerLevel level, BlockPos pos) {
        return contains(level, pos);
    }

    interface Endpoint extends WorldPowerPort {
        @Override
        default boolean ranThisTick(ServerLevel level) {
            return level.isPositionEntityTicking(getBlockPos());
        }

        @Override
        default EnergyGraph.Ports energyPorts() {
            var in = EnumSet.noneOf(Face.class);
            var out = EnumSet.noneOf(Face.class);
            for (var d : Direction.values()) {
                var face = Face.valueOf(d.name());
                if (accepts(d)) in.add(face);
                if (emits(d)) out.add(face);
            }
            return new EnergyGraph.Ports(in, out, conducts());
        }

        @Override
        default double offer() {
            return offers();
        }

        default boolean accepts(Direction face) {
            return false;
        }

        default boolean emits(Direction face) {
            return false;
        }

        default boolean conducts() {
            return false;
        }

        default double offers() {
            return 0;
        }

        default double draw(double eu) {
            return 0;
        }

        default double receive(double eu) {
            return 0;
        }
    }
}
