package com.machinera.mhera.equipment;

import com.machinera.mhera.content.Jetpack;
import com.machinera.mhera.content.PortableEquipment;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Electric jetpack mounting, charging and recovery from the original chest item. */
public final class JetpackMount {
    private static final Map<ServerPlayer, BeforeDamage> DAMAGED = new WeakHashMap<>();

    private JetpackMount() {}

    /** Whether the stack carries an installed jetpack, including an empty one. */
    public static boolean installed(ItemStack stack) {
        return !stack.isEmpty() && MountPlatform.read(stack) >= 0;
    }

    /** Old mounts have no type flag and retain the ordinary electric unit. */
    public static PortableEquipment device(ItemStack stack) {
        return MountPlatform.highVoltage(stack)
                ? PortableEquipment.HIGH_VOLTAGE_ELECTRIC_JETPACK
                : PortableEquipment.ELECTRIC_JETPACK;
    }

    /** Reads available flight energy within the attached pack. */
    public static double energy(ItemStack stack) {
        return installed(stack) ? device(stack).stored(MountPlatform.read(stack)) : 0;
    }

    /** Transfers FE accepted into the installed flight unit. */
    public static double charge(ItemStack stack, double offered, int tier) {
        if (!installed(stack) || stack.getCount() != 1) return 0;
        double prior = device(stack).stored(MountPlatform.read(stack));
        double accepted = device(stack).chargeAmount(offered, prior, tier);
        if (accepted > 0) MountPlatform.write(stack, prior + accepted);
        return accepted;
    }

    /** Pays for one thrust or hover tick from the separately tracked attached pack. */
    public static boolean thrust(ItemStack stack, boolean hover, boolean creative) {
        var pack =
                device(stack) == PortableEquipment.HIGH_VOLTAGE_ELECTRIC_JETPACK
                        ? Jetpack.HIGH_VOLTAGE
                        : Jetpack.ELECTRIC;
        return spend(stack, pack.cost(hover ? Jetpack.Mode.HOVER : Jetpack.Mode.NORMAL), creative);
    }

    static boolean spend(ItemStack stack, int cost, boolean creative) {
        if (cost <= 0 || !installed(stack)) return false;
        double energy = energy(stack);
        if (energy < cost) return false;
        if (!creative) MountPlatform.write(stack, energy - cost);
        return true;
    }

    /** Combines one chestplate, attachment plate and electric jetpack in the native recipe. */
    public static ItemStack craft(List<ItemStack> inputs) {
        ItemStack chest = ItemStack.EMPTY;
        ItemStack jetpack = ItemStack.EMPTY;
        boolean plate = false;
        for (var stack : inputs) {
            if (stack.isEmpty()) continue;
            String id = MountPlatform.itemId(stack);
            if (id.equals("mhera:electric_jetpack")
                    || id.equals("mhera:high_voltage_electric_jetpack")) {
                if (!jetpack.isEmpty()) return ItemStack.EMPTY;
                jetpack = stack;
            } else if (id.equals("mhera:jetpack_attachment_plate") && !plate) plate = true;
            else if (chest.isEmpty() && MountPlatform.chestArmor(stack) && !installed(stack))
                chest = stack;
            else return ItemStack.EMPTY;
        }
        if (chest.isEmpty() || jetpack.isEmpty() || !plate) return ItemStack.EMPTY;
        var mounted = chest.copy();
        mounted.setCount(1);
        MountPlatform.highVoltage(
                mounted,
                MountPlatform.itemId(jetpack).equals("mhera:high_voltage_electric_jetpack"));
        MountPlatform.write(mounted, device(mounted).stored(MountPlatform.packEnergy(jetpack)));
        return mounted;
    }

    /** Captures the actual worn stack before a native damage operation writes durability. */
    public static void beforeDamage(ServerPlayer player) {
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (installed(chest))
            DAMAGED.put(player, new BeforeDamage(chest, device(chest).path, energy(chest)));
        else DAMAGED.remove(player);
    }

    /** Returns one standalone pack only if that same stack broke during this damage operation. */
    public static void afterDamage(ServerPlayer player) {
        var snapshot = DAMAGED.remove(player);
        if (snapshot == null || !snapshot.chest().isEmpty()) return;
        var recovered = MountPlatform.recover(snapshot.path(), snapshot.fe());
        if (!player.getInventory().add(recovered)) player.drop(recovered, false);
    }

    private record BeforeDamage(ItemStack chest, String path, double fe) {}
}
