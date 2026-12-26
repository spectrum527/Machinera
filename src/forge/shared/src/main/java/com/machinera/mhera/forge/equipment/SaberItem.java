package com.machinera.mhera.forge.equipment;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.machinera.mhera.content.PortableEquipment;
import com.machinera.mhera.equipment.QuantumSaber;
import java.util.function.Consumer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;

final class SaberItem extends ForgeGear.PoweredItem implements QuantumSaber {
    SaberItem(Properties p) {
        super(PortableEquipment.QUANTUM_SABER, p.stacksTo(1).fireResistant());
    }

    @Override
    public void verifyTagAfterLoad(net.minecraft.nbt.CompoundTag tag) {
        super.verifyTagAfterLoad(tag);
        if (tag.contains("avera_saber_fe")) {
            if (!tag.contains("mhera_fe"))
                tag.putLong(
                        "mhera_fe",
                        (long)
                                PortableEquipment.QUANTUM_SABER.stored(
                                        tag.getLong("avera_saber_fe")));
            tag.remove("avera_saber_fe");
        }
        if (tag.contains("avera_saber_active")) {
            if (!tag.contains("mhera_saber_active") && tag.getBoolean("avera_saber_active"))
                tag.putBoolean("mhera_saber_active", true);
            tag.remove("avera_saber_active");
        }
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new SaberRenderBase.Extension());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(
            Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        return toggle(stack, level, player)
                ? InteractionResultHolder.success(stack)
                : InteractionResultHolder.fail(stack);
    }

    @Override
    public boolean ignited(ItemStack stack) {
        return ForgeSaber.active(stack);
    }

    @Override
    public void ignited(ItemStack stack, boolean enable) {
        ForgeSaber.setActive(stack, enable);
    }

    @Override
    public boolean shouldCauseReequipAnimation(
            ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x4AE5FF;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(
            EquipmentSlot slot, ItemStack stack) {
        if (slot != EquipmentSlot.MAINHAND) return ImmutableMultimap.of();
        return ImmutableMultimap.of(
                Attributes.ATTACK_DAMAGE,
                new AttributeModifier(
                        BASE_ATTACK_DAMAGE_UUID,
                        "Saber damage",
                        damage(stack),
                        AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_SPEED,
                new AttributeModifier(
                        BASE_ATTACK_SPEED_UUID,
                        "Saber speed",
                        -2.4f,
                        AttributeModifier.Operation.ADDITION));
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction action) {
        return ToolActions.DEFAULT_SWORD_ACTIONS.contains(action);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return !stack.isEnchanted();
    }

    @Override
    public int getEnchantmentValue() {
        return QuantumSaber.ENCHANTABILITY;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment != Enchantments.UNBREAKING
                && enchantment != Enchantments.MENDING
                && enchantment.canEnchant(new ItemStack(Items.NETHERITE_SWORD));
    }
}
