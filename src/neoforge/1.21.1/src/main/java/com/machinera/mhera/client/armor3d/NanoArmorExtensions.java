package com.machinera.mhera.client.armor3d;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Supplier;

public class NanoArmorExtensions implements IClientItemExtensions {
    private final Supplier<NanoArmorRenderer> factory;
    private NanoArmorRenderer renderer;

    public NanoArmorExtensions(Supplier<NanoArmorRenderer> factory) {
        this.factory = factory;
    }

    @Override
    @SuppressWarnings("removal")
    public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot,
                                                  HumanoidModel<?> original) {
        if (this.renderer == null) {
            this.renderer = this.factory.get();
        }
        this.renderer.prepForRender(entity, stack, slot, original);
        return this.renderer;
    }
}
