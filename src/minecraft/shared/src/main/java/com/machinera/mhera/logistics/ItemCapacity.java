package com.machinera.mhera.logistics;

import java.util.HashMap;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.IntFunction;
import java.util.function.ToIntBiFunction;
import net.minecraft.world.item.ItemStack;

/** Models slot occupancy for handlers that can simulate one independent insertion at a time. */
final class ItemCapacity {
    private ItemCapacity() {}

    static int predict(
            int slots,
            ItemStack offered,
            List<ItemStack> reserved,
            IntFunction<ItemStack> inventory,
            ToIntBiFunction<Integer, ItemStack> test,
            BiPredicate<ItemStack, ItemStack> same) {
        var used = new HashMap<Integer, ItemStack>();
        for (int j = 0; j <= reserved.size(); j++) {
            var next = j == reserved.size() ? offered : reserved.get(j);
            int left = next.getCount();
            // Match the actual stacking helper: merge into occupied slots before empty ones.
            // The virtual stack only records newly booked items, not the existing contents.
            for (int pass = 0; pass < 2 && left > 0; pass++) {
                for (int i = 0; i < slots && left > 0; i++) {
                    var prior = used.get(i);
                    if (prior != null && !same.test(prior, next)) continue;
                    if ((prior == null && inventory.apply(i).isEmpty()) != (pass == 1)) continue;
                    int booked = prior == null ? 0 : prior.getCount();
                    var probe = next.copy();
                    probe.setCount(Math.min(next.getMaxStackSize(), booked + left));
                    int n = Math.min(left, test.applyAsInt(i, probe) - booked);
                    if (n <= 0) continue;
                    left -= n;
                    if (j < reserved.size()) {
                        probe.setCount(n + booked);
                        used.put(i, probe);
                    }
                }
            }
            if (j == reserved.size()) return offered.getCount() - left;
        }
        return 0;
    }
}
