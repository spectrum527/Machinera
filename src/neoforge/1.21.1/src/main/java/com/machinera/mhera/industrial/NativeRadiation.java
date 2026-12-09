package com.machinera.mhera.industrial;

import com.machinera.mhera.content.RadiationRules;
import java.util.Set;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.common.EffectCures;

final class NativeRadiation extends MobEffect {
    NativeRadiation() {
        super(MobEffectCategory.HARMFUL, 0x719630);
    }

    static void installProtection(IEventBus game) {}

    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance effectInstance) {
        cures.add(EffectCures.PROTECTED_BY_TOTEM);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int ticks, int amp) {
        return RadiationRules.damageTick(ticks, amp);
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amp) {
        if (com.machinera.mhera.equipment.ArmorEffects.fullHazmat(entity)) return true;
        entity.hurt(entity.damageSources().magic(), RadiationRules.damage(amp));
        return true;
    }
}
