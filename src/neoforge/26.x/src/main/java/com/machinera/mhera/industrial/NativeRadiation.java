package com.machinera.mhera.industrial;

import com.machinera.mhera.content.RadiationRules;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.DeathProtection;
import net.minecraft.world.item.consume_effects.ClearAllStatusEffectsConsumeEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

final class NativeRadiation extends MobEffect {
    private static final TagKey<Item> MILK_BUCKETS =
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "buckets/milk"));
    private static final TagKey<Item> MILK_DRINKS =
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "drinks/milk"));

    NativeRadiation() {
        super(MobEffectCategory.HARMFUL, 0x719630);
    }

    static void installProtection(IEventBus game) {
        game.addListener(
                MobEffectEvent.Remove.class,
                event -> {
                    if (event.getEffectInstance() == null
                            || !(event.getEffect().value() instanceof NativeRadiation)) return;
                    if (isMilkCure(event.getEntity())) event.setCanceled(true);
                });
    }

    private static boolean isMilkCure(LivingEntity entity) {
        return StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE)
                .walk(
                        frames -> {
                            boolean removeAll = false;
                            boolean clearAllConsume = false;
                            var iterator = frames.limit(24).iterator();
                            while (iterator.hasNext()) {
                                var frame = iterator.next();
                                Class<?> cls = frame.getDeclaringClass();
                                if (cls == LivingEntity.class
                                        && "removeAllEffects".equals(frame.getMethodName())) {
                                    removeAll = true;
                                } else if (cls == ClearAllStatusEffectsConsumeEffect.class) {
                                    clearAllConsume = true;
                                } else if (clearAllConsume && cls == Consumable.class) {
                                    return true;
                                } else if (cls == DeathProtection.class) {
                                    return false;
                                }
                            }
                            return removeAll
                                    && entity.isUsingItem()
                                    && isMilkItem(entity.getUseItem());
                        });
    }

    private static boolean isMilkItem(ItemStack stack) {
        return !stack.isEmpty()
                && (stack.is(Items.MILK_BUCKET) || stack.is(MILK_BUCKETS) || stack.is(MILK_DRINKS));
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int ticks, int amp) {
        return RadiationRules.damageTick(ticks, amp);
    }

    @Override
    public boolean applyEffectTick(
            net.minecraft.server.level.ServerLevel level, LivingEntity entity, int amp) {
        if (com.machinera.mhera.equipment.ArmorEffects.fullHazmat(entity)) return true;
        entity.hurtServer(level, entity.damageSources().magic(), RadiationRules.damage(amp));
        return true;
    }
}
