package com.machinera.mhera.equipment;

import com.machinera.mhera.content.ProcessingMachine;
import com.machinera.mhera.equipment.PortableSprayLogic.SprayKind;
import com.machinera.mhera.forge.ForgeVersion;
import com.machinera.mhera.forge.content.ForgeContent;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Forge 1.19.2 item registration, fluid tank capabilities, and combat bridge for spray weapons. */
public final class SprayPlatform {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final Map<String, Optional<TagKey<Item>>> ITEM_TAGS = new ConcurrentHashMap<>();

    private SprayPlatform() {}

    /** Registers the High-Pressure Flamethrower and Chemical Sprayer items on Forge 1.19.2. */
    public static void install(DeferredRegister<Item> items) {
        items.register(
                "high_pressure_flamethrower",
                () -> new SprayItem("high_pressure_flamethrower", SprayKind.FLAMETHROWER));
        items.register(
                "chemical_sprayer",
                () -> new SprayItem("chemical_sprayer", SprayKind.CHEMICAL_SPRAYER));
    }

    static String fluidId(ItemStack stack) {
        return fluidKey(readFluid(stack));
    }

    static int fluidAmount(ItemStack stack) {
        return readFluid(stack).getAmount();
    }

    static Component fluidDisplayName(ItemStack stack) {
        FluidStack fluid = readFluid(stack);
        return fluid.isEmpty() ? null : fluid.getDisplayName();
    }

    static boolean drainFluid(ItemStack stack, int amount) {
        if (amount <= 0) {
            return true;
        }
        var resolved = stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve();
        if (resolved.isEmpty()) {
            return false;
        }
        var handler = resolved.orElseThrow();
        if (handler.drain(amount, FluidAction.SIMULATE).getAmount() < amount) {
            return false;
        }
        return handler.drain(amount, FluidAction.EXECUTE).getAmount() == amount;
    }

    static boolean fluidTagged(String fluidId, String tag) {
        return WorkshopPlatform.fluidTagged(fluidId, tag);
    }

