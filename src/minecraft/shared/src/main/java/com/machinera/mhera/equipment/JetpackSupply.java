package com.machinera.mhera.equipment;

import com.machinera.mhera.compat.CuriosBack;
import com.machinera.mhera.content.Jetpack;
import com.machinera.mhera.content.Jetpack.Mode;
import com.machinera.mhera.content.PortableEquipment;
import com.machinera.mhera.power.EuItems;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** A one-tick snapshot of a worn pack, never of its host armor's own energy. */
record JetpackSupply(ItemStack stack, Jetpack kind, int available, int full, Jetpack.Fuel fuel) {
    static JetpackSupply read(ItemStack stack) {
        if (stack.isEmpty() || stack.getCount() != 1) return null;
        if (JetpackMount.installed(stack)) {
            var kind =
                    JetpackMount.device(stack) == PortableEquipment.HIGH_VOLTAGE_ELECTRIC_JETPACK
                            ? Jetpack.HIGH_VOLTAGE
                            : Jetpack.ELECTRIC;
            return new JetpackSupply(
                    stack, kind, (int) JetpackMount.energy(stack), kind.capacity, null);
        }
        if (stack.getItem() instanceof FlightTank tank) {
            var fuel = tank.fuel(stack);
            return new JetpackSupply(
                    stack, tank.kind(), fuel.available(), tank.kind().capacity * fuel.heat(), fuel);
        }
        var kind =
                switch (MountPlatform.itemId(stack)) {
                    case "mhera:electric_jetpack" -> Jetpack.ELECTRIC;
                    case "mhera:high_voltage_electric_jetpack" -> Jetpack.HIGH_VOLTAGE;
                    default -> null;
                };
        return kind == null
                ? null
                : new JetpackSupply(stack, kind, (int) EuItems.stored(stack), kind.capacity, null);
    }

    boolean pay(Mode mode, boolean creative) {
        int cost = kind.cost(mode);
        if (cost <= 0 || available < cost) return false;
        if (creative) return true;
        if (fuel != null) return ((FlightTank) stack.getItem()).withdraw(stack, fuel.pay(cost));
        if (JetpackMount.installed(stack)) return JetpackMount.spend(stack, cost, false);
        return EuItems.spend(stack, cost);
    }

    // Round positive sub-percent balances up to one basis point, never to "empty".
    int gauge(int spent) {
        if (full <= 0 || available <= spent) return 0;
        return (int) Math.min(10_000, Math.max(1, (long) (available - spent) * 10_000 / full));
    }

    static void tooltip(ItemStack stack, List<Component> lines) {
        var pack = read(stack);
        if (pack == null) return;
        if (JetpackMount.installed(stack)) {
            lines.add(
                    Component.translatable(
                            pack.kind == Jetpack.HIGH_VOLTAGE
                                    ? "item.mhera.jetpack.mounted_high_voltage"
                                    : "item.mhera.jetpack.mounted",
                            pack.available));
        } else if (pack.fuel != null) {
            lines.add(
                    Component.translatable(
                            pack.kind == Jetpack.AIR
                                    ? "tooltip.mhera.jetpack.air"
                                    : "tooltip.mhera.jetpack.gas",
                            pack.fuel.volume(),
                            pack.kind.capacity));
        }
        lines.add(
                Component.translatable(
                        "tooltip.mhera.jetpack.controls",
                        Component.keybind("key.mhera.jetpack_hover")));
        lines.add(
                Component.translatable(
                        pack.kind.cost(Mode.HIGH_SPEED) > 0
                                ? "tooltip.mhera.jetpack.reverse"
                                : "tooltip.mhera.jetpack.descend",
                        Component.keybind("key.sneak"),
                        Component.keybind("key.jump")));
    }

    record Selection(JetpackSupply source, boolean backup, boolean last) {}

    static Selection select(LivingEntity wearer, Mode mode) {
        JetpackSupply chest = read(wearer.getItemBySlot(EquipmentSlot.CHEST));
        JetpackSupply first = chest, chosen = null, reserve = null;
        if (chest != null) {
            if (chest.canPay(mode)) chosen = chest;
            if (chest.canPay(Mode.HOVER)) reserve = chest;
        }
        for (var item : CuriosBack.slots(wearer)) {
            var pack = read(item);
            if (pack == null || (chest != null && chest.stack == item)) continue;
            if (first == null) first = pack;
            if (!pack.canPay(Mode.HOVER)) continue;
            if (chosen != null) return new Selection(chosen, chosen != first, false);
            if (pack.canPay(mode)) chosen = pack;
            if (reserve == null) reserve = pack;
        }
        if (first == null) return null;
        if (chosen == null) chosen = reserve == null ? first : reserve;
        return new Selection(chosen, chosen != first, true);
    }

    private boolean canPay(Mode mode) {
        return available >= kind.cost(kind.supported(mode));
    }
}
