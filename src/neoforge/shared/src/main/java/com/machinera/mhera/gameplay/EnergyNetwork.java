package com.machinera.mhera.gameplay;

import com.machinera.mhera.config.ActiveConfig;
import com.machinera.mhera.content.PowerGrid;
import com.machinera.mhera.energy.graph.EnergyGraph;
import com.machinera.mhera.energy.graph.EnergyGraph.Ports;
import com.machinera.mhera.energy.graph.EnergyGraph.Position;
import com.machinera.mhera.energy.graph.EnergyGraph.Route;
import com.machinera.mhera.equipment.ChemicalCloudManager;
import com.machinera.mhera.equipment.MeterSampling;
import com.machinera.mhera.industrial.CableShock;
import com.machinera.mhera.machine.FuelGenerator;
import com.machinera.mhera.platform.CapabilityFacade.Face;
import com.machinera.mhera.platform.ConfigFacade;
import com.machinera.mhera.power.WorldPowerPort;
import com.machinera.mhera.world.CableColors;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    private static final List<Ports> CABLE_PORTS =
            java.util.stream.IntStream.rangeClosed(0, 15)
                    .mapToObj(color -> new Ports(ALL_FACES, ALL_FACES, true, color))
                    .toList();
    private static final Ports SOURCE_PORTS = new Ports(Set.of(), ALL_FACES, false);
    private static final Ports SINK_PORTS = new Ports(ALL_FACES, Set.of(), false);
    private static final ConfigFacade.Key<Boolean> ROUND_LOSS =
            ActiveConfig.scalarKey("misc/roundEnetLoss", Boolean.class);
    private static final ConfigFacade.Key<Boolean> CABLE_MELTDOWN =
            ActiveConfig.scalarKey("misc/enableEnetCableMeltdown", Boolean.class);
    private static final ConfigFacade.Key<Boolean> MACHINE_OVERLOAD =
            ActiveConfig.scalarKey("misc/enableEnetExplosions", Boolean.class);
    private static final ConfigFacade.Key<Float> GENERATOR_RATE =
            ActiveConfig.scalarKey("balance/energy/generator/generator", Float.class);
    private static final int MAX_PACKETS_PER_TICK = 256;
    private static final Map<ServerLevel, EnergyNetwork> WORLDS = new HashMap<>();
    private static ConfigFacade config;

    private final Map<Position, WorldPowerPort> machines = new LinkedHashMap<>();
    private final Map<Position, List<Route>> routes = new HashMap<>();
    private final Map<Position, Long> energizedDetectors = new HashMap<>();
    private final Set<net.minecraft.world.level.ChunkPos> trackedChunks = new HashSet<>();
    private boolean dirty = true;

    static void install(IEventBus gameBus, ConfigFacade settings) {
        config = settings;
        gameBus.addListener(
                LevelEvent.Unload.class,
                event -> {
                    if (event.getLevel() instanceof ServerLevel level) {
                        WORLDS.remove(level);
                        ChemicalCloudManager.clear(level);
                    }
                });
        gameBus.addListener(
                ChunkEvent.Load.class,
                event -> {
                    if (event.getLevel() instanceof ServerLevel level) {
                        invalidateChunk(level, event.getChunk().getPos());
                    }
                });
        gameBus.addListener(
                ChunkEvent.Unload.class,
                event -> {
                    if (event.getLevel() instanceof ServerLevel level) {
                        invalidateChunk(level, event.getChunk().getPos());
                    }
                });
        gameBus.addListener(
                LevelTickEvent.Post.class,
                event -> {
                    if (event.getLevel() instanceof ServerLevel level) {
                        var network = WORLDS.get(level);
                        if (network != null) {
                            network.settle(level);
                        }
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
        var ports = machine.energyPorts();
        if (ports.inputs().isEmpty() && ports.outputs().isEmpty() && !machine.conducts()) {
            unload(level, machine);
            CableBlock.refreshNeighbors(level, machine.getBlockPos());
            return;
        }
        var network = WORLDS.computeIfAbsent(level, ignored -> new EnergyNetwork());
        var pos = machine.getBlockPos();
        network.machines.put(position(pos), machine);
        network.trackPosition(pos);
        network.dirty = true;
        CableBlock.refreshNeighbors(level, pos);
    }

    /** Withdraws a native endpoint, matching its instance to avoid removing a replacement. */
    public static void unload(ServerLevel level, WorldPowerPort machine) {
        var network = WORLDS.get(level);
        var pos = machine.getBlockPos();
        if (network != null && network.machines.remove(position(pos), machine)) {
            network.dirty = true;
            if (network.machines.isEmpty()) {
                WORLDS.remove(level);
            }
        }
    }

    /** Whether a loaded position is currently registered in this level's electrical network. */
    public static boolean contains(ServerLevel level, BlockPos pos) {
        var network = WORLDS.get(level);
        return network != null && network.machines.containsKey(position(pos));
    }

    static boolean connectsFace(ServerLevel level, BlockPos pos, Direction neighborFace) {
        var network = WORLDS.get(level);
        if (network == null) return false;
        var machine = network.machines.get(position(pos));
        if (machine == null || machine.isRemoved()) return false;
        var ports = machine.energyPorts();
        if (neighborFace == null) {
            return !ports.inputs().isEmpty() || !ports.outputs().isEmpty() || machine.conducts();
        }
        var face = Face.valueOf(neighborFace.name());
        return ports.inputs().contains(face) || ports.outputs().contains(face);
    }

    static void invalidate(ServerLevel level) {
        var network = WORLDS.get(level);
        if (network != null) {
            network.dirty = true;
        }
    }

    private static void invalidateChunk(
            ServerLevel level, net.minecraft.world.level.ChunkPos chunk) {
        var network = WORLDS.get(level);
        if (network != null && network.trackedChunks.contains(chunk)) {
            network.dirty = true;
        }
    }

    static boolean wasCarryingPower(ServerLevel level, BlockPos pos) {
        var network = WORLDS.get(level);
        if (network == null) return false;
        var key = position(pos);
        Long last = network.energizedDetectors.get(key);
        if (last == null) return false;
        if (level.getGameTime() - last <= CableBlock.DETECTOR_INTERVAL) return true;
        network.energizedDetectors.remove(key, last);
        return false;
    }

    /** Checks whether this loaded position belongs to a conductor or electricity endpoint. */
    public static boolean metered(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return false;
        if (level.getBlockState(pos).getBlock() instanceof CableBlock) return true;
        if (contains(level, pos)) return true;
        if (!(level.getBlockEntity(pos) instanceof WorldPowerPort port) || port.isRemoved())
            return false;
        var ports = port.energyPorts();
        return port.conducts() || !ports.inputs().isEmpty() || !ports.outputs().isEmpty();
    }

    private static boolean activeForNetwork(WorldPowerPort machine, ServerLevel level) {
        return !machine.isRemoved() && (machine.passiveNetworkNode() || machine.ranThisTick(level));
    }

    private void settle(ServerLevel level) {
        long now = level.getGameTime();
        if (now % 64 == 0 && !energizedDetectors.isEmpty()) {
            energizedDetectors.values().removeIf(last -> now - last > CableBlock.DETECTOR_INTERVAL);
        }
        var sources = new ArrayList<Source>();
        for (var entry : machines.entrySet()) {
            var machine = entry.getValue();
            if (machine.source() && activeForNetwork(machine, level)) {
                double offer = machine.offer();
                int packets = Math.max(0, Math.min(machine.packetsPerTick(), MAX_PACKETS_PER_TICK));
                if (Double.isFinite(offer) && offer > 0 && packets > 0) {
                    sources.add(new Source(entry.getKey(), machine, offer, packets));
                }
            }
        }
        if (sources.isEmpty()) {
            return;
        }
        var active = config.current();
        boolean roundLoss = active.map(values -> values.get(ROUND_LOSS)).orElse(true);
        boolean meltdown = active.map(values -> values.get(CABLE_MELTDOWN)).orElse(true);
        boolean overload =
                meltdown && active.map(values -> values.get(MACHINE_OVERLOAD)).orElse(true);
        var round = new Round(roundLoss, meltdown, overload, new CableShock());
        int offset = level.getRandom().nextInt(sources.size());
        for (int i = 0; i < sources.size(); i++) {
            var source = sources.get((offset + i) % sources.size());
            for (int packet = 0; packet < source.packets(); packet++) {
                if (!send(level, source, round)) break;
            }
        }
        round.shocks.apply(level);
    }

    private boolean send(ServerLevel level, Source source, Round round) {
        if (dirty) {
            rebuild(level);
        }
        var destinations = routes.get(source.position());
        if (destinations == null || destinations.isEmpty() || source.machine().isRemoved()) {
            return false;
        }
        double budget = Math.min(source.offer(), source.machine().offer());
        double initialBudget = budget;
        int offset = level.getRandom().nextInt(destinations.size());
        for (int i = 0; i < destinations.size() && budget > 0; i++) {
            var route = destinations.get((i + offset) % destinations.size());
            var sink = machines.get(route.sink());
            if (sink != null && activeForNetwork(sink, level)) {
                double debit =
                        PowerGrid.transfer(budget, route.rawLoss(), round.roundLoss, sink::receive);
                if (debit > 0) {
                    source.machine().draw(debit);
                    budget -= debit;
                    double loss = round.roundLoss ? Math.floor(route.rawLoss()) : route.rawLoss();
                    record(level, source, route, sink, debit, debit - loss);
                    afterTransfer(level, route, sink, initialBudget, debit, loss, round);
                    if (dirty) {
                        return true;
                    }
                }
            }
        }
        return budget < initialBudget;
    }

    private static void record(
            ServerLevel level,
            Source source,
            Route route,
            WorldPowerPort sink,
            double sent,
            double received) {
        if (!MeterSampling.watching(level)) return;
        MeterSampling.transfer(
                level,
                source.machine().getBlockPos(),
                sink.getBlockPos(),
                sent,
                received,
                source.offer());
        for (var cable : route.conductors()) {
            MeterSampling.conductor(level, blockPos(cable), received, source.offer());
        }
    }

    private void afterTransfer(
            ServerLevel level,
            Route route,
            WorldPowerPort sink,
            double packetVoltage,
            double debit,
            double loss,
            Round round) {
        for (var conductor : route.conductors()) {
            BlockPos pos = blockPos(conductor);
            if (level.getBlockState(pos).getBlock() instanceof CableBlock cable) {
                if (cable.exposed) round.shocks.record(pos, debit - loss);
                if (cable.detector()) {
                    energizedDetectors.put(conductor, level.getGameTime());
                }
                if (round.meltdown && debit > cable.packetLimit() + 1) {
                    level.destroyBlock(pos, false);
                    dirty = true;
                }
            } else {
                var custom = machines.get(conductor);
                if (custom == null
                        && level.hasChunkAt(pos)
                        && level.getBlockEntity(pos) instanceof WorldPowerPort worldPort) {
                    custom = worldPort;
                }
                if (custom != null && !custom.isRemoved() && custom.conducts()) {
                    if (custom.exposedConductor()) {
                        round.shocks.record(pos, debit - loss);
                    }
                    if (round.meltdown && debit > custom.packetLimit() + 1) {
                        level.destroyBlock(pos, false);
                        dirty = true;
                    }
                }
            }
        }
        double arrivedVoltage = packetVoltage - loss;
        if (round.overload && arrivedVoltage > sink.packetLimit() && !sink.isRemoved()) {
            if (!sink.onOverload(level, arrivedVoltage)) {
                com.machinera.mhera.power.WorldEnergy.defaultOverload(level, sink.getBlockPos());
            }
            dirty = true;
        }
    }

    private void rebuild(ServerLevel level) {
        var graph = new EnergyGraph();
        var pending = new ArrayDeque<BlockPos>();
        var visited = new HashSet<BlockPos>();
        var losses = new HashMap<Position, Double>();
        trackedChunks.clear();
        for (var entry : machines.entrySet()) {
            var machine = entry.getValue();
            var ports = machine.energyPorts();
            if (machine.conducts()) {
                var conductorPorts =
                        ports.conductor()
                                ? ports
                                : new Ports(ports.inputs(), ports.outputs(), true, ports.color());
                graph.put(entry.getKey(), conductorPorts);
                losses.put(entry.getKey(), Math.max(0.0, machine.lineLoss()));
            } else {
                graph.put(entry.getKey(), ports);
            }
            trackPosition(machine.getBlockPos());
            addNeighbors(machine.getBlockPos(), pending, visited);
        }
        while (!pending.isEmpty()) {
            var pos = pending.removeFirst();
            if (!level.hasChunkAt(pos)) {
                continue;
            }
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof CableBlock cable && cable.conducts(state)) {
                var node = position(pos);
                graph.put(node, CABLE_PORTS.get(CableColors.color(state)));
                losses.put(node, PowerGrid.cableLoss(cable.path));
                trackPosition(pos);
                addNeighbors(pos, pending, visited);
            } else if (level.getBlockEntity(pos) instanceof WorldPowerPort port
                    && !port.isRemoved()
                    && port.conducts()) {
                var node = position(pos);
                var ports = port.energyPorts();
                var conductorPorts =
                        ports.conductor()
                                ? ports
                                : new Ports(ports.inputs(), ports.outputs(), true, ports.color());
                graph.put(node, conductorPorts);
                losses.put(node, Math.max(0.0, port.lineLoss()));
                trackPosition(pos);
                addNeighbors(pos, pending, visited);
            }
        }
        routes.clear();
        for (var entry : machines.entrySet()) {
            if (entry.getValue().source()) {
                routes.put(entry.getKey(), graph.routes(entry.getKey(), losses::get));
            }
        }
        dirty = false;
    }

    private void trackPosition(BlockPos pos) {
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        trackedChunks.add(new net.minecraft.world.level.ChunkPos(cx, cz));
        if ((pos.getX() & 15) == 0)
            trackedChunks.add(new net.minecraft.world.level.ChunkPos(cx - 1, cz));
        else if ((pos.getX() & 15) == 15)
            trackedChunks.add(new net.minecraft.world.level.ChunkPos(cx + 1, cz));
        if ((pos.getZ() & 15) == 0)
            trackedChunks.add(new net.minecraft.world.level.ChunkPos(cx, cz - 1));
        else if ((pos.getZ() & 15) == 15)
            trackedChunks.add(new net.minecraft.world.level.ChunkPos(cx, cz + 1));
    }

    private static void addNeighbors(
            BlockPos pos, ArrayDeque<BlockPos> pending, Set<BlockPos> visited) {
        for (var direction : Direction.values()) {
            var neighbor = pos.relative(direction);
            if (visited.add(neighbor)) {
                pending.addLast(neighbor);
            }
        }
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

    private static Position position(BlockPos pos) {
        return new Position(pos.getX(), pos.getY(), pos.getZ());
    }

    private static BlockPos blockPos(Position pos) {
        return new BlockPos(pos.x(), pos.y(), pos.z());
    }

    private record Round(
            boolean roundLoss, boolean meltdown, boolean overload, CableShock shocks) {}

    private record Source(Position position, WorldPowerPort machine, double offer, int packets) {}
}
