package com.machinera.mhera.industrial;

import com.machinera.mhera.content.ChemicalPoolLogic;
import com.machinera.mhera.industrial.WorkshopPlans.Liquid;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;

/** NeoForge 26.x persistence, client sync, and transactional tank journal for Chemical Pool. */
abstract class ChemicalPoolSaveBase extends BlockEntity {
    record TankSnapshot(List<Liquid> inputs, List<Liquid> outputs) {}

    final SnapshotJournal<TankSnapshot> fluidJournal =
            new SnapshotJournal<>() {
                @Override
                protected TankSnapshot createSnapshot() {
                    var node = (ChemicalPoolNode) ChemicalPoolSaveBase.this;
                    var ins = new ArrayList<Liquid>(ChemicalPoolLogic.EXPANDED_FLUID_SLOTS);
                    var outs = new ArrayList<Liquid>(ChemicalPoolLogic.EXPANDED_FLUID_SLOTS);
                    for (int i = 0; i < ChemicalPoolLogic.EXPANDED_FLUID_SLOTS; i++) {
                        ins.add(new Liquid(node.inputTanks[i].id, node.inputTanks[i].amount));
                        outs.add(new Liquid(node.outputTanks[i].id, node.outputTanks[i].amount));
                    }
                    return new TankSnapshot(List.copyOf(ins), List.copyOf(outs));
                }

                @Override
                protected void revertToSnapshot(TankSnapshot snapshot) {
                    var node = (ChemicalPoolNode) ChemicalPoolSaveBase.this;
                    for (int i = 0; i < ChemicalPoolLogic.EXPANDED_FLUID_SLOTS; i++) {
                        var in = snapshot.inputs.get(i);
                        var out = snapshot.outputs.get(i);
                        node.inputTanks[i].restore(in.id(), in.amount());
                        node.outputTanks[i].restore(out.id(), out.amount());
                    }
                }
            };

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
    public void handleUpdateTag(ValueInput input) {
        ((ChemicalPoolNode) this).routing.deserialize(input.getStringOr("mhera_routing", ""));
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection, ValueInput input) {
        ((ChemicalPoolNode) this).routing.deserialize(input.getStringOr("mhera_routing", ""));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        var node = (ChemicalPoolNode) this;
        var items = new ArrayList<ItemStack>(ChemicalPoolInventory.SIZE);
        for (int s = 0; s < ChemicalPoolInventory.SIZE; s++) {
            items.add(node.inventory.getItem(s));
        }
        output.store("items", ItemStack.OPTIONAL_CODEC.listOf(), items);
        output.putDouble("mhera_energy", node.energy);
        output.putString("mhera_routing", node.routing.serialize());
        for (int i = 0; i < ChemicalPoolLogic.EXPANDED_FLUID_SLOTS; i++) {
            output.putString("mhera_in_fluid_" + i, node.inputTanks[i].id);
            output.putInt("mhera_in_amount_" + i, node.inputTanks[i].amount);
            output.putString("mhera_out_fluid_" + i, node.outputTanks[i].id);
            output.putInt("mhera_out_amount_" + i, node.outputTanks[i].amount);
        }
        for (int ch = 0; ch < 2; ch++) {
            var c = node.channels[ch];
            output.putBoolean("mhera_ch_en_" + ch, c.enabled);
            output.putString("mhera_ch_sel_" + ch, c.selectedRecipeId);
            output.putString("mhera_ch_act_" + ch, c.activeRecipeId);
            output.putInt("mhera_ch_prog_" + ch, c.progress);
            output.putInt("mhera_ch_dur_" + ch, c.duration);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        var node = (ChemicalPoolNode) this;
        var items = input.read("items", ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of());
        for (int s = 0; s < ChemicalPoolInventory.SIZE; s++) {
            node.inventory.setItem(s, s < items.size() ? items.get(s) : ItemStack.EMPTY);
        }
        double stored = input.getDoubleOr("mhera_energy", 0);
        node.energy = Double.isFinite(stored) ? Math.max(0, stored) : 0;
        node.routing.deserialize(input.getStringOr("mhera_routing", ""));
        for (int i = 0; i < ChemicalPoolLogic.EXPANDED_FLUID_SLOTS; i++) {
            node.inputTanks[i].restore(
                    input.getStringOr("mhera_in_fluid_" + i, ""),
                    input.getIntOr("mhera_in_amount_" + i, 0));
            node.outputTanks[i].restore(
                    input.getStringOr("mhera_out_fluid_" + i, ""),
                    input.getIntOr("mhera_out_amount_" + i, 0));
        }
        for (int ch = 0; ch < 2; ch++) {
            var c = node.channels[ch];
            c.enabled = input.getBooleanOr("mhera_ch_en_" + ch, true);
            c.selectedRecipeId = input.getStringOr("mhera_ch_sel_" + ch, "");
            c.activeRecipeId = input.getStringOr("mhera_ch_act_" + ch, "");
            c.progress = Math.max(0, input.getIntOr("mhera_ch_prog_" + ch, 0));
            c.duration = Math.max(0, input.getIntOr("mhera_ch_dur_" + ch, 0));
        }
        node.restoreUpgradeFlags();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (getLevel() instanceof ServerLevel server) {
            Containers.dropContents(server, pos, ((ChemicalPoolNode) this).inventory);
        }
    }
}
