package com.machinera.mhera.equipment;

import com.machinera.mhera.content.ProcessingMachine;
import com.machinera.mhera.equipment.PortableSprayLogic.SprayKind;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.ItemAccessFluidHandler;

/** NeoForge 26.x spray item, fluid capability, particle, and damage hooks. */
final class NativeSpray {
    private static final Map<String, Optional<TagKey<Item>>> ITEM_TAGS = new ConcurrentHashMap<>();

    private NativeSpray() {}

    static Item createItem(Item.Properties properties, SprayKind kind) {
        return new SprayItem(properties, kind);
    }

    static void registerCapabilities(IEventBus bus) {
        bus.addListener(
                RegisterCapabilitiesEvent.class,
                event -> {
                    registerTank(event, SprayPlatform.flamethrower.get(), SprayKind.FLAMETHROWER);
                    registerTank(
                            event, SprayPlatform.chemicalSprayer.get(), SprayKind.CHEMICAL_SPRAYER);
                });
    }

    private static void registerTank(RegisterCapabilitiesEvent event, Item item, SprayKind kind) {
        event.registerItem(
                Capabilities.Fluid.ITEM,
                (stack, access) ->
                        new ItemAccessFluidHandler(
                                access,
                                SprayPlatform.sprayFluid.get(),
                                PortableSprayLogic.CAPACITY_MB) {
                            @Override
                            public boolean isValid(int index, FluidResource liquid) {
                                return super.isValid(index, liquid)
                                        && SprayPlatform.accepts(kind, liquid.getFluid());
                            }
                        },
                item);
    }

    static void sendDustParticle(
            ServerLevel level, double x, double y, double z, int colorRgb, float scale) {
        level.sendParticles(
                new DustParticleOptions(colorRgb & 0x00FFFFFF, scale),
                x,
                y,
                z,
                1,
                0.0,
                0.0,
                0.0,
                0.0);
    }

    static boolean dealFireDamage(
            ServerLevel level, LivingEntity target, LivingEntity attacker, float damage) {
        if (damage <= 0.0F) {
            return false;
        }
        markAttacker(target, attacker);
        return target.hurtServer(level, level.damageSources().inFire(), damage);
    }

    static boolean dealMagicDamage(
            ServerLevel level, LivingEntity target, LivingEntity attacker, float damage) {
        if (damage <= 0.0F) {
            return false;
        }
        markAttacker(target, attacker);
        return target.hurtServer(level, level.damageSources().magic(), damage);
    }

    static boolean dealPhysicalDamage(
            ServerLevel level, LivingEntity target, LivingEntity attacker, float damage) {
        if (damage <= 0.0F) {
            return false;
        }
        DamageSource source;
        if (attacker instanceof Player player) {
            source = level.damageSources().playerAttack(player);
        } else if (attacker != null) {
            source = level.damageSources().mobAttack(attacker);
        } else {
            source = level.damageSources().generic();
        }
        return target.hurtServer(level, source, damage);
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
                            var loc = Identifier.tryParse(raw);
                            return loc == null
                                    ? Optional.empty()
                                    : Optional.of(TagKey.create(Registries.ITEM, loc));
                        });
        return key.isPresent() && stack.is(key.get());
    }

    static boolean isOwnedPet(LivingEntity entity, UUID ownerId) {
        if (!(entity instanceof TamableAnimal pet) || !pet.isTame()) {
            return false;
        }
        var ownerRef = pet.getOwnerReference();
        return ownerRef != null && ownerId.equals(ownerRef.getUUID());
    }

    private static void markAttacker(LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player) {
            target.setLastHurtByPlayer(player, 100);
        } else if (attacker != null) {
            target.setLastHurtByMob(attacker);
        }
    }

    private static final class SprayItem extends Item {
        private final SprayKind kind;

        SprayItem(Properties properties, SprayKind kind) {
            super(properties);
            this.kind = kind;
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!PortableSprayLogic.canStartSpray(kind, player, stack)) {
                return InteractionResult.PASS;
            }
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }

        @Override
        public int getUseDuration(ItemStack stack, LivingEntity entity) {
            return PortableSprayLogic.USE_DURATION_TICKS;
        }

        @Override
        public ItemUseAnimation getUseAnimation(ItemStack stack) {
            return ItemUseAnimation.BOW;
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
                ItemStack stack,
                TooltipContext context,
                TooltipDisplay display,
                Consumer<Component> tooltip,
                TooltipFlag flags) {
            PortableSprayLogic.appendTooltip(kind, stack, tooltip);
        }
    }
}
