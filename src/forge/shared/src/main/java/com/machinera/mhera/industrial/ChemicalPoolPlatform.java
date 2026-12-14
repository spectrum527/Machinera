package com.machinera.mhera.industrial;

import com.machinera.mhera.content.MheraDataRecipes;
import com.machinera.mhera.content.ProcessingMachine;
import com.machinera.mhera.content.RecipePresenceFilter;
import com.machinera.mhera.forge.ForgeVersion;
import com.machinera.mhera.forge.content.ForgeContent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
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
                                    ForgeVersion.metalProperties()
                                            .strength(2, 10)
                                            .sound(SoundType.METAL)
                                            .requiresCorrectToolForDrops(),
                                    false));

    private static final RegistryObject<ChemicalPoolBlock> HEATED_POOL_BLOCK =
            BLOCKS.register(
                    "heated_chemical_reaction_pool",
                    () ->
                            new ChemicalPoolBlock(
                                    ForgeVersion.metalProperties()
                                            .strength(2.5F, 12)
                                            .sound(SoundType.METAL)
                                            .requiresCorrectToolForDrops(),
                                    true));

    private static final RegistryObject<BlockEntityType<ChemicalPoolNode>> TYPE =
            ENTITIES.register(
                    "chemical_reaction_pool",
                    () ->
                            BlockEntityType.Builder.of(
                                            ChemicalPoolNode::new,
                                            POOL_BLOCK.get(),
                                            HEATED_POOL_BLOCK.get())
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
        ITEMS.register(
                "heated_chemical_reaction_pool",
                () ->
                        new BlockItem(
                                HEATED_POOL_BLOCK.get(),
                                ForgeContent.itemProperties("heated_chemical_reaction_pool")));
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
        modBus.addListener(
                (FMLCommonSetupEvent event) ->
                        event.enqueueWork(ChemicalPoolPlatform::preloadBundledRecipes));
        gameBus.addListener(
                (AddReloadListenerEvent event) -> {
                    OreSmelting.prepare(event.getServerResources().getRecipeManager());
                    event.addListener(
                            (ResourceManagerReloadListener) ChemicalPoolPlatform::reloadRecipes);
                });
        gameBus.addListener(
                (TagsUpdatedEvent event) -> {
                    MheraRecipeLoader.reapplyFilter(livePresenceFilter());
                    if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD)
                        OreSmelting.bind();
                });
    }

    private static void preloadBundledRecipes() {
        var chemicalJson = scanLoadedModFolder("chemical_reaction");
        var byCategory = new LinkedHashMap<String, Map<String, String>>();
        for (String category : MheraDataRecipes.ALL_CATEGORIES) {
            byCategory.put(category, scanLoadedModFolder("mhera_recipes/" + category));
        }
        var bundle = MheraRecipeLoader.parseBundle(chemicalJson, byCategory);
        MheraRecipeLoader.applyBundle(bundle, livePresenceFilter());
    }

    private static Map<String, String> scanLoadedModFolder(String folder) {
        var out = new LinkedHashMap<String, String>();
        Set<String> seen = new LinkedHashSet<>();
        for (var modFileInfo : ModList.get().getModFiles()) {
            var modFile = modFileInfo.getFile();
            try {
                Path dataRoot = modFile.findResource("data");
                if (dataRoot != null && Files.isDirectory(dataRoot)) {
                    MheraRecipeLoader.scanDataRootPath(dataRoot, folder, seen, out::put);
                }
            } catch (Exception ignored) {
            }
            try {
                Path filePath = modFile.getFilePath();
                if (filePath != null && Files.isRegularFile(filePath)) {
                    MheraRecipeLoader.scanZipData(filePath, folder, seen, out::put);
                } else if (filePath != null && Files.isDirectory(filePath)) {
                    Path dataDir = filePath.resolve("data");
                    if (Files.isDirectory(dataDir)) {
                        MheraRecipeLoader.scanDataRootPath(dataDir, folder, seen, out::put);
                    }
                }
            } catch (Exception ignored) {
            }
        }
        ClassLoader cl = ChemicalPoolPlatform.class.getClassLoader();
        if (cl != null) {
            Set<String> namespaces = new LinkedHashSet<>();
            namespaces.add("mhera");
            for (var modInfo : ModList.get().getMods()) {
                namespaces.add(modInfo.getModId());
            }
            for (String ns : namespaces) {
                MheraRecipeLoader.scanClasspathFolder(cl, ns, folder, seen, out::put);
            }
        }
        return out;
    }

    private static void reloadRecipes(ResourceManager manager) {
        var chemicalJson = readManagerFolder(manager, "chemical_reaction");
        var byCategory = new LinkedHashMap<String, Map<String, String>>();
        for (String category : MheraDataRecipes.ALL_CATEGORIES) {
            byCategory.put(category, readManagerFolder(manager, "mhera_recipes/" + category));
        }
        var bundle = MheraRecipeLoader.parseBundle(chemicalJson, byCategory);
        MheraRecipeLoader.applyBundle(bundle, livePresenceFilter());
    }

    private static Map<String, String> readManagerFolder(ResourceManager manager, String folder) {
        var out = new LinkedHashMap<String, String>();
        var resources = manager.listResources(folder, id -> id.getPath().endsWith(".json"));
        for (var entry : resources.entrySet()) {
            var loc = entry.getKey();
            String path = loc.getPath();
            String stem = path.substring(0, path.length() - ".json".length());
            String recipeId = loc.getNamespace() + ":" + stem;
            try (var stream = entry.getValue().open()) {
                out.put(recipeId, new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException ex) {
                LOG.warn("Skipping unreadable data recipe {}: {}", recipeId, ex.getMessage());
            }
        }
        return out;
    }

    private static RecipePresenceFilter livePresenceFilter() {
        return new RecipePresenceFilter() {
            @Override
            public boolean isModLoaded(String modId) {
                return modId != null && !modId.isBlank() && ModList.get().isLoaded(modId.trim());
            }

            @Override
            public boolean itemExists(String itemId) {
                var key = itemId == null ? null : ResourceLocation.tryParse(itemId);
                if (key == null || !ForgeRegistries.ITEMS.containsKey(key)) return false;
                var item = ForgeRegistries.ITEMS.getValue(key);
                return item != null && item != Items.AIR;
            }

            @Override
            public boolean fluidExists(String fluidId) {
                var key = fluidId == null ? null : ResourceLocation.tryParse(fluidId);
                if (key == null || !ForgeRegistries.FLUIDS.containsKey(key)) return false;
                var fluid = ForgeRegistries.FLUIDS.getValue(key);
                return fluid != null && fluid != Fluids.EMPTY;
            }

            @Override
            public String preferredItemTagNamespace() {
                return "forge";
            }

            @Override
            public java.util.List<String> itemTagMembers(String tagName) {
                var tags = ForgeRegistries.ITEMS.tags();
                var loc = ResourceLocation.tryParse(tagName);
                if (tags == null || loc == null) return java.util.List.of();
                var key = ForgeVersion.itemTag(loc);
                if (!tags.isKnownTagName(key)) return java.util.List.of();
                return tags.getTag(key).stream()
                        .map(ForgeRegistries.ITEMS::getKey)
                        .filter(java.util.Objects::nonNull)
                        .map(Object::toString)
                        .toList();
            }

            @Override
            public boolean itemTagHasEntries(String tagName) {
                if (tagName == null || tagName.isBlank()) return false;
                var tags = ForgeRegistries.ITEMS.tags();
                if (tags == null) return true;
                var sentinel =
                        ForgeVersion.itemTag(
                                ResourceLocation.fromNamespaceAndPath("minecraft", "logs"));
                if (!tags.isKnownTagName(sentinel) || tags.getTag(sentinel).isEmpty()) {
                    return true;
                }
                return ProcessingMachine.matchesTagAlias(
                        tagName,
                        candidate -> {
                            var loc = ResourceLocation.tryParse(candidate);
                            if (loc == null) return false;
                            var tk = ForgeVersion.itemTag(loc);
                            return tags.isKnownTagName(tk) && !tags.getTag(tk).isEmpty();
                        });
            }

            @Override
            public boolean fluidTagHasEntries(String tagName) {
                if (tagName == null || tagName.isBlank()) return false;
                var tags = ForgeRegistries.FLUIDS.tags();
                if (tags == null) return true;
                var sentinel =
                        ForgeVersion.fluidTag(
                                ResourceLocation.fromNamespaceAndPath("minecraft", "water"));
                if (!tags.isKnownTagName(sentinel) || tags.getTag(sentinel).isEmpty()) {
                    return true;
                }
                return ProcessingMachine.matchesTagAlias(
                        tagName,
                        candidate -> {
                            var loc = ResourceLocation.tryParse(candidate);
                            if (loc == null) return false;
                            var tk = ForgeVersion.fluidTag(loc);
                            return tags.isKnownTagName(tk) && !tags.getTag(tk).isEmpty();
                        });
            }
        };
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
        return ForgeVersion.level(player) == node.getLevel()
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
        var level = ForgeVersion.level(player);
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
        var fluid = ForgeVersion.fluidByNumericId(registryId);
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
