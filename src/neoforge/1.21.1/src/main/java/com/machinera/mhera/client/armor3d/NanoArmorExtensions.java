package com.machinera.mhera.client.armor3d;

import com.machinera.mhera.equipment.ArmorEffects;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Client-only bridge to the loader's armor material and foil passes. */
public final class NanoArmorExtensions implements IClientItemExtensions {
    /** Return the native texture when a replacement is unavailable or the armor is trimmed. */
    public static ResourceLocation texture(Entity wearer, ItemStack stack, EquipmentSlot slot) {
        var draw = NanoArmorRenderer.resolve(wearer, stack, slot);
        return draw == null ? null : ArmorPlatform.id(draw.mesh().texture());
    }

    @Override
    public Model getGenericArmorModel(
            LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        var draw = NanoArmorRenderer.resolve(entity, stack, slot);
        if (draw == null) return original;
        return new NanoArmorRenderer(original, draw) {
            @Override
            public void renderToBuffer(
                    PoseStack poses, VertexConsumer buffer, int light, int overlay, int color) {

                base(poses, buffer, light, overlay, color);
            }
        };
    }

    @Override
    public int getArmorLayerTintColor(
            ItemStack stack,
            LivingEntity entity,
            ArmorMaterial.Layer layer,
            int index,
            int fallbackColor) {
        // The quantum atlas already includes the vanilla overlay. Draw its emissive mask once in
        // the layer.
        if (index > 0
                && stack.getItem() instanceof ArmorEffects.Wearable item
                && NanoArmorRenderer.resolve(entity, stack, item.piece().slot()) != null) return 0;
        return IClientItemExtensions.super.getArmorLayerTintColor(
                stack, entity, layer, index, fallbackColor);
    }
}
