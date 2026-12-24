package com.machinera.mhera.forge;

import com.machinera.mhera.client.armor3d.NanoArmorExtensions;
import com.machinera.mhera.equipment.ArmorEffects;
import com.machinera.mhera.equipment.ArmorEffects.Piece;
import com.machinera.mhera.forge.content.ForgeContent;
import com.machinera.mhera.forge.equipment.ForgeGear;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.joml.Vector3f;

/** Forge 1.20.1 adapter isolating Minecraft 1.19.2 vs 1.20.1 API differences for shared code. */
public final class ForgeVersion {
    private static final ResourceKey<ConfiguredFeature<?, ?>> RUBBER_TREE =
            ResourceKey.create(
                    Registries.CONFIGURED_FEATURE,
                    ResourceLocation.fromNamespaceAndPath("mhera", "rubber_tree"));

    private static final ArmorMaterial BRONZE_ARMOR =
            new ArmorMaterial() {
                @Override
                public int getDurabilityForType(ArmorItem.Type type) {
                    return switch (type) {
                        case BOOTS -> 195;
                        case LEGGINGS -> 225;
                        case CHESTPLATE -> 240;
                        case HELMET -> 165;
                    };
                }

                @Override
                public int getDefenseForType(ArmorItem.Type type) {
                    return switch (type) {
                        case BOOTS, HELMET -> 2;
                        case LEGGINGS -> 5;
                        case CHESTPLATE -> 6;
                    };
                }

                @Override
                public int getEnchantmentValue() {
                    return 9;
                }

                @Override
                public SoundEvent getEquipSound() {
                    return SoundEvents.ARMOR_EQUIP_IRON;
                }

                @Override
                public Ingredient getRepairIngredient() {
                    return Ingredient.of(
                            itemTag(
                                    ResourceLocation.fromNamespaceAndPath(
                                            "mhera", "bronze_ingots")));
                }

                @Override
                public String getName() {
                    return "mhera:bronze";
                }

                @Override
                public float getToughness() {
                    return 0;
                }

                @Override
                public float getKnockbackResistance() {
                    return 0;
                }
            };

    private ForgeVersion() {}

    /** Uses the same native damage source as a gliding wall impact. */
    public static void jetpackImpact(ServerPlayer player, float damage) {
        player.hurt(player.damageSources().flyIntoWall(), damage);
    }

    public static Level level(Entity entity) {
        return entity.level();
    }

    public static boolean onGround(Entity entity) {
        return entity.onGround();
    }

    public static ServerLevel serverLevel(ServerPlayer player) {
        return player.serverLevel();
    }

