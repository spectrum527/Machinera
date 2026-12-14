package com.machinera.mhera.world;

import com.machinera.mhera.api.crop.CropContext;
import com.machinera.mhera.api.crop.CropEngine;
import com.machinera.mhera.api.crop.CropEnvironment;
import com.machinera.mhera.api.crop.CropGenome;
import com.machinera.mhera.api.crop.CropRandom;
import com.machinera.mhera.api.crop.HarvestResult;
import com.machinera.mhera.api.crop.PlotSnapshot;
import com.machinera.mhera.api.crop.minecraft.CropAccess;
import com.machinera.mhera.api.crop.minecraft.CropAccess.Action;
import com.machinera.mhera.api.crop.minecraft.CropAccess.Plan;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Native host for {@link CropAccess}. Add-ons should use the public facade. */
public final class CropActions {
    private CropActions() {}

    /** Inspects a loaded server-side plot, preserving unresolved species IDs. */
    public static Optional<PlotSnapshot> inspect(ServerLevel level, BlockPos pos) {
        var plot = find(level, pos);
        return plot == null ? Optional.empty() : Optional.of(plot.snapshot());
    }

    private static CropPlot find(ServerLevel level, BlockPos pos) {
        return level.getServer().isSameThread()
                        && level.hasChunkAt(pos)
                        && level.getBlockEntity(pos) instanceof CropPlot plot
                        && !plot.isRemoved()
                ? plot
                : null;
    }

    /** Computes an external automation preview, without charging the input or the plot. */
    public static Optional<Plan> plan(
            ServerLevel level, BlockPos pos, Action action, ItemStack input) {
        var plot = find(level, pos);
        return plot == null
                ? Optional.empty()
                : Optional.ofNullable(prepare(level, plot, action, input, null, null));
    }

    static Prepared prepare(
            ServerLevel level,
            CropPlot plot,
            Action action,
            ItemStack input,
            Player player,
            InteractionHand hand) {
        if (!plot.available()) return null;
        Prepared result =
                switch (action) {
                    case PLANT -> plant(level, plot, input);
                    case CARE -> CropCare.item(level, plot, input, false);
                    case CLEAR_WEED -> clear(level, plot);
                    case HARVEST -> harvest(level, plot);
                };
        if (result != null && player != null) {
            result.player = player;
            result.hand = hand;
        }
        return result;
    }

    private static Prepared plant(ServerLevel level, CropPlot plot, ItemStack stack) {
        if (!plot.speciesId().isEmpty() || stack.isEmpty()) return null;
        var seed = CropSeed.read(stack);
        if (stack.getItem() instanceof CropSeed && (seed == null || !seed.available())) return null;
        var catalog = CropData.catalog();
        var species =
                seed == null
                        ? catalog.bySeed(
                                WorldNative.itemId(stack),
                                tag -> WorkshopPlatform.tagged(stack, tag))
                        : catalog.species(seed.speciesId());
        if (species == null || !species.available()) return null;
        var genes = seed == null ? catalog.defaultGenome(species.id()) : seed.genes();
        int scan = seed == null ? 0 : seed.scan();
        var context = plot.context(level);
        var action =
                CropEngine.action(context, "plant", WorldNative.itemId(stack), Map.of("count", 1));
        if (!action.allowed()) return null;
        int count = action.values().getOrDefault("count", 1);
        if (count <= 0 || count > stack.getCount()) return null;
        return new Prepared(
                level,
                plot,
                context,
                Action.PLANT,
                stack,
                count,
                0,
                List.of(),
                () -> plot.plant(level, species, genes, scan));
    }

    private static Prepared clear(ServerLevel level, CropPlot plot) {
        var crop = plot.species();
        if (crop == null || !crop.weed()) return null;
        var context = plot.context(level);
        if (!CropEngine.action(context, "clear_weed", crop.id(), Map.of()).allowed()) return null;
        return new Prepared(
                level,
                plot,
                context,
                Action.CLEAR_WEED,
                ItemStack.EMPTY,
                0,
                0,
                List.of(),
                () -> plot.clearWeed(level));
    }

    // Tied to the harvest, not the attempt. An obstructed machine cannot reroll its output.
    private static CropRandom random(ServerLevel level, CropPlot plot) {
        long seed =
                level.getSeed()
                        ^ Long.rotateLeft(plot.getBlockPos().asLong(), 23)
                        ^ (0x9e3779b97f4a7c15L * plot.harvestSerial);
        return new Random(seed)::nextInt;
    }

