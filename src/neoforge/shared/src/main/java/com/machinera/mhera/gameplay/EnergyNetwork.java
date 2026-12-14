package com.machinera.mhera.gameplay;

import com.machinera.mhera.config.ActiveConfig;
import com.machinera.mhera.energy.graph.EnergyGraph.Ports;
import com.machinera.mhera.equipment.ChemicalCloudManager;
import com.machinera.mhera.equipment.MeterSampling;
import com.machinera.mhera.machine.FuelGenerator;
import com.machinera.mhera.platform.CapabilityFacade.Face;
import com.machinera.mhera.platform.ConfigFacade;
import com.machinera.mhera.power.FeNetwork;
import com.machinera.mhera.power.WorldPowerPort;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Settles EU once per world tick using loaded machines and their connected conductors. */
public final class EnergyNetwork {
    private static final Set<Face> ALL_FACES = Set.of(Face.values());
    private static final Ports SOURCE_PORTS = new Ports(Set.of(), ALL_FACES, false);
    private static final Ports SINK_PORTS = new Ports(ALL_FACES, Set.of(), false);
    private static final ConfigFacade.Key<Float> GENERATOR_RATE =
            ActiveConfig.scalarKey("balance/energy/generator/generator", Float.class);
    private static ConfigFacade config;

    static void install(IEventBus gameBus, ConfigFacade settings) {
        config = settings;
        gameBus.addListener(
                LevelEvent.Unload.class,
                event -> {
                    if (event.getLevel() instanceof ServerLevel level) {
                        FeNetwork.unload(level);
                        ChemicalCloudManager.clear(level);
                    }
                });
        gameBus.addListener(
                ChunkEvent.Load.class,
                event -> {
                    if (event.getLevel() instanceof ServerLevel level) {
                        invalidate(level);
                    }
                });
        gameBus.addListener(
                ChunkEvent.Unload.class,
                event -> {
                    if (event.getLevel() instanceof ServerLevel level) {
                        invalidate(level);
                    }
                });
        gameBus.addListener(
                LevelTickEvent.Post.class,
                event -> {
                    if (event.getLevel() instanceof ServerLevel level) {
                        FeNetwork.of(level).settle();
                        MeterSampling.finishTick(level);
                        ChemicalCloudManager.tick(level);
                    }
                });
    }

    static int generatorRate() {
        var rate = config.current().map(values -> values.get(GENERATOR_RATE)).orElse(1F);
        return Math.clamp(
                Math.round(FuelGenerator.DEFAULT_ENERGY_PER_TICK * rate),
                0,
                FuelGenerator.CAPACITY);
    }

    /** Attaches or refreshes a native electricity endpoint in a loaded level. */
    public static void load(ServerLevel level, WorldPowerPort machine) {
        FeNetwork.of(level).attach(machine);
        CableBlock.refreshNeighbors(level, machine.getBlockPos());
    }

    /** Detaches the exact instance. */
    public static void unload(ServerLevel level, WorldPowerPort machine) {
        FeNetwork.of(level).detach(machine);
    }

    /** Returns true for an installed machine, without loading chunks. */
    public static boolean contains(ServerLevel level, BlockPos pos) {
        return level.hasChunkAt(pos)
                && level.getBlockEntity(pos) instanceof WorldPowerPort p
                && !p.isRemoved();
    }

    static boolean connectsFace(ServerLevel level, BlockPos pos, Direction face) {
        return com.machinera.mhera.power.NativeEnergy.connected(level, pos, face);
    }

    static void invalidate(ServerLevel level) {
        FeNetwork.of(level).invalidate();
    }

    static boolean wasCarryingPower(ServerLevel level, BlockPos pos) {
        return FeNetwork.of(level).active(pos, CableBlock.DETECTOR_INTERVAL);
    }

    /** Whether the meter can observe this loaded cable or device. */
    public static boolean metered(ServerLevel level, BlockPos pos) {
        return contains(level, pos)
                || level.hasChunkAt(pos)
                        && level.getBlockState(pos).getBlock() instanceof CableBlock;
    }

    static Ports ports(IndustrialMachine machine) {
        if (machine.kind() == MachineKind.IRON_FURNACE) return new Ports(Set.of(), Set.of(), false);
        if (machine.kind() == MachineKind.GENERATOR) {
            return SOURCE_PORTS;
        }
        if (!machine.source()) {
            return SINK_PORTS;
        }
        var side = MachineBlock.facing(machine.getBlockState());
        var face = Face.valueOf(side.name());
        return new Ports(EnumSet.complementOf(EnumSet.of(face)), Set.of(face), false);
    }
}