    static String itemId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "";
        }
        var key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key == null ? "" : key.toString();
    }

    static boolean itemTagged(ItemStack stack, String tag) {
        if (stack == null || stack.isEmpty() || tag == null || tag.isEmpty()) {
            return false;
        }
        return ProcessingMachine.matchesTagAlias(
                tag, candidate -> matchesRawItemTag(stack, candidate));
    }

    private static boolean matchesRawItemTag(ItemStack stack, String tag) {
        var key =
                ITEM_TAGS.computeIfAbsent(
                        tag,
                        raw -> {
                            var loc = ResourceLocation.tryParse(raw);
                            return loc == null
                                    ? Optional.empty()
                                    : Optional.of(ForgeVersion.itemTag(loc));
                        });
        return key.isPresent() && stack.is(key.get());
    }

    static void corrodeArmorSlots(
            ServerLevel level, LivingEntity target, int durability, boolean acid) {
        for (var slot : ARMOR_SLOTS) {
            PortableSprayLogic.corrodeSlotIfMatch(level, target, slot, durability, acid);
        }
    }

    static void corrodeGlove(
            ServerLevel level, LivingEntity target, ItemStack stack, int durability) {
        // A Curios break must not broadcast a break event for either held item.
        stack.hurtAndBreak(durability, target, wearer -> {});
    }

    static void corrodeArmor(
            ServerLevel level,
            LivingEntity target,
            EquipmentSlot slot,
            ItemStack stack,
            int durability) {
        if (target == null || slot == null || stack == null || stack.isEmpty() || durability <= 0) {
            return;
        }
        if (!stack.isDamageableItem() || target instanceof Player player && player.isCreative()) {
            return;
        }
        stack.hurtAndBreak(durability, target, wearer -> wearer.broadcastBreakEvent(slot));
    }

    static void sendDustParticle(
            ServerLevel level, double x, double y, double z, int colorRgb, float scale) {
        float r = ((colorRgb >> 16) & 0xFF) / 255.0F;
        float g = ((colorRgb >> 8) & 0xFF) / 255.0F;
        float b = (colorRgb & 0xFF) / 255.0F;
        level.sendParticles(
                ForgeVersion.dustParticle(r, g, b, scale), x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
    }

    static boolean dealFireDamage(
            ServerLevel level, LivingEntity target, LivingEntity attacker, float damage) {
        if (damage <= 0.0F) {
            return false;
        }
        markAttacker(target, attacker);
        return target.hurt(ForgeVersion.inFireDamage(target), damage);
    }

    static boolean dealMagicDamage(
            ServerLevel level, LivingEntity target, LivingEntity attacker, float damage) {
        if (damage <= 0.0F) {
            return false;
        }
        markAttacker(target, attacker);
        return target.hurt(ForgeVersion.magicDamage(target), damage);
    }

    static float afterArmor(ServerLevel level, LivingEntity target, float damage) {
        return CombatRules.getDamageAfterAbsorb(
                damage,
                target.getArmorValue(),
                (float) target.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
    }

    static boolean dealPhysicalDamage(
            ServerLevel level, LivingEntity target, LivingEntity attacker, float damage) {
        if (damage <= 0.0F) {
            return false;
        }
        return target.hurt(ForgeVersion.attackDamage(target, attacker), damage);
    }

    static void ignite(LivingEntity target, int seconds) {
        if (seconds > 0) {
            target.setSecondsOnFire(seconds);
        }
    }

    static boolean isOwnedPet(LivingEntity entity, UUID ownerId) {
        return entity instanceof TamableAnimal pet
                && pet.isTame()
                && ownerId.equals(pet.getOwnerUUID());
    }

    private static void markAttacker(LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player) {
            target.setLastHurtByPlayer(player);
        } else if (attacker != null) {
            target.setLastHurtByMob(attacker);
        }
    }

    private static FluidStack readFluid(ItemStack stack) {
        return stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM)
                .map(handler -> handler.getFluidInTank(0))
                .orElse(FluidStack.EMPTY);
    }

    private static String fluidKey(FluidStack fluid) {
        if (fluid == null || fluid.isEmpty()) {
            return "";
        }
        var key = ForgeRegistries.FLUIDS.getKey(fluid.getFluid());
        return key == null ? "" : key.toString();
    }

    private static final class SprayItem extends Item {
        private final SprayKind kind;

        SprayItem(String path, SprayKind kind) {
            super(ForgeContent.itemProperties(path).stacksTo(1));
            this.kind = kind;
        }

        @Override
        public ICapabilityProvider initCapabilities(ItemStack stack, CompoundTag serialized) {
            return new FluidHandlerItemStack(stack, PortableSprayLogic.CAPACITY_MB) {
                @Override
                public boolean canFillFluidType(FluidStack fluid) {
                    return super.canFillFluidType(fluid)
                            && PortableSprayLogic.acceptsFluid(kind, fluidKey(fluid));
                }
            };
        }

        @Override
        public InteractionResultHolder<ItemStack> use(
                Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!PortableSprayLogic.canStartSpray(kind, player, stack)) {
                return InteractionResultHolder.pass(stack);
            }
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return PortableSprayLogic.USE_DURATION_TICKS;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.BOW;
        }

        @Override
        public void onUseTick(
                Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
            if (level instanceof ServerLevel server) {
                PortableSprayLogic.tick(kind, server, entity, stack, remainingUseDuration);
            }
        }

        @Override
        public boolean shouldCauseReequipAnimation(
                ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
            return slotChanged;
        }

        @Override
        public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
            return !oldStack.isEmpty() && oldStack.getItem() == newStack.getItem();
        }

        @Override
        public boolean isBarVisible(ItemStack stack) {
            return PortableSprayLogic.isBarVisible(stack);
        }

        @Override
        public int getBarWidth(ItemStack stack) {
            return PortableSprayLogic.barWidth(stack);
        }

        @Override
        public int getBarColor(ItemStack stack) {
            return PortableSprayLogic.barColor(kind, stack);
        }

        @Override
        public void appendHoverText(
                ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            PortableSprayLogic.appendTooltip(kind, stack, tooltip::add);
        }
    }
}
