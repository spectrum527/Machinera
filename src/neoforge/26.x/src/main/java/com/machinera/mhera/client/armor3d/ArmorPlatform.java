package com.machinera.mhera.client.armor3d;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

final class ArmorPlatform {
    private ArmorPlatform() {}

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("mhera", path);
    }

    static String path(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id != null && "mhera".equals(id.getNamespace()) ? id.getPath() : "";
    }

    static boolean glider(ItemStack stack, LivingEntity entity) {
        return stack.has(DataComponents.GLIDER);
    }

    static boolean trimmed(ItemStack stack) {
        return stack.has(DataComponents.TRIM);
    }
}
