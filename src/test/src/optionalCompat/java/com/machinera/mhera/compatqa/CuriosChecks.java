package com.machinera.mhera.compatqa;

import com.machinera.mhera.content.Jetpack;
import com.machinera.mhera.equipment.JetpackFlight;
import com.machinera.mhera.equipment.JetpackFrame;
import com.machinera.mhera.gameplay.PortableGear;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

final class CuriosChecks {
    private CuriosChecks() {}

    static void equip(ServerPlayer player, ItemStack pack) {
        var inventory = CuriosApi.getCuriosInventory(player).orElseThrow();
        OptionalCompatFixture.require(
                CuriosApi.getEntitySlots(player).containsKey("back"),
                "IC2 datapack grants the default back slot");
        if (inventory.getStacksHandler("back").isEmpty()) inventory.reset();
        var handler = inventory.getStacksHandler("back").orElseThrow();

        var context = new SlotContext("back", player, 0, false, true);
        for (var path :
                new String[] {
                    "batpack",
                    "advanced_batpack",
                    "energy_pack",
                    "electric_jetpack",
                    "jetpack",
                    "high_voltage_electric_jetpack",
                    "compressed_gas_jetpack"
                }) {
            OptionalCompatFixture.require(
                    CuriosApi.isStackValid(context, new ItemStack(CompatHost.item(path))),
                    "Curios validates " + path + " in back slot");
        }
        OptionalCompatFixture.require(
                !CuriosApi.isStackValid(context, new ItemStack(Items.DIAMOND)),
                "Curios rejects an untagged item");
        handler.getStacks().setStackInSlot(0, pack);
    }

    static void jetpackFallback(ServerLevel level, ServerPlayer player) {
        var original = player.getItemBySlot(EquipmentSlot.CHEST);
        var primary = new ItemStack(CompatHost.item("high_voltage_electric_jetpack"));
        var spare = new ItemStack(CompatHost.item("electric_jetpack"));
        PortableGear.restoreEnergy(primary, 384);
        PortableGear.restoreEnergy(spare, 400_000);
        equip(player, spare);
        player.setItemSlot(EquipmentSlot.CHEST, primary);
        player.setOnGround(false);
        var frames = new java.util.ArrayList<JetpackFrame>();
        var flight =
                new JetpackFlight(
                        (p, frame) -> frames.add(frame),
                        (p, text) -> {},
                        (p, damage) -> {
                            throw new AssertionError("impact at rest");
                        });
        flight.accept(player, 4); // mode tap
        flight.accept(player, 5); // mode tap while jumping
        flight.tick(player, level);
        OptionalCompatFixture.require(
                frames.size() == 1
                        && frames.getFirst().mode() == Jetpack.Mode.HIGH_SPEED
                        && PortableGear.stored(primary) == 0
                        && PortableGear.stored(spare) == 400_000,
                "use final powered jet tick before switching");
        flight.accept(player, 0);
        flight.tick(player, level);
        OptionalCompatFixture.require(
                frames.size() == 2
                        && frames.getLast().mode() == Jetpack.Mode.HOVER
                        && frames.getLast().velocity().y == 0
                        && PortableGear.stored(unequip(player)) == 399_972,
                "automatic Curios hover fallback");
        player.setItemSlot(EquipmentSlot.CHEST, original);
        player.setOnGround(true);
        player.setDeltaMovement(0, 0, 0);
    }

    static ItemStack unequip(ServerPlayer player) {
        var inventory = CuriosApi.getCuriosInventory(player).orElseThrow();
        var stacks = inventory.getStacksHandler("back").orElseThrow().getStacks();
        var stack = stacks.getStackInSlot(0);
        stacks.setStackInSlot(0, ItemStack.EMPTY);
        return stack;
    }
}
