package com.machinera.mhera.world;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.content.CropMatronLogic.HerbicideKind;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

final class WorldInventory extends SimpleContainer implements WorldlyContainer {
    private final int[] slots;
    private final WorldMachine owner;

    WorldInventory(WorldMachine owner, int size) {
        super(size);
        this.owner = owner;
        slots = java.util.stream.IntStream.range(0, size).toArray();
    }

    WorldMachine owner() {
        return owner;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        owner.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        var pos = owner.getBlockPos();
        return !owner.isRemoved()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return slots.clone();
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (slot < 0
                || slot >= getContainerSize()
                || stack.isEmpty()
                || !MachineAccess.allowsInput(owner, side)) return false;
        if (owner.kind.packet > 0 && slot == owner.kind.batterySlot())
            return WorldNative.canDischarge(stack, owner.itemTier())
                    && WorldNative.stored(stack) > 0;
        return switch (owner.kind) {
            case BATCH_CRAFTER -> slot < 9 && getItem(slot + 18).is(stack.getItem());
            case ITEM_BUFFER -> slot < 26;
            case SORTING_MACHINE -> slot < 18;
            case WEIGHTED_DISTRIBUTOR -> slot < 18 && side == WorldAutomation.front(owner);
            case MINER -> slot == 2 && canPlaceItem(slot, stack);
            case CROPMATRON ->
                    (slot < 3 || slot == 13 || slot == 14 || slot == 15)
                            && canPlaceItem(slot, stack);
            default -> false;
        };
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= 0
                && slot < getContainerSize()
                && !stack.isEmpty()
                && MachineAccess.allowsOutput(owner, side)
                && (owner.kind == WorldMachineBlock.Kind.ITEM_BUFFER
                        ? slot < 26 && side == WorldAutomation.front(owner)
                        : output(slot));
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        String id = WorldNative.itemId(stack);
        if (owner.kind.packet > 0 && slot == owner.kind.batterySlot())
            return WorldNative.canDischarge(stack, owner.itemTier());
        return switch (owner.kind) {
            case CROPMATRON ->
                    switch (slot) {
                        case 0, 14, 15 -> isFertilizer(stack) || CropCare.recipe(stack) != null;
                        case 1 -> isWaterBucket(stack) || id.equals("mhera:water_cell");
                        case 2 ->
                                herbicideKindOf(stack) != HerbicideKind.NONE
                                        || WorldMachine.careCell(stack) != null;
                        case 13 ->
                                isFertilizerSlurryBucket(stack)
                                        || id.equals("mhera:fertilizer_slurry_cell");
                        case 9, 10, 11, 12 -> id.equals("mhera:fluid_pulling_upgrade");
                        default -> false;
                    };
            case TERRAFORMER -> slot == 0 && Terraforming.blueprint(id);
            case MINER ->
                    switch (slot) {
                        case 0 ->
                                id.equals("mhera:drill")
                                        || id.equals("mhera:diamond_drill")
                                        || id.equals("mhera:iridium_drill");
                        case 1 -> id.equals("mhera:scanner") || id.equals("mhera:advanced_scanner");
                        case 2 -> id.equals("mhera:mining_pipe");
                        default -> false;
                    };
            case ADVANCED_MINER ->
                    switch (slot) {
                        case 0 -> id.equals("mhera:scanner") || id.equals("mhera:advanced_scanner");
                        case 1, 2, 3 -> true;
                        case 9 -> id.equals("mhera:redstone_inverter_upgrade");
                        default -> false;
                    };
            case BATCH_CRAFTER -> slot < 9 || slot >= 18;
            case ITEM_BUFFER -> slot < 26 || id.equals("mhera:ejector_upgrade");
            case SORTING_MACHINE -> slot < 24;
            case WEIGHTED_DISTRIBUTOR ->
                    slot < 24 || slot == 25 && id.equals("mhera:pulling_upgrade");
            default -> false;
        };
    }

