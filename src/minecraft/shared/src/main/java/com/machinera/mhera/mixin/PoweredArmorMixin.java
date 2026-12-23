package com.machinera.mhera.mixin;

import com.machinera.mhera.equipment.ArmorEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

/** Allow the suit's own points above 30 without raising the global armor limit. */
@Mixin(value = AttributeInstance.class, remap = false)
abstract class PoweredArmorMixin {
    @Inject(
            method = {"calculateValue()D", "m_22137_()D"},
            at = @At("RETURN"),
            cancellable = true,
            locals = LocalCapture.CAPTURE_FAILHARD,
            remap = false)
    private void mhera$poweredArmor(
            CallbackInfoReturnable<Double> result, double additive, double raw) {
        if (raw <= 30 || result.getReturnValueD() != 30) return;
        var attribute = (AttributeInstance) (Object) this;
        if (attribute.getAttribute() != Attributes.ARMOR) return;
        // Respect reductions in the calculated value and exclude unrelated bonuses from the excess.
        double points = ArmorEffects.equippedArmorPoints(attribute);
        if (points > 30) result.setReturnValue(Math.min(raw, points));
    }
}
