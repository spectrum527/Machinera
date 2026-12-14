package com.machinera.mhera.forge.content;

import com.machinera.mhera.content.CreativeCategory;
import com.machinera.mhera.forge.equipment.ForgeGear;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Binds the item families to Forge 1.20.1 creative mode tabs. */
final class ForgeCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "mhera");

    static {
        for (var category : CreativeCategory.values()) {
            TABS.register(
                    category.registryPath(),
                    () ->
                            CreativeModeTab.builder()
                                    .title(Component.translatable("itemGroup." + category.label()))
                                    .icon(() -> new ItemStack(item(category.icon())))
                                    .displayItems(
                                            (params, output) -> {
                                                for (var path : category.entries()) {
                                                    if (!com.machinera.mhera.content
                                                            .CompatMaterialVisibility.current()
                                                            .visible("mhera:" + path)) continue;
                                                    var entry = item(path);
                                                    if (entry != null) {
                                                        ForgeGear.addCreativeStacks(
                                                                entry, output::accept);
                                                    }
                                                }
                                            })
                                    .build());
        }
    }

    private ForgeCreativeTabs() {}

    static void register(IEventBus modBus) {
        TABS.register(modBus);
    }

    static Item.Properties itemProperties(String path) {
        return new Item.Properties();
    }

    private static Item item(String path) {
        return ForgeRegistries.ITEMS.getValue(ForgeContent.id(path));
    }
}