    private boolean output(int slot) {
        return switch (owner.kind) {
            case CROP_HARVESTER -> slot < 8;
            case CROPMATRON, MINER -> slot >= 3 && slot < 8;
            case ADVANCED_MINER -> slot >= 4 && slot < 8;
            case BATCH_CRAFTER -> slot >= 9 && slot < 17;
            case ITEM_BUFFER -> slot < 26;
            default -> false;
        };
    }

    static boolean isFertilizer(ItemStack stack) {
        return !stack.isEmpty()
                && (WorldNative.itemId(stack).equals("mhera:fertilizer")
                        || WorkshopPlatform.tagged(stack, "c:fertilizers"));
    }

    static boolean isWaterBucket(ItemStack stack) {
        return !stack.isEmpty()
                && (WorldNative.itemId(stack).equals("minecraft:water_bucket")
                        || WorkshopPlatform.tagged(stack, "c:buckets/water"));
    }

    static boolean isFertilizerSlurryBucket(ItemStack stack) {
        return !stack.isEmpty()
                && (WorldNative.itemId(stack).equals("mhera:fertilizer_slurry_bucket")
                        || WorkshopPlatform.tagged(stack, "c:buckets/fertilizer_slurry"));
    }

    static boolean isSodiumChlorateBucket(ItemStack stack) {
        return !stack.isEmpty()
                && (WorldNative.itemId(stack).equals("mhera:sodium_chlorate_solution_bucket")
                        || WorkshopPlatform.tagged(stack, "c:buckets/sodium_chlorate_solution"));
    }

    static boolean isOrganicHerbicideBucket(ItemStack stack) {
        return !stack.isEmpty()
                && (WorldNative.itemId(stack).equals("mhera:organic_herbicide_bucket")
                        || WorkshopPlatform.tagged(stack, "c:buckets/organic_herbicide"));
    }

    static boolean isHerbicideBucket(ItemStack stack) {
        return isSodiumChlorateBucket(stack) || isOrganicHerbicideBucket(stack);
    }

    static HerbicideKind herbicideKindOf(ItemStack stack) {
        if (stack.isEmpty()) return HerbicideKind.NONE;
        String id = WorldNative.itemId(stack);
        if (id.equals("mhera:sodium_chlorate_solution_cell") || isSodiumChlorateBucket(stack)) {
            return HerbicideKind.SODIUM_CHLORATE;
        }
        if (id.equals("mhera:organic_herbicide_cell") || isOrganicHerbicideBucket(stack)) {
            return HerbicideKind.ORGANIC_HERBICIDE;
        }
        return HerbicideKind.NONE;
    }

    boolean has(int slot, String id) {
        return WorldNative.itemId(getItem(slot)).equals(id);
    }

    boolean store(List<ItemStack> produced) {
        var store = prepareOutput(produced);
        if (store == null) return false;
        store.run();
        return true;
    }

    /** Valid only for immediate settlement on the same server thread. */
    Runnable prepareOutput(List<ItemStack> produced) {
        if (produced.isEmpty()) return () -> {};
        var plan = new ItemStack[getContainerSize()];
        for (int slot = 0; slot < plan.length; slot++) plan[slot] = getItem(slot).copy();
        for (var stack : produced) {
            int remaining = stack.getCount();
            for (int slot = 0; slot < plan.length && remaining > 0; slot++) {
                if (!output(slot)) continue;
                var prior = plan[slot];
                if (prior.isEmpty() || WorldNative.sameStack(prior, stack)) {
                    int amount = Math.min(remaining, stack.getMaxStackSize() - prior.getCount());
                    if (amount <= 0) continue;
                    if (prior.isEmpty()) {
                        prior = stack.copy();
                        prior.setCount(amount);
                        plan[slot] = prior;
                    } else {
                        prior.grow(amount);
                    }
                    remaining -= amount;
                }
            }
            if (remaining > 0) return null;
        }
        return () -> {
            for (int i = 0; i < plan.length; i++) if (output(i)) super.setItem(i, plan[i]);
        };
    }
}