    public static BlockBehaviour.Properties metalProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL);
    }

    public static BlockBehaviour.Properties woodProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD);
    }

    public static BlockBehaviour.Properties liquidProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.WATER)
                .replaceable()
                .liquid()
                .pushReaction(PushReaction.DESTROY);
    }

    public static TagKey<Item> itemTag(ResourceLocation id) {
        return TagKey.create(Registries.ITEM, id);
    }

    public static TagKey<Block> blockTag(ResourceLocation id) {
        return TagKey.create(Registries.BLOCK, id);
    }

    public static TagKey<Fluid> fluidTag(ResourceLocation id) {
        return TagKey.create(Registries.FLUID, id);
    }

    public static int itemNumericId(Item item) {
        return BuiltInRegistries.ITEM.getId(item);
    }

    public static Item itemByNumericId(int id) {
        return BuiltInRegistries.ITEM.byId(id);
    }

    public static int fluidNumericId(Fluid fluid) {
        return BuiltInRegistries.FLUID.getId(fluid);
    }

    public static Fluid fluidByNumericId(int id) {
        return BuiltInRegistries.FLUID.byId(id);
    }

    public static SoundEvent soundEvent(ResourceLocation id) {
        return SoundEvent.createVariableRangeEvent(id);
    }

    public static void commandSuccess(
            CommandSourceStack source, Component message, boolean allowLogging) {
        source.sendSuccess(() -> message, allowLogging);
    }

    public static void explodeBlock(
            ServerLevel level, Entity source, double x, double y, double z, float power) {
        level.explode(source, x, y, z, power, Level.ExplosionInteraction.BLOCK);
    }

    public static void explodeTnt(
            ServerLevel level, Entity source, double x, double y, double z, float power) {
        level.explode(source, x, y, z, power, Level.ExplosionInteraction.TNT);
    }

    public static <C extends Container> ItemStack assemble(
            Recipe<C> recipe, C container, Level level) {
        return recipe.assemble(container, level.registryAccess());
    }

    public static void scrapRewards(
            ServerLevel level, ResourceLocation tableKey, Consumer<ItemStack> reward) {
        var params = new LootParams.Builder(level).create(LootContextParamSets.EMPTY);
        level.getServer().getLootData().getLootTable(tableKey).getRandomItems(params, reward);
    }

    public static DamageSource magicDamage(LivingEntity target) {
        return target.damageSources().magic();
    }

    public static DamageSource inFireDamage(LivingEntity target) {
        return target.damageSources().inFire();
    }

    public static DamageSource arrowDamage(AbstractArrow arrow, Entity owner) {
        return arrow.damageSources().arrow(arrow, owner);
    }

    public static DamageSource attackDamage(LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player) {
            return target.damageSources().playerAttack(player);
        }
        if (attacker != null) {
            return target.damageSources().mobAttack(attacker);
        }
        return target.damageSources().generic();
    }

    public static boolean isHazmatProtected(DamageSource source) {
        return source.is(DamageTypeTags.IS_FIRE)
                || source.is(DamageTypes.HOT_FLOOR)
                || source.is(DamageTypeTags.IS_LIGHTNING)
                || source.is(DamageTypes.LIGHTNING_BOLT)
                || source.getMsgId().equals("electricity");
    }

    public static boolean isVoidKill(DamageSource source) {
        return source.is(DamageTypes.FELL_OUT_OF_WORLD);
    }

    public static DustParticleOptions dustParticle(float r, float g, float b, float scale) {
        return new DustParticleOptions(new Vector3f(r, g, b), scale);
    }

    public static SaplingBlock rubberSapling() {
        return new SaplingBlock(
                new AbstractTreeGrower() {
                    @Override
                    protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(
                            RandomSource random, boolean flowers) {
                        return RUBBER_TREE;
                    }
                },
                Block.Properties.copy(Blocks.OAK_SAPLING));
    }

    public static Item bronzeArmor(EquipmentSlot slot, Item.Properties properties) {
        return new ArmorItem(BRONZE_ARMOR, armorType(slot), properties);
    }

    public static ArmorItem suitArmor(Piece piece) {
        return new SuitItem(piece);
    }

    private static ArmorItem.Type armorType(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> ArmorItem.Type.HELMET;
            case CHEST -> ArmorItem.Type.CHESTPLATE;
            case LEGS -> ArmorItem.Type.LEGGINGS;
            case FEET -> ArmorItem.Type.BOOTS;
            default -> throw new IllegalArgumentException("Not an armor slot: " + slot);
        };
    }

    /** Client-only 1.20.1 rendering helpers (loaded only on Dist.CLIENT). */
    public static final class Client {
        /** Adapts the active HUD draw context to the shared flight display. */
        public static void jetpackHud(net.minecraftforge.client.event.RenderGuiEvent.Post event) {
            if (net.minecraft.client.Minecraft.getInstance().options.hideGui) return;
            com.machinera.mhera.equipment.JetpackClient.draw(
                    com.machinera.mhera.gui.PanelGraphics.at(
                            event.getGuiGraphics(),
                            net.minecraft.client.Minecraft.getInstance().font,
                            0,
                            0));
        }

        private Client() {}

        public static net.minecraft.client.renderer.entity.EntityRenderer<Boat>
                texturedBoatRenderer(
                        net.minecraft.client.renderer.entity.EntityRendererProvider.Context context,
                        ResourceLocation texture) {
            return new net.minecraft.client.renderer.entity.BoatRenderer(context, false) {
                @Override
                public com.mojang.datafixers.util.Pair<
                                ResourceLocation, net.minecraft.client.model.ListModel<Boat>>
                        getModelWithLocation(Boat boat) {
                    return com.mojang.datafixers.util.Pair.of(
                            texture, super.getModelWithLocation(boat).getSecond());
                }
            };
        }
    }

    /** Base item supporting Forge 1.20.1 creative tabs via {@code ForgeCreativeTabs}. */
    public abstract static class CreativeItem extends Item {
        protected CreativeItem(Properties properties) {
            super(properties);
        }
    }

    /** Base machine block adapting 1.20.1 {@link LootParams.Builder} drops. */
    public abstract static class MachineBlockBase extends BaseEntityBlock {
        protected MachineBlockBase(Properties properties) {
            super(properties);
        }

        @Override
        public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
            var drops = super.getDrops(state, builder);
            return augmentDrops(
                    state,
                    drops,
                    builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY),
                    builder.getOptionalParameter(LootContextParams.TOOL));
        }

        protected abstract List<ItemStack> augmentDrops(
                BlockState state, List<ItemStack> drops, BlockEntity entity, ItemStack tool);
    }

    /** Base block adapting 1.20.1 {@link LootParams.Builder} drops. */
    public abstract static class DropBlockBase extends Block {
        protected DropBlockBase(Properties properties) {
            super(properties);
        }

        @Override
        public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
            var drops = super.getDrops(state, builder);
            return augmentDrops(
                    state, drops, builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY));
        }

        protected List<ItemStack> augmentDrops(
                BlockState state, List<ItemStack> drops, BlockEntity entity) {
            return drops;
        }
    }

    private record SuitMaterial(Piece piece) implements ArmorMaterial {
        private boolean alloy() {
            return piece.material().equals("alloy");
        }

        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            return piece.durability();
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return alloy() ? 6 : 0;
        }

        @Override
        public int getEnchantmentValue() {
            return alloy() ? 12 : 0;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_LEATHER;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return alloy()
                    ? Ingredient.of(
                            itemTag(ResourceLocation.fromNamespaceAndPath("mhera", "alloys")))
                    : Ingredient.EMPTY;
        }

        @Override
        public String getName() {
            return ResourceLocation.fromNamespaceAndPath("mhera", piece.material()).toString();
        }

        @Override
        public float getToughness() {
            return alloy() ? 2 : 0;
        }

        @Override
        public float getKnockbackResistance() {
            return 0;
        }
    }

    private static final class SuitItem extends ArmorItem implements ArmorEffects.Wearable {
        private final Piece piece;

        @Override
        public void initializeClient(Consumer<IClientItemExtensions> consumer) {
            consumer.accept(new NanoArmorExtensions());
        }

        @Override
        public String getArmorTexture(
                ItemStack stack, Entity wearer, EquipmentSlot slot, String type) {
            if (wearer == null || !wearer.level().isClientSide) return null;
            return NanoArmorExtensions.texture(wearer, stack, slot);
        }

        SuitItem(Piece piece) {
            super(
                    new SuitMaterial(piece),
                    armorType(piece.slot()),
                    ForgeContent.itemProperties(piece.path()).stacksTo(1));
            this.piece = piece;
        }

        @Override
        public Piece piece() {
            return piece;
        }

        @Override
        public boolean isBarVisible(ItemStack stack) {
            return piece.electric() == null
                    ? super.isBarVisible(stack)
                    : ForgeGear.stored(stack) > 0;
        }

        @Override
        public int getBarWidth(ItemStack stack) {
            return piece.electric() == null
                    ? super.getBarWidth(stack)
                    : (int) Math.round(13 * ForgeGear.stored(stack) / piece.electric().capacity);
        }

        @Override
        public int getBarColor(ItemStack stack) {
            return piece.electric() == null ? super.getBarColor(stack) : 0x58C7D5;
        }
    }
}