    static Prepared harvest(ServerLevel level, CropPlot plot) {
        if (!plot.available() || plot.species() == null) return null;
        var context = plot.context(level);
        var result = CropEngine.harvest(context, false, random(level, plot));
        if (result.outputs().isEmpty() && !result.dropSeed()) return null;
        var outputs = produce(result.outputs());
        if (outputs == null) return null;
        if (result.dropSeed()) outputs.add(seed(plot));
        var action =
                CropEngine.action(
                        context,
                        "harvest",
                        plot.speciesId(),
                        Map.of("cost", 31, "stage", result.regrowStage()));
        int stage = action.values().getOrDefault("stage", result.regrowStage());
        int cost = action.values().getOrDefault("cost", 31);
        if (!action.allowed() || stage < 0 || stage > plot.species().maxAge() || cost < 0)
            return null;
        return new Prepared(
                level,
                plot,
                context,
                Action.HARVEST,
                ItemStack.EMPTY,
                0,
                cost,
                outputs,
                () -> {
                    if (!plot.setStage(level, stage)) return false;
                    plot.growthPoints = 0;
                    plot.harvestSerial++;
                    plot.setChanged();
                    return true;
                });
    }

    static List<ItemStack> broken(CropPlot plot) {
        if (plot.speciesId().isEmpty()) return List.of();
        if (!plot.available() || !(plot.getLevel() instanceof ServerLevel level))
            return List.of(seed(plot));
        var result = CropEngine.harvest(plot.context(level), true, random(level, plot));
        var outputs = produce(result.outputs());
        if (outputs == null) return List.of(seed(plot));
        if (result.dropSeed()) outputs.add(seed(plot));
        return outputs;
    }

    private static ItemStack seed(CropPlot plot) {
        return CropSeed.forCrop(new CropSeed.SeedData(plot.speciesId(), plot.genes, plot.scan));
    }

    static List<ItemStack> produce(List<HarvestResult.Output> items) {
        var batch = new ArrayList<ItemStack>();
        for (var output : items) {
            var item = WorldNative.item(output.item());
            if (item == null || item == Items.AIR) return null;
            int remaining = output.count();
            while (remaining > 0) {
                var stack = new ItemStack(item);
                int size = Math.min(stack.getMaxStackSize(), remaining);
                if (size <= 0 || batch.size() >= 4096) return null;
                stack.setCount(size);
                batch.add(stack);
                remaining -= size;
            }
        }
        return batch;
    }

    static final class Prepared implements Plan {
        private final ServerLevel level;
        private final CropPlot plot;
        private final CropContext context;
        private final Action action;
        private final long tick;
        private final long revision;
        private final ItemStack input;
        private final ItemStack expected;
        private final int quantity;
        private final int cost;
        private final List<ItemStack> outputs;
        private final BooleanSupplier apply;
        private boolean attempted;
        private Player player;
        private InteractionHand hand;

        Prepared(
                ServerLevel level,
                CropPlot plot,
                CropContext context,
                Action action,
                ItemStack input,
                int quantity,
                int cost,
                List<ItemStack> outputs,
                BooleanSupplier apply) {
            this.level = level;
            this.plot = plot;
            this.context = context;
            this.action = action;
            this.tick = level.getGameTime();
            this.revision = plot.revision();
            this.input = input;
            this.expected = input.copy();
            this.quantity = quantity;
            this.cost = cost;
            this.outputs = outputs;
            this.apply = apply;
        }

        @Override
        public Action action() {
            return action;
        }

        @Override
        public List<ItemStack> outputs() {
            return outputs.stream().map(ItemStack::copy).toList();
        }

        @Override
        public int inputCount() {
            return quantity;
        }

        @Override
        public long costFe() {
            return 4L * cost;
        }

        @Override
        public boolean commit() {
            return commit(() -> {});
        }

