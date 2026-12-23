package com.machinera.mhera.client.armor3d;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

final class ArmorPlatform {
    private ArmorPlatform() {}

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("mhera", path);
    }

    static String path(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id != null && "mhera".equals(id.getNamespace()) ? id.getPath() : "";
    }

    static boolean glider(ItemStack stack, LivingEntity entity) {
        return stack.canElytraFly(entity);
    }

    static boolean trimmed(ItemStack stack) {
        return stack.has(DataComponents.TRIM);
    }

    static VertexConsumer base(MultiBufferSource buffers, ArmorVisuals.Draw draw) {
        return ItemRenderer.getArmorFoilBuffer(
                buffers, RenderType.armorCutoutNoCull(id(draw.mesh().texture())), draw.foil());
    }
}
