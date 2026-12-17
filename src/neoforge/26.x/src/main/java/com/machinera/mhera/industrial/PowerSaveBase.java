package com.machinera.mhera.industrial;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Native save adapter for electrical devices and reactor components. */
abstract class PowerSaveBase extends BlockEntity {
    final LavaInlet inlet = new LavaInlet((PowerNode) this);

    PowerSaveBase(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput tag) {
        super.saveAdditional(tag);
        var node = (PowerNode) this;
        var contents =
                java.util.stream.IntStream.range(0, node.inventory.getContainerSize())
                        .mapToObj(node.inventory::getItem)
                        .toList();
        tag.store("items", ItemStack.OPTIONAL_CODEC.listOf(), contents);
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
    protected void loadAdditional(ValueInput tag) {
        super.loadAdditional(tag);
        var node = (PowerNode) this;
        var stacks =
                tag.read("items", ItemStack.OPTIONAL_CODEC.listOf()).orElseGet(java.util.List::of);
        for (int slot = 0; slot < node.inventory.getContainerSize(); slot++)
            node.inventory.setItem(slot, slot < stacks.size() ? stacks.get(slot) : ItemStack.EMPTY);
        node.refundFe = Math.max(0, tag.getLongOr("refund_fe", 0));
        node.loadPower(nonNegative(tag.getLongOr("fe", 0)), Math.max(0, tag.getIntOr("mode", 0)));
        node.waterFraction = nonNegative(tag.getDoubleOr("water_fraction", 0));
        node.fuel = Math.max(0, tag.getIntOr("fuel", 0));
        node.liquid = Math.max(0, tag.getIntOr("millibuckets", 0));
        node.chambers = Math.max(0, tag.getIntOr("chambers", 0));
        node.coolant =
                Math.min(ReactorVessel.TANK_CAPACITY, Math.max(0, tag.getIntOr("coolant", 0)));
        node.hotCoolant =
                Math.min(ReactorVessel.TANK_CAPACITY, Math.max(0, tag.getIntOr("hot_coolant", 0)));
        node.owner = tag.getString("trade_owner").map(PowerSaveBase::parseUuid).orElse(null);
        node.saleSize = Math.max(1, tag.getIntOr("offer_fe", 4000));
        node.trades = tag.getIntOr("trades", 0);
        node.credit = nonNegative(tag.getLongOr("credit_fe", 0));
        node.target =
                tag.getBooleanOr("linked", false) ? BlockPos.of(tag.getLongOr("peer", 0)) : null;
        node.cooldownUntil = tag.getLongOr("transfer_cooldown", 0);
        node.moderator.restore(
                tag.getIntOr("moderator_kind", 0),
                tag.getIntOr("moderator_feed", 0),
                tag.getIntOr("moderator_product", 0),
                tag.getIntOr("moderator_credit", 0));
        node.reactor.restore(
                Math.max(0, tag.getIntOr("hull_heat", 0)),
                nonNegative(tag.getDoubleOr("output", 0)));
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
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (getLevel() instanceof ServerLevel server)
            Containers.dropContents(server, pos, ((PowerNode) this).inventory);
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
    protected void applyImplicitComponents(net.minecraft.core.component.DataComponentGetter input) {
        super.applyImplicitComponents(input);
        var data = input.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (data == null) return;
        var tag = data.copyTag();
        var node = (PowerNode) this;
        if (node.kind.lowTier() > 0)
            node.refundFe =
                    Math.max(node.refundFe, Math.min(98304L, tag.getLongOr("refund_fe", 0)));
    }
}
