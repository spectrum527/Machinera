package com.machinera.mhera.power;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Save-specific availability of add-on cables and pipes, independent of their persistent masks. */
public final class ConduitAccess {
    private static volatile Map<Block, BooleanSupplier> rules = Map.of();

    private ConduitAccess() {}

    /**
     * Binds an add-on's conduit during registration. The supplied value must stay constant for the
     * life of each server, including data-pack reloads, because electrical routes are cached.
     */
    public static synchronized void register(Block block, BooleanSupplier enabled) {
        var updated = new HashMap<>(rules);
        updated.put(Objects.requireNonNull(block), Objects.requireNonNull(enabled));
        rules = Map.copyOf(updated);
    }

    /** Unrestricted blocks, including all standard Machinera lines, are always available. */
    public static boolean enabled(BlockState state) {
        var rule = rules.get(state.getBlock());
        return rule == null || rule.getAsBoolean();
    }
}
