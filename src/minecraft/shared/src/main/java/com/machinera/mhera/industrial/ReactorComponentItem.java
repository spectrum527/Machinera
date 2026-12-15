package com.machinera.mhera.industrial;

import com.machinera.mhera.reactor.ReactorComponent;
import com.machinera.mhera.reactor.ReactorComponentRegistry;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Displays the reactor's synced counter without adding vanilla damage to the stack. */
final class ReactorComponentItem extends Item {
    private final String path;

    ReactorComponentItem(Properties properties, String path) {
        super(properties);
        this.path = path;
    }

    private static int limit(ReactorComponent spec) {
        return spec.maxHeat() > 0 ? spec.maxHeat() : spec.maxDurability();
    }

    private static int displayedValue(ItemStack stack, ReactorComponent spec, int limit) {
        int used = Mth.clamp(PowerPlatform.reactorUse(stack), 0, limit);
        // Breeders accumulate progress. All other counters consume life or heat capacity.
        return spec.isBreeder() ? used : limit - used;
    }

    private float fraction(ItemStack stack) {
        var spec = ReactorComponentRegistry.get(path);
        int limit = limit(spec);
        return limit > 0 ? (float) displayedValue(stack, spec, limit) / limit : 0;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return PowerPlatform.reactorUse(stack) > 0 && limit(ReactorComponentRegistry.get(path)) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        float fraction = fraction(stack);
        return fraction > 0 ? Math.max(1, Math.round(13 * fraction)) : 0;
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb(fraction(stack) / 3.0F, 1.0F, 1.0F);
    }

    static void appendTooltip(ItemStack stack, List<Component> tooltip) {
        if (!(stack.getItem() instanceof ReactorComponentItem item)) return;
        var spec = ReactorComponentRegistry.get(item.path);
        int limit = limit(spec);
        if (limit <= 0) return;
        String key;
        if (spec.isBreeder()) key = "tooltip.mhera.reactor.breeder";
        else if (spec.isFuelRod()) key = "tooltip.mhera.reactor.fuel";
        else if (spec.isReflector()) key = "tooltip.mhera.reactor.reflector";
        else key = "tooltip.mhera.reactor.heat";
        tooltip.add(
                Component.translatable(key, displayedValue(stack, spec, limit), limit)
                        .withStyle(ChatFormatting.GRAY));
    }
}
