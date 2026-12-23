package com.machinera.mhera.client.armor3d;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

final class ArmorPlatform {
    private ArmorPlatform() {}

    static ResourceLocation id(String path) {
        return new ResourceLocation("mhera", path);
    }

    static String path(ItemStack stack) {
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && "mhera".equals(id.getNamespace()) ? id.getPath() : "";
    }

    static boolean glider(ItemStack stack, LivingEntity entity) {
        return stack.canElytraFly(entity);
    }

    static boolean trimmed(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains("Trim");
    }

    static VertexConsumer base(MultiBufferSource buffers, ArmorVisuals.Draw draw) {
        return ItemRenderer.getArmorFoilBuffer(
                buffers,
                RenderType.armorCutoutNoCull(id(draw.mesh().texture())),
                false,
                draw.foil());
    }
}
