package com.machinera.mhera.industrial;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.access.ProcessingItemPort;
import com.machinera.mhera.access.ProcessingSlots;
import com.machinera.mhera.content.ChemicalPoolLogic;
import java.util.stream.IntStream;
import net.minecraft.core.Direction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 21-slot inventory for the Chemical Reaction Pool: 6 input slots (4 base + 2 tray), 6 output slots
 * (4 base + 2 tray), 1 battery discharge slot, 4 dedicated upgrade slots, and 4 general upgrade
 * slots.
 */
final class ChemicalPoolInventory extends SimpleContainer implements ProcessingSlots {
    static final int INPUT_START = 0;
    static final int INPUT_MAX = ChemicalPoolLogic.EXPANDED_ITEM_SLOTS;
    static final int OUTPUT_START = 6;
    static final int OUTPUT_MAX = ChemicalPoolLogic.EXPANDED_ITEM_SLOTS;
    static final int POWER_SLOT = 12;
    static final int DEDICATED_START = 13;
    static final int DEDICATED_END = 17;
    static final int GENERAL_START = 17;
    static final int GENERAL_END = 21;
    static final int SIZE = 21;

    private final ChemicalPoolNode node;

    ChemicalPoolInventory(ChemicalPoolNode node) {
        super(SIZE);
        this.node = node;
    }

    boolean isInputSlotActive(int slot) {
        return slot >= INPUT_START && slot < INPUT_START + node.activeItemSlots();
    }

    boolean isOutputSlotActive(int slot) {
        return slot >= OUTPUT_START && slot < OUTPUT_START + node.activeItemSlots();
    }

    boolean hasDedicatedUpgrade(String qualifiedId) {
        for (int slot = DEDICATED_START; slot < DEDICATED_END; slot++) {
            var stack = getItem(slot);
            if (!stack.isEmpty() && WorkshopPlatform.itemId(stack).equals(qualifiedId)) {
                return true;
            }
        }
        return false;
    }

    boolean canPlaceDedicatedUpgrade(int targetSlot, ItemStack stack) {
        if (stack.isEmpty() || targetSlot < DEDICATED_START || targetSlot >= DEDICATED_END) {
            return false;
        }
        String id = WorkshopPlatform.itemId(stack);
        if (!ChemicalPoolLogic.isDedicatedUpgrade(id)) {
            return false;
        }
        for (int slot = DEDICATED_START; slot < DEDICATED_END; slot++) {
            if (slot == targetSlot) continue;
            var other = getItem(slot);
            if (!other.isEmpty() && WorkshopPlatform.itemId(other).equals(id)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (slot == POWER_SLOT) {
            return PowerPlatform.canDischarge(stack, node.energyTier());
        }
        if (slot >= DEDICATED_START && slot < DEDICATED_END) {
            return canPlaceDedicatedUpgrade(slot, stack);
        }
        if (slot >= GENERAL_START && slot < GENERAL_END) {
            return ChemicalPoolLogic.isGeneralUpgrade(WorkshopPlatform.itemId(stack));
        }
        return isInputSlotActive(slot);
    }

    @Override
    public int[] getSlotsForFace(Direction direction) {
        int activeItems = node.activeItemSlots();
        var inputs =
                IntStream.concat(
                        IntStream.range(INPUT_START, INPUT_START + activeItems),
                        IntStream.of(POWER_SLOT));
        var outputs = IntStream.range(OUTPUT_START, OUTPUT_START + activeItems);
        return (direction == Direction.UP
                        ? IntStream.concat(inputs, outputs)
                        : IntStream.concat(outputs, inputs))
                .toArray();
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction direction) {
        if (stack.isEmpty() || !MachineAccess.allowsInput(node, direction)) return false;
        if (slot == POWER_SLOT) {
            return ProcessingItemPort.canSupplyCharge(stack, node.energyTier());
        }
        return isInputSlotActive(slot) && !PowerPlatform.canDischarge(stack, node.energyTier());
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        if (stack.isEmpty() || !MachineAccess.allowsOutput(node, direction)) return false;
        if (!isOutputSlotActive(slot)) return false;
        int relFace = node.relativeFace(direction);
        return node.routing.allowsItemOutput(relFace, WorkshopPlatform.itemId(stack));
    }

    @Override
    public int automationLimit(int slot, ItemStack stack) {
        if (slot == POWER_SLOT) {
            return PowerPlatform.powerSlotLimit(stack);
        }
        if (slot >= DEDICATED_START && slot < DEDICATED_END) {
            return 1;
        }
        return stack.getMaxStackSize();
    }

    @Override
    public boolean stillValid(Player player) {
        return ChemicalPoolPlatform.canOpen(node, player);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (node.getLevel() != null) {
            node.onInventoryChanged();
        }
    }
}
