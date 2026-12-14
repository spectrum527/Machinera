package com.machinera.qa;

import java.io.PrintWriter;
import java.lang.management.ManagementFactory;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Standalone NeoForge 26.2 test mod. Never loaded by a Machinera production source set. */
@Mod("era_grid_probe")
public final class PerformanceProbe {
    private static final String[] CASES = {"idle", "loaded", "churn", "shared", "cross_chunk"};
    private static final int LANES = 20;
    private static final int WARM = Integer.getInteger("probe.warm", 100);
    private static final int TICKS = Integer.getInteger("probe.ticks", 1000);
    private static final String VERSION = System.getProperty("probe.version");
    private static final boolean LEGACY = VERSION.equals("3.9.9");
    private static final long SCALE = LEGACY ? 4 : 1;
    private static final int Y = 128;

    private final Set<BlockPos> placed = new LinkedHashSet<>();
    private final List<BlockPos> donors = new ArrayList<>(), sinks = new ArrayList<>();
    private final long[] nanos = new long[TICKS];
    private final long[] heaps = new long[TICKS];
    private final long[] builds = new long[TICKS];
    private final long[] searches = new long[TICKS];
    private ServerLevel level;
    private Block cable;
    private int phase = -1, step, wait = 60;
    private long start, heapBefore, gcBefore;
    private double initialDonor, initialSink;
    private Counts base;
    private PrintWriter samples, totals;
    private Method energy, statistics, rebuildCounter, searchCounter;
    private Field oldNetworks, oldRoutes;
    private Object network, previousRoute, firstSource;
    private long observedBuilds, observedSearches;
    private boolean stopped;

