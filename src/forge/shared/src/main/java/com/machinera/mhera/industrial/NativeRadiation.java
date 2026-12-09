package com.machinera.mhera.industrial;

import com.machinera.mhera.content.RadiationRules;
import com.machinera.mhera.forge.ForgeVersion;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

final class NativeRadiation extends MobEffect {
    NativeRadiation() {
        super(MobEffectCategory.HARMFUL, 0x719630);
    }

    @Override
    public boolean isDurationEffectTick(int ticks, int amp) {
        return RadiationRules.damageTick(ticks, amp);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amp) {
        if (com.machinera.mhera.equipment.ArmorEffects.fullHazmat(entity)) return;
        entity.hurt(ForgeVersion.magicDamage(entity), RadiationRules.damage(amp));
    }

    @Override
    public List<ItemStack> getCurativeItems() {
        return new ArrayList<>();
    }
}
