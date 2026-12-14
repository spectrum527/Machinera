package com.machinera.mhera.power;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Portable FE capability and third-party charging access for the current loader. */
public final class NativeItems {
    private NativeItems() {}

    /** Registers after native providers so already-powered armor keeps its original capability. */
    public static void register(RegisterCapabilitiesEvent event) {
        var items =
                net.minecraft.core.registries.BuiltInRegistries.ITEM.stream()
                        .filter(i -> i != net.minecraft.world.item.Items.AIR)
                        .toArray(net.minecraft.world.item.Item[]::new);
        event.registerItem(
                Capabilities.Energy.ITEM,
                (stack, context) -> FeItems.portable(stack) ? new View(context) : null,
                items);
    }

    private static EnergyHandler external(ItemStack stack) {
        return stack.isEmpty()
                ? null
                : ItemAccess.forStack(stack).getCapability(Capabilities.Energy.ITEM);
    }

    static long amount(ItemStack stack, boolean capacity) {
        var p = external(stack);
        return p == null || p instanceof View
                ? 0
                : Math.max(0, capacity ? p.getCapacityAsLong() : p.getAmountAsLong());
    }

    static boolean accepts(ItemStack stack, boolean input) {
        return move(stack, input, 1, true) > 0;
    }

    static int move(ItemStack stack, boolean input, int n, boolean simulate) {
        if (n <= 0 || stack.getCount() != 1) return 0;
        var port = external(stack);
        if (port == null || port instanceof View) return 0;
        try (var tx = Transaction.open(Transaction.getCurrentOpenedTransaction())) {
            int moved = input ? port.insert(n, tx) : port.extract(n, tx);
            if (moved <= 0 || moved > n) return 0;
            if (!simulate) tx.commit();
            return moved;
        }
    }

    private record View(ItemAccess access) implements EnergyHandler {
        private ItemStack current() {
            return access.getResource().toStack();
        }

        @Override
        public long getAmountAsLong() {
            return FeItems.stored(current());
        }

        @Override
        public long getCapacityAsLong() {
            return FeItems.capacity(current());
        }

        @Override
        public int insert(int amount, TransactionContext tx) {
            return move(true, amount, tx);
        }

        @Override
        public int extract(int amount, TransactionContext tx) {
            return move(false, amount, tx);
        }

        private int move(boolean input, int n, TransactionContext tx) {
            TransferPreconditions.checkNonNegative(n);
            if (access.getAmount() < 1 || n == 0) return 0;
            var changed = current();
            int moved = FeItems.local(changed, input, n, false);
            if (moved == 0) return 0;
            return access.exchange(ItemResource.of(changed), 1, tx) == 1 ? moved : 0;
        }
    }
}
