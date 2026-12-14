package com.machinera.mhera.power;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Shared FE budget for the equipped pack, hotbar chargers and manual player transfers. */
public final class PortableCharging {
    private static final Map<ServerPlayer, Budget> PLAYERS = new WeakHashMap<>();
    private static final ThreadLocal<Boolean> ACTIVE = new ThreadLocal<>();

    private PortableCharging() {}

    private static final class Budget {
        int tick;
        final Map<ItemStack, Long> spent = new IdentityHashMap<>();
        final Set<ItemStack> charged = Collections.newSetFromMap(new IdentityHashMap<>());

        void begin(int current) {
            if (current == tick) return;
            tick = current;
            spent.clear();
            charged.clear();
        }
    }

    /** Checks the actual target stack. Native provider items must not recharge each other. */
    public static boolean accepts(ItemStack target) {
        if (ACTIVE.get() != null || target.getCount() != 1) return false;
        ACTIVE.set(true);
        try {
            return eligible(target) && !FeItems.full(target);
        } finally {
            ACTIVE.remove();
        }
    }

    private static boolean eligible(ItemStack target) {
        return target.getCount() == 1
                && !EuItems.canDischarge(target, 1)
                && FeItems.canCharge(target);
    }

    /** A pack charges hands first. A hotbar charger shares one rate across its whole scan. */
    public static void tick(
            ServerPlayer player,
            ItemStack pack,
            Predicate<ItemStack> charger,
            ToDoubleFunction<ItemStack> rate) {
        var inv = player.getInventory();
        var other = player.getOffhandItem();
        if (!pack.isEmpty()) {
            long limit = (long) rate.applyAsDouble(pack);
            move(player, pack, player.getMainHandItem(), limit, false);
            move(player, pack, other, limit, false);
        }
        for (int i = 0; i <= 9; i++) {
            var source = i == 9 ? other : inv.getItem(i);
            if (source.isEmpty() || !charger.test(source) || EuItems.stored(source) <= 0) continue;
            long limit = (long) rate.applyAsDouble(source);
            for (int slot = 0; slot <= 9; slot++) {
                var target = slot == 9 ? other : inv.getItem(slot);
                move(player, source, target, limit, false);
            }
        }
    }

    /**
     * Debits the source before invoking a target capability. Only actual acceptance counts against
     * the rate. A null player denotes a single standalone API operation.
     */
    public static long move(
            ServerPlayer player,
            ItemStack source,
            ItemStack target,
            long limit,
            boolean disposable) {
        if (ACTIVE.get() != null
                || source == target
                || source.isEmpty()
                || target.getCount() != 1
                || limit <= 0) return 0;
        ACTIVE.set(true);
        try {
            Budget budget = null;
            long spent = 0;
            if (player != null) {
                budget = PLAYERS.computeIfAbsent(player, unused -> new Budget());
                budget.begin(player.tickCount);
                spent = budget.spent.getOrDefault(source, 0L);
                if (spent >= limit || budget.charged.contains(target)) return 0;
            }
            if (!EuItems.canSupplyCharge(source, 1) || !eligible(target)) return 0;

            long moved;
            if (disposable) {
                // One cell is indivisible. Never overwrite an external capability or a mount.
                long packet = (long) EuItems.capacity(source);
                long prior = (long) EuItems.stored(target);
                if (packet <= 0
                        || packet > limit - spent
                        || EuItems.capacity(target) - prior < packet) return 0;
                EuItems.restoreEnergy(target, prior + packet);
                if (EuItems.stored(target) != prior + packet) {
                    EuItems.restoreEnergy(target, prior);
                    return 0;
                }
                source.shrink(1);
                moved = packet;
            } else {
                if (source.getCount() != 1) return 0;
                long reserved = (long) EuItems.discharge(source, limit - spent, Integer.MAX_VALUE);
                if (reserved <= 0) return 0;
                moved = FeItems.charge(target, reserved);
                if (moved < 0 || moved > reserved)
                    throw new IllegalStateException("Invalid portable FE receipt " + moved);
                if (moved < reserved)
                    EuItems.restoreEnergy(source, EuItems.stored(source) + reserved - moved);
            }
            if (budget != null && moved > 0) {
                budget.spent.put(source, spent + moved);
                budget.charged.add(target);
            }
            return moved;
        } finally {
            ACTIVE.remove();
        }
    }
}
