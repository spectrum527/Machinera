package com.machinera.mhera.logistics;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Filter samples are read-only copies. The server always reads the actual carried stack. */
final class PipeSorterMenu extends AbstractContainerMenu {
    private final TransportNode node;
    private final Player owner;
    final SimpleContainerData data = new SimpleContainerData(11);

    PipeSorterMenu(int id, Inventory player, TransportNode node) {
        super(TankMenus.SORTER.get(), id);
        this.node = node;
        owner = player.player;
        var samples = node == null ? new SimpleContainer(PipeSettings.ROWS) : node.settings.samples;
        for (int i = 0; i < PipeSettings.ROWS; i++) {
            addSlot(
                    new Slot(samples, i, 8 + i * 18, 28) {
                        @Override
                        public boolean mayPlace(ItemStack stack) {
                            return false;
                        }

                        @Override
                        public boolean mayPickup(Player player) {
                            return false;
                        }

                        @Override
                        public int getMaxStackSize() {
                            return 1;
                        }
                    });
        }
        for (int i = 0; i < 27; i++)
            addSlot(new Slot(player, 9 + i, 8 + 18 * (i % 9), 98 + 18 * (i / 9)));
        for (int i = 0; i < 9; i++) addSlot(new Slot(player, i, 8 + 18 * i, 156));
        addDataSlots(data);
        sync();
    }

    private void sync() {
        if (node == null) return;
        for (int i = 0; i < PipeSettings.ROWS; i++) data.set(i, node.settings.channels[i]);
        data.set(9, node.settings.strict ? 1 : 0);
        data.set(10, node.settings.color);
    }

    @Override
    public void broadcastChanges() {
        sync();
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        if (node == null) return true;
        var pos = node.getBlockPos();
        return player == owner
                && !node.isRemoved()
                && node.getLevel() instanceof ServerLevel world
                && world.hasChunkAt(pos)
                && world.getBlockEntity(pos) == node
                && player.mayBuild()
                && !player.isSpectator()
                && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64
                && world.mayInteract(player, pos);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (node == null
                || player.containerMenu != this
                || !stillValid(player)
                || button < 0
                || button > 36) return false;
        var settings = node.settings;
        int slot = button % 9;
        switch (button / 9) {
            case 0, 1 -> {
                var sample = button < 9 ? getCarried().copy() : ItemStack.EMPTY;
                if (!sample.isEmpty()) sample.setCount(1);
                settings.samples.setItem(slot, sample);
            }
            case 2, 3 ->
                    settings.channels[slot] =
                            Math.floorMod(
                                    settings.channels[slot] + (button < 27 ? 1 : -1),
                                    PipeSettings.COLORS.length);
            case 4 -> settings.strict = !settings.strict;
            default -> {
                return false;
            }
        }
        node.setChanged();
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 9 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = getSlot(index);
        var stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        var copy = stack.copy();
        if (!(index < 36
                ? moveItemStackTo(stack, 36, 45, false)
                : moveItemStackTo(stack, 9, 36, false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
