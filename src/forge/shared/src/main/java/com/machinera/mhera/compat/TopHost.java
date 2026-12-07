package com.machinera.mhera.compat;

import com.machinera.mhera.forge.content.CableBlock;
import com.machinera.mhera.forge.equipment.ForgeGear;
import java.util.function.Function;
import mcjty.theoneprobe.api.ITheOneProbe;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fml.InterModComms;

final class TopHost {
    private TopHost() {}

    static void enqueue() {
        InterModComms.sendTo(
                "theoneprobe",
                "getTheOneProbe",
                () -> (Function<ITheOneProbe, Void>) TopProbe::register);
    }

    static boolean isCable(BlockState state) {
        return state.getBlock() instanceof CableBlock;
    }

    static boolean electricBoat(Entity entity) {
        var id =
                net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return id != null
                && id.getNamespace().equals("mhera")
                && id.getPath().equals("electric_boat");
    }

    static ItemStack riderBattery(Entity boat) {
        Entity rider = boat.getControllingPassenger();
        return rider instanceof LivingEntity living ? ForgeGear.boatPack(living) : ItemStack.EMPTY;
    }

    static double stored(ItemStack pack) {
        return ForgeGear.stored(pack);
    }

    static double capacity(ItemStack pack) {
        return ForgeGear.capacity(pack);
    }
}
