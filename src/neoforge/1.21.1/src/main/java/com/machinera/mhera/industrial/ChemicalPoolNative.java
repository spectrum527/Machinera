package com.machinera.mhera.industrial;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.access.MachinePorts;
import com.machinera.mhera.access.ProcessingItemPort;
import com.machinera.mhera.content.MheraDataRecipes;
import com.machinera.mhera.content.ProcessingMachine;
import com.machinera.mhera.content.RecipePresenceFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** NeoForge 1.21.1 capabilities and datapack reload bindings for the Chemical Reaction Pool. */
final class ChemicalPoolNative {
    private static final Logger LOG = LoggerFactory.getLogger(ChemicalPoolNative.class);

    private ChemicalPoolNative() {}

    static DeferredBlock<ChemicalPoolBlock> block(DeferredRegister.Blocks blocks) {
        return blocks.registerBlock(
                "chemical_reaction_pool", ChemicalPoolBlock::new, WorkshopPlatform.properties());
    }

    static DeferredBlock<ChemicalPoolBlock> heatedBlock(DeferredRegister.Blocks blocks) {
        return blocks.registerBlock(
                "heated_chemical_reaction_pool",
                props -> new ChemicalPoolBlock(props, true),
                WorkshopPlatform.properties());
    }

    static BlockEntityType<ChemicalPoolNode> type(Block[] blocks) {
        return BlockEntityType.Builder.of(ChemicalPoolNode::new, blocks).build(null);
    }

    static void capabilities(IEventBus modBus) {
        modBus.addListener(
                RegisterCapabilitiesEvent.class,
                event -> {
                    event.registerBlockEntity(
                            Capabilities.EnergyStorage.BLOCK,
                            ChemicalPoolPlatform.type(),
                            MachinePorts::energy);
                    event.registerBlockEntity(
                            Capabilities.ItemHandler.BLOCK,
                            ChemicalPoolPlatform.type(),
                            (node, side) ->
                                    MachineAccess.connects(node, side)
                                            ? MachinePorts.item(
                                                    node,
                                                    side,
                                                    new ProcessingItemPort(node.inventory, side))
                                            : null);
                    event.registerBlockEntity(
                            Capabilities.FluidHandler.BLOCK,
                            ChemicalPoolPlatform.type(),
                            (node, side) -> {
                                var access = new ChemicalPoolFluidPort(node, side);
                                return access.size() > 0 && MachineAccess.connects(node, side)
                                        ? MachinePorts.fluid(node, side, new FluidAdapter(access))
                                        : null;
                            });
                });
    }

    static void installDataLoaders(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener(
                FMLCommonSetupEvent.class,
                event -> event.enqueueWork(ChemicalPoolNative::preloadBundledRecipes));
        gameBus.addListener(
                AddReloadListenerEvent.class,
                event -> {
                    OreSmelting.prepare(event.getServerResources().getRecipeManager());
                    event.addListener(
                            (ResourceManagerReloadListener) ChemicalPoolNative::reloadRecipes);
                });
        gameBus.addListener(
                TagsUpdatedEvent.class,
                event -> {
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
        ClassLoader cl = ChemicalPoolNative.class.getClassLoader();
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
                if (key == null) return false;
                var item = BuiltInRegistries.ITEM.getOptional(key).orElse(null);
                return item != null && item != Items.AIR;
            }

            @Override
            public boolean fluidExists(String fluidId) {
                var key = fluidId == null ? null : ResourceLocation.tryParse(fluidId);
                if (key == null) return false;
                var fluid = BuiltInRegistries.FLUID.getOptional(key).orElse(null);
                return fluid != null && fluid != Fluids.EMPTY;
            }

            @Override
            public java.util.List<String> itemTagMembers(String tagName) {
                var loc = ResourceLocation.tryParse(tagName);
                if (loc == null) return java.util.List.of();
                return BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, loc)).stream()
                        .flatMap(set -> set.stream())
                        .map(holder -> BuiltInRegistries.ITEM.getKey(holder.value()).toString())
                        .toList();
            }

            @Override
            public boolean itemTagHasEntries(String tagName) {
                if (tagName == null || tagName.isBlank()) return false;
                boolean bound =
                        BuiltInRegistries.ITEM
                                .getTag(ItemTags.LOGS)
                                .map(set -> set.size() > 0)
                                .orElse(false);
                if (!bound) return true;
                return ProcessingMachine.matchesTagAlias(
                        tagName,
                        candidate -> {
                            var loc = ResourceLocation.tryParse(candidate);
                            if (loc == null) return false;
                            return BuiltInRegistries.ITEM
                                    .getTag(TagKey.create(Registries.ITEM, loc))
                                    .map(set -> set.size() > 0)
                                    .orElse(false);
                        });
            }

            @Override
            public boolean fluidTagHasEntries(String tagName) {
                if (tagName == null || tagName.isBlank()) return false;
                boolean bound =
                        BuiltInRegistries.FLUID
                                .getTag(FluidTags.WATER)
                                .map(set -> set.size() > 0)
                                .orElse(false);
                if (!bound) return true;
                return ProcessingMachine.matchesTagAlias(
                        tagName,
                        candidate -> {
                            var loc = ResourceLocation.tryParse(candidate);
                            if (loc == null) return false;
                            return BuiltInRegistries.FLUID
                                    .getTag(TagKey.create(Registries.FLUID, loc))
                                    .map(set -> set.size() > 0)
                                    .orElse(false);
                        });
            }
        };
    }

    private record FluidAdapter(ChemicalPoolFluidPort access) implements IFluidHandler {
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
                    && stack.getComponentsPatch().isEmpty()
                    && access.canInsert(slot, WorkshopPlatform.fluidId(stack));
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !resource.getComponentsPatch().isEmpty()) return 0;
            return access.insertAny(
                    WorkshopPlatform.fluidId(resource), resource.getAmount(), action.simulate());
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !resource.getComponentsPatch().isEmpty()) {
                return FluidStack.EMPTY;
            }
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