        boolean commit(Runnable settle) {
            if (attempted || !level.getServer().isSameThread()) return false;
            attempted = true;
            BlockPos pos = plot.getBlockPos();
            if (level.getGameTime() != tick
                    || CropData.catalog() != context.catalog()
                    || find(level, pos) != plot
                    || !plot.available()
                    || plot.revision() != revision
                    || !context.plot().equals(plot.snapshot())) return false;
            if (player != null
                    && (!player.mayBuild()
                            || !level.mayInteract(player, pos)
                            || (quantity > 0 && player.getItemInHand(hand) != input))) return false;
            if (quantity > 0
                    && (input.getCount() != expected.getCount()
                            || !WorldNative.sameStack(expected, input))) return false;
            if (!apply.getAsBoolean()) return false;
            if (quantity > 0 && (player == null || !player.isCreative())) input.shrink(quantity);
            settle.run();
            CropEngine.committed(context, action.name().toLowerCase(Locale.ROOT));
            return true;
        }
    }

    private static CropContext bagContext(CropSeed.SeedData seed) {
        var plot =
                new PlotSnapshot(
                        seed.speciesId(),
                        "mhera:crop_stick",
                        false,
                        0,
                        0,
                        0,
                        0,
                        0,
                        seed.scan(),
                        seed.genes());
        var environment =
                new CropEnvironment(0, 0, "", "", "", "", false, id -> false, id -> false);
        return new CropContext(CropData.catalog(), plot, environment, (x, y, z) -> null);
    }

    // Compute the scanned stack before payment so a full or incompatible output slot is free.
    static ItemStack scanBag(Player player, ItemStack analyzer, ItemStack input, ItemStack output) {
        var seed = CropSeed.read(input);
        if (seed == null) return ItemStack.EMPTY;
        if (!seed.available()) {
            missing(player, seed.speciesId());
            return ItemStack.EMPTY;
        }
        var context = bagContext(seed);
        int max = CropDisplay.maxScan(seed.speciesId());
        if (seed.scan() >= max) return ItemStack.EMPTY;
        int next = seed.scan() + 1;
        var action =
                CropEngine.action(
                        context,
                        "scan",
                        WorldNative.itemId(input),
                        Map.of("scan", next, "cost", 60 + 30 * next));
        int scan = action.values().getOrDefault("scan", next);
        if (!action.allowed() || scan <= seed.scan() || scan > max) return ItemStack.EMPTY;
        var result = input.copy();
        result.setCount(1);
        CropSeed.write(result, new CropSeed.SeedData(seed.speciesId(), seed.genes(), scan));
        if (!output.isEmpty()
                && (!WorldNative.sameStack(output, result)
                        || output.getCount() >= output.getMaxStackSize())) return ItemStack.EMPTY;
        if (!charge(player, analyzer, action.values().getOrDefault("cost", 60 + 30 * next)))
            return ItemStack.EMPTY;
        input.shrink(1);
        WorldNative.reply(
                player,
                Component.translatable(
                        "mhera.world.scan_stage", CropDisplay.name(seed.speciesId()), scan, max));
        if (scan >= max) describe(player, seed.speciesId(), seed.genes(), scan);
        CropEngine.committed(context, "scan");
        return result;
    }

    static void inspectPlant(ServerLevel level, CropPlot plot, Player player, ItemStack analyzer) {
        if (!plot.available()) {
            missing(player, plot.unavailableId());
            return;
        }
        if (plot.species() == null) return;
        int max = CropDisplay.maxScan(plot.speciesId());
        int cost = 60 + 30 * Math.min(max, plot.scan + 1);
        var context = plot.context(level);
        var action =
                CropEngine.action(
                        context, "scan", plot.speciesId(), Map.of("scan", max, "cost", cost));
        if (!action.allowed()
                || !charge(player, analyzer, action.values().getOrDefault("cost", cost))) return;
        describe(
                player,
                plot.speciesId(),
                plot.genes,
                Math.min(max, action.values().getOrDefault("scan", max)));
        CropEngine.committed(context, "scan");
    }

    private static void describe(Player player, String id, CropGenome genes, int scan) {
        var message = Component.empty().append(CropDisplay.name(id));
        for (var line : CropDisplay.traits(id, genes, scan)) message.append(" · ").append(line);
        WorldNative.reply(player, message);
    }

    static void missing(Player player, String id) {
        WorldNative.reply(player, Component.translatable("mhera.world.crop.missing", id));
    }

    private static boolean charge(Player player, ItemStack analyzer, int cost) {
        if (cost < 0) return false;
        if (cost == 0 || player.isCreative() || WorldNative.spend(analyzer, 4L * cost)) return true;
        WorldNative.reply(player, Component.translatable("mhera.world.empty_charge"));
        return false;
    }
}
