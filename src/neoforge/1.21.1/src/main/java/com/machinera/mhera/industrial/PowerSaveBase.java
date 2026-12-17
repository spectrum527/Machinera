package com.machinera.mhera.industrial;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Native save adapter for electrical devices and reactor components. */
abstract class PowerSaveBase extends BlockEntity {
    PowerSaveBase(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var node = (PowerNode) this;
        var stacks = NonNullList.withSize(node.inventory.getContainerSize(), ItemStack.EMPTY);
        for (int slot = 0; slot < stacks.size(); slot++)
            stacks.set(slot, node.inventory.getItem(slot));
        ContainerHelper.saveAllItems(tag, stacks, registries);
        tag.putLong("fe", (long) node.storedEu());
        tag.putDouble("water_fraction", node.waterFraction);
        tag.putInt("fuel", node.fuel);
        tag.putInt("millibuckets", node.liquid);
        tag.putInt("mode", node.powerMode());
        if (node.refundFe > 0) tag.putLong("refund_fe", node.refundFe);
        tag.putLong("transfer_cooldown", node.cooldownUntil);
        tag.putInt("chambers", node.chambers);
        tag.putInt("coolant", node.coolant);
        tag.putInt("hot_coolant", node.hotCoolant);
        if (node.kind == PowerKind.NUCLEAR_REACTOR) {
            tag.putInt("moderator_kind", node.moderator.kind());
            tag.putInt("moderator_feed", node.moderator.amount(false));
            tag.putInt("moderator_product", node.moderator.amount(true));
            tag.putInt("moderator_credit", node.moderator.credit());
        }
        if (node.owner != null) tag.putString("trade_owner", node.owner.toString());
        tag.putInt("offer_fe", node.saleSize);
        tag.putInt("trades", node.trades);
        tag.putLong("credit_fe", (long) node.credit);
        if (node.target != null) {
            tag.putBoolean("linked", true);
            tag.putLong("peer", node.target.asLong());
        }
        tag.putInt("hull_heat", node.reactor.heat());
        tag.putDouble("output", node.reactor.output());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var node = (PowerNode) this;
        var stacks = NonNullList.withSize(node.inventory.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, stacks, registries);
        for (int slot = 0; slot < stacks.size(); slot++)
            node.inventory.setItem(slot, stacks.get(slot));
        node.refundFe = Math.max(0, tag.getLong("refund_fe"));
        node.loadPower(nonNegative(tag.getLong("fe")), Math.max(0, tag.getInt("mode")));
        node.waterFraction = nonNegative(tag.getDouble("water_fraction"));
        node.fuel = Math.max(0, tag.getInt("fuel"));
        node.liquid = Math.max(0, tag.getInt("millibuckets"));
        node.chambers = Math.max(0, tag.getInt("chambers"));
        node.coolant = Math.min(ReactorVessel.TANK_CAPACITY, Math.max(0, tag.getInt("coolant")));
        node.hotCoolant =
                Math.min(ReactorVessel.TANK_CAPACITY, Math.max(0, tag.getInt("hot_coolant")));
        node.owner = parseUuid(tag.getString("trade_owner"));
        node.saleSize = tag.contains("offer_fe") ? Math.max(1, tag.getInt("offer_fe")) : 4000;
        node.trades = tag.getInt("trades");
        node.credit = nonNegative(tag.getLong("credit_fe"));
        node.target = tag.getBoolean("linked") ? BlockPos.of(tag.getLong("peer")) : null;
        node.cooldownUntil = tag.getLong("transfer_cooldown");
        node.moderator.restore(
                tag.getInt("moderator_kind"),
                tag.getInt("moderator_feed"),
                tag.getInt("moderator_product"),
                tag.getInt("moderator_credit"));
        node.reactor.restore(
                Math.max(0, tag.getInt("hull_heat")), nonNegative(tag.getDouble("output")));
    }

    private static double nonNegative(double value) {
        return Double.isFinite(value) && value > 0 ? value : 0;
    }

    private static java.util.UUID parseUuid(String raw) {
        if (raw == null || raw.isEmpty()) return null;
        try {
            return java.util.UUID.fromString(raw);
        } catch (IllegalArgumentException malformed) {
            return null;
        }
    }

    @Override
    protected void collectImplicitComponents(
            net.minecraft.core.component.DataComponentMap.Builder out) {
        super.collectImplicitComponents(out);
        var node = (PowerNode) this;
        if (node.kind.lowTier() > 0 && node.refundFe > 0) {
            var tag = new net.minecraft.nbt.CompoundTag();
            tag.putLong("refund_fe", node.refundFe);
            out.set(
                    net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                    net.minecraft.world.item.component.CustomData.of(tag));
            out.set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 1);
        }
    }

    @Override
    protected void applyImplicitComponents(
            net.minecraft.world.level.block.entity.BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        var data = input.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (data == null) return;
        var tag = data.copyTag();
        var node = (PowerNode) this;
        if (node.kind.lowTier() > 0)
            node.refundFe = Math.max(node.refundFe, Math.min(98304L, tag.getLong("refund_fe")));
    }
}
