package com.machinera.mhera.industrial;

import com.machinera.mhera.content.ElectricalTooltipCatalog;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Appends standardized electrical parameter tooltips to Machinera EU blocks and cables. */
final class ElectricalTooltips {
    private ElectricalTooltips() {}

    static void appendTooltip(ItemStack stack, List<Component> tooltip) {
        if (stack.isEmpty()) return;
        String id = WorkshopPlatform.itemId(stack);
        if (!id.startsWith("mhera:")) return;
        ElectricalTooltipCatalog.Entry entry = ElectricalTooltipCatalog.lookup(id);
        if (entry == null) return;
        Object[] args = entry.args();
        tooltip.add(
                Component.translatable(entry.translationKey(), args)
                        .withStyle(ChatFormatting.GRAY));
    }
}
