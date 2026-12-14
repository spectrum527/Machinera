package com.machinera.mhera.api.crop.minecraft;

import com.machinera.mhera.api.crop.PlotSnapshot;
import com.machinera.mhera.world.CropActions;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/**
 * Server-side crop access for add-on machines. Calls must run on the logical server thread. Looking
 * up an absent plot never loads a chunk. The caller owns access checks, energy and output
 * inventory. Reserve all outputs and the energy charge before committing, then settle them exactly
 * once on success. The supplied input stack, if any, is consumed by the plan itself.
 */
public final class CropAccess {
    private CropAccess() {}

    /** Kinds of non-destructive operations available to automation. */
    public enum Action {
        PLANT,
        HARVEST,
        CARE,
        CLEAR_WEED
    }

    /** A single-use preview tied to a plot, data revision, input and server tick. */
    public interface Plan {
        /** Operation that produced this preview. */
        Action action();

        /** Defensive copies of the complete output batch, including container returns. */
        List<ItemStack> outputs();

        /** Energy charge in FE for a machine performing this operation. */
        long costFe();

        /** Number of items removed from the input by a successful commit. */
        int inputCount();

        /** Applies the preview once, returning false for stale, rejected or repeated requests. */
        boolean commit();
    }

    /** Returns a read-only view, including the original ID of a temporarily unresolved crop. */
    public static Optional<PlotSnapshot> inspect(ServerLevel level, BlockPos pos) {
        return CropActions.inspect(level, pos);
    }

    /** Previews an operation without touching the plot, consuming resources or harvesting drops. */
    public static Optional<Plan> plan(
            ServerLevel level, BlockPos pos, Action action, ItemStack input) {
        return CropActions.plan(level, pos, action, input);
    }

    /** Previews picking a mature crop. A successful pick leaves the plant on its frame. */
    public static Optional<Plan> planHarvest(ServerLevel level, BlockPos pos) {
        return plan(level, pos, Action.HARVEST, ItemStack.EMPTY);
    }

    /** Previews planting a material or seed bag on an empty frame. */
    public static Optional<Plan> planPlant(ServerLevel level, BlockPos pos, ItemStack seed) {
        return plan(level, pos, Action.PLANT, seed);
    }

    /** Previews applying one dose of a registered care item or a built-in supply. */
    public static Optional<Plan> planCare(ServerLevel level, BlockPos pos, ItemStack supply) {
        return plan(level, pos, Action.CARE, supply);
    }

    /** Commits the given operation once. A false result must not debit the caller's energy. */
    public static boolean commit(Plan plan) {
        return plan.commit();
    }
}
