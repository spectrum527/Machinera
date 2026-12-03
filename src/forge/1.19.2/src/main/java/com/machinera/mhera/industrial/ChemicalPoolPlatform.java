package com.machinera.mhera.industrial;

import com.machinera.mhera.content.ChemicalReactionRecipe;
import com.machinera.mhera.content.ChemicalReactionRecipes;
import com.machinera.mhera.forge.content.ForgeContent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Material;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Forge 1.19.2 registration, datapack loader, and host bridge for the Chemical Reaction Pool. */
public final class ChemicalPoolPlatform {
    private static final Logger LOG = LoggerFactory.getLogger(ChemicalPoolPlatform.class);

    private static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, "mhera");
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, "mhera");
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "mhera");
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, "mhera");

    private static final RegistryObject<ChemicalPoolBlock> POOL_BLOCK =
            BLOCKS.register(
                    "chemical_reaction_pool",
                    () ->
                            new ChemicalPoolBlock(
                                    Block.Properties.of(Material.METAL)
                                            .strength(2, 10)
                                            .sound(SoundType.METAL)
                                            .requiresCorrectToolForDrops()));

    private static final RegistryObject<BlockEntityType<ChemicalPoolNode>> TYPE =
            ENTITIES.register(
                    "chemical_reaction_pool",
                    () ->
                            BlockEntityType.Builder.of(ChemicalPoolNode::new, POOL_BLOCK.get())
                                    .build(null));

    private static final RegistryObject<MenuType<ChemicalPoolMenu>> MENU =
            MENUS.register(
                    "chemical_reaction_pool",
                    () -> IForgeMenuType.create(ChemicalPoolMenu::fromNetwork));

    private ChemicalPoolPlatform() {}

    /**
     * Registers the Chemical Reaction Pool block, 4 dedicated upgrades, BE, menu, and listeners.
     */
    public static void install(IEventBus modBus, IEventBus gameBus) {
        ITEMS.register(
                "chemical_reaction_pool",
                () ->
                        new BlockItem(
                                POOL_BLOCK.get(),
                                ForgeContent.itemProperties("chemical_reaction_pool")));
        for (String upgrade :
                List.of(
                        "fluid_tank_expansion_upgrade",
                        "item_tray_upgrade",
                        "rapid_reaction_upgrade",
                        "magnetic_stirring_upgrade")) {
            ITEMS.register(
                    upgrade, () -> new Item(ForgeContent.itemProperties(upgrade).stacksTo(1)));
        }
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        MENUS.register(modBus);
        gameBus.addListener(
                (AddReloadListenerEvent event) ->
                        event.addListener(
                                (ResourceManagerReloadListener)
                                        ChemicalPoolPlatform::reloadRecipes));
        gameBus.addListener(
                (ItemTooltipEvent event) ->
                        appendUpgradeTooltip(event.getItemStack(), event.getToolTip()));
    }

    private static void appendUpgradeTooltip(ItemStack stack, List<Component> tooltip) {
        if (stack.isEmpty()) return;
        String key =
                switch (WorkshopPlatform.itemId(stack)) {
                    case "mhera:fluid_tank_expansion_upgrade" ->
                            "tooltip.mhera.fluid_tank_expansion_upgrade";
                    case "mhera:item_tray_upgrade" -> "tooltip.mhera.item_tray_upgrade";
                    case "mhera:rapid_reaction_upgrade" -> "tooltip.mhera.rapid_reaction_upgrade";
                    case "mhera:magnetic_stirring_upgrade" ->
                            "tooltip.mhera.magnetic_stirring_upgrade";
                    default -> "";
                };
        if (!key.isEmpty()) {
            tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
        }
    }

    private static void reloadRecipes(ResourceManager manager) {
        var loaded = new ArrayList<ChemicalReactionRecipe>();
        var resources =
                manager.listResources("chemical_reaction", id -> id.getPath().endsWith(".json"));
        for (var entry : resources.entrySet()) {
            var loc = entry.getKey();
            String path = loc.getPath();
            String stem = path.substring(0, path.length() - ".json".length());
            String recipeId = loc.getNamespace() + ":" + stem;
            try (var stream = entry.getValue().open()) {
                String json = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                loaded.add(ChemicalReactionRecipes.parseJson(recipeId, json));
            } catch (IOException | IllegalArgumentException ex) {
                LOG.warn(
                        "Skipping invalid chemical reaction recipe {}: {}",
                        recipeId,
                        ex.getMessage());
            }
        }
        ChemicalReactionRecipes.applyDatapack(loaded);
    }

    /** Block entity type for the Chemical Reaction Pool. */
    public static BlockEntityType<ChemicalPoolNode> type() {
        return TYPE.get();
    }

    /** Menu type for the Chemical Reaction Pool. */
    public static MenuType<ChemicalPoolMenu> menuType() {
        return MENU.get();
    }

    static boolean canOpen(ChemicalPoolNode node, Player player) {
        var pos = node.getBlockPos();
        return player.level == node.getLevel()
                && !node.isRemoved()
                && node.getLevel().getBlockEntity(pos) == node
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }

    static void open(Player player, ChemicalPoolNode node) {
        if (player instanceof ServerPlayer server) {
            NetworkHooks.openScreen(
                    server,
                    node,
                    buffer -> {
                        buffer.writeBlockPos(node.getBlockPos());
                        buffer.writeUtf(node.routing.serialize(), 8192);
                    });
        }
    }

    static ChemicalPoolNode clientNode(Player player, BlockPos pos) {
        var level = player.level;
        return level != null && level.getBlockEntity(pos) instanceof ChemicalPoolNode node
                ? node
                : null;
    }

    static boolean interactFluid(
            ChemicalPoolNode node, Player player, InteractionHand hand, Direction side) {
        return node.interactWorldFluid(player, hand);
    }

    @SuppressWarnings("deprecation")
    static String fluidIdByRegistry(int registryId) {
        if (registryId <= 0) return "";
        var fluid = Registry.FLUID.byId(registryId);
        if (fluid == null) return "";
        var key = ForgeRegistries.FLUIDS.getKey(fluid);
        return key == null ? "" : key.toString();
    }

    static void announce(Player player, Component message) {
        player.displayClientMessage(message, true);
    }

    record FluidAdapter(ChemicalPoolFluidPort access) implements IFluidHandler {
        @Override
        public int getTanks() {
            return access.size();
        }

        @Override
        public FluidStack getFluidInTank(int slot) {
            var tank = access.tank(slot);
            return tank == null || tank.amount <= 0
                    ? FluidStack.EMPTY
                    : WorkshopPlatform.fluid(tank.id, tank.amount);
        }

        @Override
        public int getTankCapacity(int slot) {
            var tank = access.tank(slot);
            return tank == null ? 0 : tank.capacity;
        }

        @Override
        public boolean isFluidValid(int slot, FluidStack stack) {
            return !stack.isEmpty()
                    && !stack.hasTag()
                    && access.canInsert(slot, WorkshopPlatform.fluidId(stack));
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || resource.hasTag()) return 0;
            return access.insertAny(
                    WorkshopPlatform.fluidId(resource), resource.getAmount(), action.simulate());
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || resource.hasTag()) return FluidStack.EMPTY;
            String id = WorkshopPlatform.fluidId(resource);
            int taken = access.extractFluid(id, resource.getAmount(), action.simulate());
            return taken <= 0 ? FluidStack.EMPTY : WorkshopPlatform.fluid(id, taken);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            var liquid = access.extractAny(maxDrain, action.simulate());
            return liquid.amount() <= 0
                    ? FluidStack.EMPTY
                    : WorkshopPlatform.fluid(liquid.id(), liquid.amount());
        }
    }
}