    /** Pre and post events bracket the full server tick, including level network settlement. */
    public PerformanceProbe() {
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, this::started);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ServerTickEvent.Pre.class, this::pre);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ServerTickEvent.Post.class, this::post);
    }

    private void started(ServerStartedEvent event) {
        var server = event.getServer();
        level = server.overworld();
        server.tickRateManager().setTickRate(200F);
        for (int cz = 0; cz < 4; cz++) {
            for (int cx = 0; cx < 8; cx++) {
                level.setChunkForced(cx, cz, true);
                level.getChunk(cx, cz);
            }
        }
        if (VERSION.equals("seed")) return;
        try {
            energy = Class.forName("com.machinera.mhera.gameplay.IndustrialMachine").getMethod("energy");
            if (LEGACY) {
                var type = Class.forName("com.machinera.mhera.gameplay.EnergyNetwork");
                oldNetworks = type.getDeclaredField("WORLDS");
                oldRoutes = type.getDeclaredField("routes");
                oldNetworks.setAccessible(true);
                oldRoutes.setAccessible(true);
            } else {
                var type = Class.forName("com.machinera.mhera.power.FeNetwork");
                network = type.getMethod("of", ServerLevel.class).invoke(null, level);
                statistics = type.getMethod("statistics");
                rebuildCounter = statistics.getReturnType().getMethod("rebuilds");
                searchCounter = statistics.getReturnType().getMethod("searches");
            }
            cable = block("glass_fibre_cable");
            samples = new PrintWriter(Files.newBufferedWriter(Path.of("ticks.csv")));
            totals = new PrintWriter(Files.newBufferedWriter(Path.of("phases.csv")));
            samples.println("workload,tick,nanos,heap_used_bytes,rebuilds,searches");
            totals.println("workload,segments,sources,sinks,debited_fe,delivered_fe,rebuilds,searches,heap_before,heap_end,heap_after_gc,collections");
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    private void pre(ServerTickEvent.Pre event) {
        if (stopped || level == null || wait > 0) return;
        if (VERSION.equals("seed")) {
            stopped = true;
            event.getServer().halt(false);
            return;
        }
        if (phase < 0 || step == WARM + TICKS) {
            if (++phase == CASES.length) {
                stopped = true;
                samples.close();
                totals.close();
                event.getServer().halt(false);
                return;
            }
            arrange(event.getServer(), CASES[phase]);
            step = 0;
        }
        if (step == WARM) {
            initialDonor = energyOf(donors);
            initialSink = energyOf(sinks);
            base = counts();
            System.gc();
            heapBefore = heap();
            gcBefore = collections();
        }
        start = System.nanoTime();
        if (CASES[phase].equals("churn")) {
            // Cut or restore one lane per tick. Lane zero always stays live for legacy sampling.
            int lane = 1 + (step / 2) % (LANES - 1);
            var p = new BlockPos(8, Y, 2 + 3 * lane);
            level.setBlockAndUpdate(p, (step % 2 == 0 ? Blocks.AIR : cable).defaultBlockState());
        }
    }

    private void post(ServerTickEvent.Post event) {
        long elapsed = System.nanoTime() - start;
        if (stopped || level == null) return;
        if (wait > 0) {
            if (level.isPositionEntityTicking(new BlockPos(124, Y, 60))) wait--;
            return;
        }
        if (phase < 0) return;
        int n = step++ - WARM;
        if (n < 0) return;
        nanos[n] = elapsed;
        heaps[n] = heap();
        Counts current = counts();
        builds[n] = current.rebuilds - base.rebuilds;
        searches[n] = current.searches - base.searches;
        if (n != TICKS - 1) return;
        long gc = collections() - gcBefore;
        long end = heap();
        double debit = initialDonor - energyOf(donors);
        double received = energyOf(sinks) - initialSink;
        System.gc();
        long after = heap();
        String name = CASES[phase];
        for (int i = 0; i < TICKS; i++) {
            samples.println(name + "," + i + "," + nanos[i] + "," + heaps[i] + "," + builds[i] + "," + searches[i]);
        }
        int segments = placed.size() - donors.size() - sinks.size();
        totals.println(name + "," + segments + "," + donors.size() + "," + sinks.size() + ","
                + debit + "," + received + "," + builds[n] + "," + searches[n] + ","
                + heapBefore + "," + end + "," + after + "," + gc);
        samples.flush();
        totals.flush();
        if (name.equals("idle") ? (debit != 0 || received != 0) : (debit <= 0 || received <= 0)) {
            throw new AssertionError("Unexpected transfer in " + name + ": " + debit + " / " + received);
        }
        if (!LEGACY && debit != received) throw new AssertionError("FE imbalance in " + name);
    }

    private record Counts(long rebuilds, long searches) {}

    private Counts counts() {
        try {
            if (!LEGACY) {
                Object current = statistics.invoke(network);
                return new Counts((long) rebuildCounter.invoke(current),
                        (long) searchCounter.invoke(current));
            }
            // Legacy replaces all routes once per rebuild. Identity changes observed after a tick
            // give a lower bound. Each rebuild calls EnergyGraph.routes once per cached source.
            Object grid = ((Map<?, ?>) oldNetworks.get(null)).get(level);
            if (grid != null) {
                Map<?, ?> routes = (Map<?, ?>) oldRoutes.get(grid);
                Object sample = null;
                // Keep the same source key even when a different lane becomes unreachable.
                if (firstSource == null) {
                    for (Object key : routes.keySet()) {
                        if ((int) key.getClass().getMethod("x").invoke(key) == 3
                                && (int) key.getClass().getMethod("z").invoke(key) == 2) {
                            firstSource = key;
                            break;
                        }
                    }
                }
                var choices = (List<?>) routes.get(firstSource);
                if (choices != null && !choices.isEmpty()) sample = choices.getFirst();
                if (sample != null && sample != previousRoute) {
                    observedBuilds++;
                    observedSearches += routes.size();
                    previousRoute = sample;
                }
            }
            return new Counts(observedBuilds, observedSearches);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException(failure);
        }
    }

    private void arrange(MinecraftServer server, String name) {
        for (BlockPos point : placed) level.setBlockAndUpdate(point, Blocks.AIR.defaultBlockState());
        placed.clear();
        donors.clear();
        sinks.clear();
        Block storage = block("mfsu");
        boolean shared = name.equals("shared");
        int end = shared ? 21 : name.equals("cross_chunk") ? 124 : 12;
        for (int i = 0; i < LANES; i++) {
            int z = 2 + i * 3;
            var source = new BlockPos(3, Y, z);
            var sink = new BlockPos(end, Y, z);
            for (BlockPos point : List.of(source, sink)) {
                level.setBlockAndUpdate(point, storage.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
                placed.add(point);
            }
            donors.add(source);
            sinks.add(sink);
            if (!name.equals("idle")) {
                String nbt = LEGACY ? "{machine:{eu:40000000.0d}}" : "{machine:{fe:160000000L}}";
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
                        "data merge block 3 " + Y + " " + z + " " + nbt);
            }
            if (!shared) {
                for (int x = 4; x < end; x++) wire(x, z);
            }
        }
        if (shared) {
            for (int z = 2; z <= 59; z++) {
                wire(4, z);
                wire(20, z);
            }
            for (int x = 5; x <= 19; x++) wire(x, 29);
        }
        double expected = name.equals("idle") ? 0 : LANES * 160_000_000L;
        if (energyOf(donors) != expected) throw new AssertionError("Wrong charge for " + name);
    }

    private void wire(int x, int z) {
        BlockPos point = new BlockPos(x, Y, z);
        level.setBlockAndUpdate(point, cable.defaultBlockState());
        placed.add(point);
    }

    private double energyOf(List<BlockPos> positions) {
        double sum = 0;
        try {
            for (var pos : positions) sum += (double) energy.invoke(level.getBlockEntity(pos)) * SCALE;
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException(failure);
        }
        return sum;
    }

    private static Block block(String path) {
        return BuiltInRegistries.BLOCK.stream()
                .filter(b -> BuiltInRegistries.BLOCK.getKey(b).toString().equals("mhera:" + path))
                .findFirst().orElseThrow();
    }

    private static long heap() {
        var vm = Runtime.getRuntime();
        return vm.totalMemory() - vm.freeMemory();
    }

    private static long collections() {
        long total = 0;
        for (var collector : ManagementFactory.getGarbageCollectorMXBeans()) total += collector.getCollectionCount();
        return total;
    }
}
