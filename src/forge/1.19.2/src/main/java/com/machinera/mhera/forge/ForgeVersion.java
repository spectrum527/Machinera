package com.machinera.mhera.forge;

import com.machinera.mhera.client.armor3d.NanoArmorExtensions;
import com.machinera.mhera.equipment.ArmorEffects;
import com.machinera.mhera.equipment.ArmorEffects.Piece;
import com.machinera.mhera.forge.content.ForgeContent;
import com.machinera.mhera.forge.equipment.ForgeGear;
import com.mojang.math.Vector3f;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Forge 1.19.2 adapter isolating Minecraft 1.19.2 vs 1.20.1 API differences for shared code. */
public final class ForgeVersion {
    private static final ResourceKey<ConfiguredFeature<?, ?>> RUBBER_TREE =
            ResourceKey.create(
                    Registry.CONFIGURED_FEATURE_REGISTRY,
                    ResourceLocation.fromNamespaceAndPath("mhera", "rubber_tree"));

    private static final ArmorMaterial BRONZE_ARMOR =
            new ArmorMaterial() {
                @Override
                public int getDurabilityForSlot(EquipmentSlot slot) {
                    return switch (slot) {
                        case FEET -> 195;
                        case LEGS -> 225;
                        case CHEST -> 240;
                        case HEAD -> 165;
                        default -> 0;
                    };
                }

                @Override
                public int getDefenseForSlot(EquipmentSlot slot) {
                    return switch (slot) {
                        case FEET, HEAD -> 2;
                        case LEGS -> 5;
                        case CHEST -> 6;
                        default -> 0;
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
        player.hurt(DamageSource.FLY_INTO_WALL, damage);
    }

    public static Level level(Entity entity) {
        return entity.level;
    }

    public static boolean onGround(Entity entity) {
        return entity.isOnGround();
    }

    public static ServerLevel serverLevel(ServerPlayer player) {
        return player.getLevel();
    }

    public static BlockBehaviour.Properties metalProperties() {
        return BlockBehaviour.Properties.of(Material.METAL);
    }

    public static BlockBehaviour.Properties woodProperties() {
        return BlockBehaviour.Properties.of(Material.WOOD);
    }

    public static BlockBehaviour.Properties liquidProperties() {
        return BlockBehaviour.Properties.of(Material.WATER);
    }

    public static TagKey<Item> itemTag(ResourceLocation id) {
        return TagKey.create(Registry.ITEM_REGISTRY, id);
    }

    public static TagKey<Block> blockTag(ResourceLocation id) {
        return TagKey.create(Registry.BLOCK_REGISTRY, id);
    }

    public static TagKey<Fluid> fluidTag(ResourceLocation id) {
        return TagKey.create(Registry.FLUID_REGISTRY, id);
    }

    public static int itemNumericId(Item item) {
        return Registry.ITEM.getId(item);
    }

    public static Item itemByNumericId(int id) {
        return Registry.ITEM.byId(id);
    }

    public static int fluidNumericId(Fluid fluid) {
        return Registry.FLUID.getId(fluid);
    }

    public static Fluid fluidByNumericId(int id) {
        return Registry.FLUID.byId(id);
    }

    public static SoundEvent soundEvent(ResourceLocation id) {
        return new SoundEvent(id);
    }

    public static void commandSuccess(
            CommandSourceStack source, Component message, boolean allowLogging) {
        source.sendSuccess(message, allowLogging);
    }

    public static void explodeBlock(
            ServerLevel level, Entity source, double x, double y, double z, float power) {
        level.explode(source, x, y, z, power, Explosion.BlockInteraction.DESTROY);
    }

    public static void explodeTnt(
            ServerLevel level, Entity source, double x, double y, double z, float power) {
        level.explode(source, x, y, z, power, Explosion.BlockInteraction.DESTROY);
    }

    public static <C extends Container> ItemStack assemble(
            Recipe<C> recipe, C container, Level level) {
        return recipe.assemble(container);
    }

    public static void scrapRewards(
            ServerLevel level, ResourceLocation tableKey, Consumer<ItemStack> reward) {
        var context = new LootContext.Builder(level).create(LootContextParamSets.EMPTY);
        level.getServer().getLootTables().get(tableKey).getRandomItems(context, reward);
    }

    public static DamageSource magicDamage(LivingEntity target) {
        return DamageSource.MAGIC;
    }

    public static DamageSource inFireDamage(LivingEntity target) {
        return DamageSource.IN_FIRE;
    }

    public static DamageSource arrowDamage(AbstractArrow arrow, Entity owner) {
        return DamageSource.arrow(arrow, owner);
    }

    public static DamageSource attackDamage(LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player) {
            return DamageSource.playerAttack(player);
        }
        if (attacker != null) {
            return DamageSource.mobAttack(attacker);
        }
        return DamageSource.GENERIC;
    }

    public static boolean isHazmatProtected(DamageSource source) {
        return source.isFire()
                || source == DamageSource.HOT_FLOOR
                || source == DamageSource.LIGHTNING_BOLT
                || source.getMsgId().equals("electricity");
    }

    public static boolean isVoidKill(DamageSource source) {
        return source == DamageSource.OUT_OF_WORLD;
    }

    public static DustParticleOptions dustParticle(float r, float g, float b, float scale) {
        return new DustParticleOptions(new Vector3f(r, g, b), scale);
    }

    public static SaplingBlock rubberSapling() {
        return new SaplingBlock(
                new AbstractTreeGrower() {
                    @Override
                    protected Holder<? extends ConfiguredFeature<?, ?>> getConfiguredFeature(
                            ServerLevel level,
                            ChunkGenerator generator,
                            BlockPos pos,
                            BlockState state,
                            RandomSource random,
                            boolean flowers) {
                        return level.registryAccess()
                                .registryOrThrow(Registry.CONFIGURED_FEATURE_REGISTRY)
                                .getHolder(RUBBER_TREE)
                                .orElse(null);
                    }

                    @Override
                    protected Holder<? extends ConfiguredFeature<?, ?>> getConfiguredFeature(
                            RandomSource random, boolean flowers) {
                        return null;
                    }
                },
                Block.Properties.copy(Blocks.OAK_SAPLING));
    }

    public static Item bronzeArmor(EquipmentSlot slot, Item.Properties properties) {
        return new ArmorItem(BRONZE_ARMOR, slot, properties);
    }

    public static ArmorItem suitArmor(Piece piece) {
        return new SuitItem(piece);
    }

    /** Client-only 1.19.2 rendering helpers (loaded only on Dist.CLIENT). */
    public static final class Client {
        /** Adapts the active HUD draw context to the shared flight display. */
        public static void jetpackHud(net.minecraftforge.client.event.RenderGuiEvent.Post event) {
            if (net.minecraft.client.Minecraft.getInstance().options.hideGui) return;
            com.machinera.mhera.equipment.JetpackClient.draw(
                    com.machinera.mhera.gui.PanelGraphics.at(
                            event.getPoseStack(),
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
                                ResourceLocation, net.minecraft.client.model.BoatModel>
                        getModelWithLocation(Boat boat) {
                    return com.mojang.datafixers.util.Pair.of(
                            texture, super.getModelWithLocation(boat).getSecond());
                }
            };
        }
    }

    /** Base item supporting Forge 1.19.2 creative tab item expansion alongside 1.20.1 tabs. */
    public abstract static class CreativeItem extends Item {
        protected CreativeItem(Properties properties) {
            super(properties);
        }

        @Override
        public void fillItemCategory(CreativeModeTab tab, NonNullList<ItemStack> output) {
            var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(this);
            if (allowedIn(tab)
                    && id != null
                    && com.machinera.mhera.content.CompatMaterialVisibility.current()
                            .visible(id.toString())) {
                ForgeGear.addCreativeStacks(this, output);
            }
        }
    }

    /** Base machine block adapting 1.19.2 {@link LootContext.Builder} drops. */
    public abstract static class MachineBlockBase extends BaseEntityBlock {
        protected MachineBlockBase(Properties properties) {
            super(properties);
        }

        @Override
        public List<ItemStack> getDrops(BlockState state, LootContext.Builder builder) {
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

    /** Base block adapting 1.19.2 {@link LootContext.Builder} drops. */
    public abstract static class DropBlockBase extends Block {
        protected DropBlockBase(Properties properties) {
            super(properties);
        }

        @Override
        public List<ItemStack> getDrops(BlockState state, LootContext.Builder builder) {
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
        public int getDurabilityForSlot(EquipmentSlot slot) {
            return piece.durability();
        }

        @Override
        public int getDefenseForSlot(EquipmentSlot slot) {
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
            if (wearer == null || !wearer.level.isClientSide) return null;
            return NanoArmorExtensions.texture(wearer, stack, slot);
        }

        SuitItem(Piece piece) {
            super(
                    new SuitMaterial(piece),
                    piece.slot(),
                    ForgeContent.itemProperties(piece.path()).stacksTo(1));
            this.piece = piece;
        }

        @Override
        public void fillItemCategory(CreativeModeTab tab, NonNullList<ItemStack> output) {
            if (allowedIn(tab)) ForgeGear.addCreativeStacks(this, output);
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
