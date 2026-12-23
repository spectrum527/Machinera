package com.machinera.mhera.client.armor3d;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Client-only bridge to the loader's armor material and foil passes. */
public final class NanoArmorExtensions implements IClientItemExtensions {
    /** Return the native texture when a replacement is unavailable or the armor is trimmed. */
    public static String texture(Entity wearer, ItemStack stack, EquipmentSlot slot) {
        var draw = NanoArmorRenderer.resolve(wearer, stack, slot);
        return draw == null ? null : ArmorPlatform.id(draw.mesh().texture()).toString();
    }

    @Override
    public Model getGenericArmorModel(
            LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        var draw = NanoArmorRenderer.resolve(entity, stack, slot);
        if (draw == null) return original;
        return new NanoArmorRenderer(original, draw) {
            @Override
            public void renderToBuffer(
                    PoseStack poses,
                    VertexConsumer buffer,
                    int light,
                    int overlay,
                    float red,
                    float green,
                    float blue,
                    float alpha) {
                int color =
                        ((int) (alpha * 255) << 24)
                                | ((int) (red * 255) << 16)
                                | ((int) (green * 255) << 8)
                                | (int) (blue * 255);
                base(poses, buffer, light, overlay, color);
            }
        };
    }
}
