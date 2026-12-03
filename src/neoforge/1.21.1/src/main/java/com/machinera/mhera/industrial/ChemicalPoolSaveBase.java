package com.machinera.mhera.industrial;

import com.machinera.mhera.content.ChemicalPoolLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** NeoForge 1.21.1 NBT persistence and client sync base for the Chemical Reaction Pool. */
abstract class ChemicalPoolSaveBase extends BlockEntity {
    ChemicalPoolSaveBase(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var node = (ChemicalPoolNode) this;
        var tag = new CompoundTag();
        tag.putString("mhera_routing", node.routing.serialize());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        var node = (ChemicalPoolNode) this;
        node.routing.deserialize(tag.getString("mhera_routing"));
    }

    @Override
    public void onDataPacket(
            net.minecraft.network.Connection connection,
            ClientboundBlockEntityDataPacket packet,
            HolderLookup.Provider registries) {
        var tag = packet.getTag();
        if (tag != null) {
            ((ChemicalPoolNode) this).routing.deserialize(tag.getString("mhera_routing"));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var node = (ChemicalPoolNode) this;
        var items = NonNullList.withSize(ChemicalPoolInventory.SIZE, ItemStack.EMPTY);
        for (int s = 0; s < items.size(); s++) {
            items.set(s, node.inventory.getItem(s));
        }
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putDouble("mhera_energy", node.energy);
        tag.putString("mhera_routing", node.routing.serialize());
        for (int i = 0; i < ChemicalPoolLogic.EXPANDED_FLUID_SLOTS; i++) {
            saveTank(tag, "mhera_in_tank_" + i, node.inputTanks[i]);
            saveTank(tag, "mhera_out_tank_" + i, node.outputTanks[i]);
        }
        for (int ch = 0; ch < 2; ch++) {
            var c = node.channels[ch];
            tag.putBoolean("mhera_ch_en_" + ch, c.enabled);
            tag.putString("mhera_ch_sel_" + ch, c.selectedRecipeId);
            tag.putString("mhera_ch_act_" + ch, c.activeRecipeId);
            tag.putInt("mhera_ch_prog_" + ch, c.progress);
            tag.putInt("mhera_ch_dur_" + ch, c.duration);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var node = (ChemicalPoolNode) this;
        var items = NonNullList.withSize(ChemicalPoolInventory.SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        for (int s = 0; s < items.size(); s++) {
            node.inventory.setItem(s, items.get(s));
        }
        double stored = tag.getDouble("mhera_energy");
        node.energy = Double.isFinite(stored) ? Math.max(0, stored) : 0;
        node.routing.deserialize(tag.getString("mhera_routing"));
        for (int i = 0; i < ChemicalPoolLogic.EXPANDED_FLUID_SLOTS; i++) {
            loadTank(tag, "mhera_in_tank_" + i, node.inputTanks[i]);
            loadTank(tag, "mhera_out_tank_" + i, node.outputTanks[i]);
        }
        for (int ch = 0; ch < 2; ch++) {
            var c = node.channels[ch];
            c.enabled = !tag.contains("mhera_ch_en_" + ch) || tag.getBoolean("mhera_ch_en_" + ch);
            c.selectedRecipeId = tag.getString("mhera_ch_sel_" + ch);
            c.activeRecipeId = tag.getString("mhera_ch_act_" + ch);
            c.progress = Math.max(0, tag.getInt("mhera_ch_prog_" + ch));
            c.duration = Math.max(0, tag.getInt("mhera_ch_dur_" + ch));
        }
        node.restoreUpgradeFlags();
    }

    private static void saveTank(CompoundTag root, String key, WorkshopNode.Tank tank) {
        if (tank.amount > 0 && !tank.id.isEmpty()) {
            var sub = new CompoundTag();
            sub.putString("FluidName", tank.id);
            sub.putInt("Amount", tank.amount);
            root.put(key, sub);
        }
    }

    private static void loadTank(CompoundTag root, String key, WorkshopNode.Tank tank) {
        var sub = root.getCompound(key);
        tank.restore(sub.getString("FluidName"), sub.getInt("Amount"));
    }
}
