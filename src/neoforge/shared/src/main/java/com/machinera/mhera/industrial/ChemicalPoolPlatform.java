package com.machinera.mhera.industrial;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.network.IContainerFactory;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** NeoForge shared registration and host bridge for the Chemical Reaction Pool and its upgrades. */
public final class ChemicalPoolPlatform {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("mhera");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("mhera");
    private static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "mhera");
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, "mhera");

    private static final DeferredBlock<ChemicalPoolBlock> POOL_BLOCK =
            ChemicalPoolNative.block(BLOCKS);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChemicalPoolNode>>
            TYPE =
                    TYPES.register(
                            "chemical_reaction_pool",
                            () -> ChemicalPoolNative.type(new Block[] {POOL_BLOCK.get()}));
    private static final DeferredHolder<MenuType<?>, MenuType<ChemicalPoolMenu>> MENU =
            MENUS.register(
                    "chemical_reaction_pool",
                    () ->
                            new MenuType<>(
                                    (IContainerFactory<ChemicalPoolMenu>)
                                            ChemicalPoolMenu::fromNetwork,
                                    FeatureFlags.DEFAULT_FLAGS));

    private ChemicalPoolPlatform() {}

    /**
     * Registers the Chemical Reaction Pool block, 4 dedicated upgrades, BE, menu, and listeners.
     */
    public static void install(IEventBus modBus, IEventBus gameBus) {
        ITEMS.registerSimpleBlockItem(POOL_BLOCK);
        for (String upgrade :
                List.of(
                        "fluid_tank_expansion_upgrade",
                        "item_tray_upgrade",
                        "rapid_reaction_upgrade",
                        "magnetic_stirring_upgrade")) {
            WorkshopNative.unstackable(ITEMS, upgrade);
        }
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TYPES.register(modBus);
        MENUS.register(modBus);
        ChemicalPoolNative.capabilities(modBus);
        ChemicalPoolNative.installDatapackLoader(gameBus);
        gameBus.addListener(
                ItemTooltipEvent.class,
                event -> appendUpgradeTooltip(event.getItemStack(), event.getToolTip()));
    }

    static void appendUpgradeTooltip(ItemStack stack, List<Component> tooltip) {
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
        return player.level() == node.getLevel()
                && !node.isRemoved()
                && node.getLevel().getBlockEntity(pos) == node
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }

    static void open(Player player, ChemicalPoolNode node) {
        if (player instanceof ServerPlayer server) {
            server.openMenu(
                    node,
                    buffer -> {
                        buffer.writeBlockPos(node.getBlockPos());
                        buffer.writeUtf(node.routing.serialize(), 8192);
                    });
        }
    }

    static ChemicalPoolNode clientNode(Player player, BlockPos pos) {
        var level = player.level();
        return level != null && level.getBlockEntity(pos) instanceof ChemicalPoolNode node
                ? node
                : null;
    }

    static boolean interactFluid(
            ChemicalPoolNode node, Player player, InteractionHand hand, Direction side) {
        return node.interactWorldFluid(player, hand);
    }

    static String fluidIdByRegistry(int registryId) {
        if (registryId <= 0) return "";
        var fluid = BuiltInRegistries.FLUID.byId(registryId);
        return fluid == null ? "" : BuiltInRegistries.FLUID.getKey(fluid).toString();
    }

    static void announce(Player player, Component message) {
        WorkshopNative.announce(player, message);
    }
}
