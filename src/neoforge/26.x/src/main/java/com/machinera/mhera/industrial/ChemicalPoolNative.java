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
import net.minecraft.resources.Identifier;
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
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** NeoForge 26.x capabilities and datapack reload bindings for the Chemical Reaction Pool. */
final class ChemicalPoolNative {
    private static final Logger LOG = LoggerFactory.getLogger(ChemicalPoolNative.class);

    private ChemicalPoolNative() {}

    static DeferredBlock<ChemicalPoolBlock> block(DeferredRegister.Blocks blocks) {
        return blocks.registerBlock(
                "chemical_reaction_pool", ChemicalPoolBlock::new, WorkshopPlatform::properties);
    }

    static DeferredBlock<ChemicalPoolBlock> heatedBlock(DeferredRegister.Blocks blocks) {
        return blocks.registerBlock(
                "heated_chemical_reaction_pool",
                props -> new ChemicalPoolBlock(props, true),
                WorkshopPlatform::properties);
    }

    static BlockEntityType<ChemicalPoolNode> type(Block[] blocks) {
        return new BlockEntityType<>(ChemicalPoolNode::new, blocks);
    }

    static void capabilities(IEventBus modBus) {
        modBus.addListener(
                RegisterCapabilitiesEvent.class,
                event -> {
                    event.registerBlockEntity(
                            Capabilities.Energy.BLOCK,
                            ChemicalPoolPlatform.type(),
                            MachinePorts::energy);
                    event.registerBlockEntity(
                            Capabilities.Item.BLOCK,
                            ChemicalPoolPlatform.type(),
                            (node, side) ->
                                    MachineAccess.connects(node, side)
                                            ? MachinePorts.item(
                                                    node,
                                                    side,
                                                    new ProcessingItemPort(node.inventory, side))
                                            : null);
                    event.registerBlockEntity(
                            Capabilities.Fluid.BLOCK,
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
                AddServerReloadListenersEvent.class,
                event ->
                        event.addListener(
                                Identifier.fromNamespaceAndPath("mhera", "chemical_reaction"),
                                (ResourceManagerReloadListener) ChemicalPoolNative::reloadRecipes));
        gameBus.addListener(
                net.neoforged.neoforge.event.ModifyRecipeJsonsEvent.class,
                ChemicalPoolNative::bindOreCooking);
        gameBus.addListener(
                TagsUpdatedEvent.class,
                event -> MheraRecipeLoader.reapplyFilter(livePresenceFilter()));
    }

    private static void bindOreCooking(net.neoforged.neoforge.event.ModifyRecipeJsonsEvent event) {
        var lookup = event.lookupOrThrow(Registries.ITEM).getter();
        var recipes = event.getRecipeJsons();
        recipes.keySet()
                .removeIf(
                        key ->
                                key.getNamespace().equals("mhera")
                                        && (key.getPath().startsWith("ore_compat/")
                                                || key.getPath()
                                                        .startsWith("blasting/ore_compat/")));
        var order = java.util.List.of("mekanism", "thermal", "create");
        for (var metal : com.machinera.mhera.content.CompatMaterialVisibility.METALS) {
            var result =
                    java.util.stream.Stream.of("c", "forge")
                            .flatMap(
                                    namespace ->
                                            lookup
                                                    .get(
                                                            TagKey.create(
                                                                    Registries.ITEM,
                                                                    Identifier.fromNamespaceAndPath(
                                                                            namespace,
                                                                            "ingots/" + metal)))
                                                    .stream())
                            .flatMap(set -> set.stream())
                            .map(holder -> BuiltInRegistries.ITEM.getKey(holder.value()))
                            .filter(
                                    id ->
                                            id != null
                                                    && !id.getNamespace().equals("mhera")
                                                    && !id.toString().equals("minecraft:air"))
                            .min(
                                    java.util.Comparator.<Identifier>comparingInt(
                                                    id -> {
                                                        int rank = order.indexOf(id.getNamespace());
                                                        return rank < 0 ? order.size() : rank;
                                                    })
                                            .thenComparing(Identifier::toString))
                            .orElse(null);
            if (result == null) continue;
            for (var input :
                    java.util.List.of("crushed_" + metal, "purified_" + metal, metal + "_dust")) {
                for (boolean blast : new boolean[] {false, true}) {
                    var json = new com.google.gson.JsonObject();
                    json.addProperty("type", blast ? "minecraft:blasting" : "minecraft:smelting");
                    json.addProperty("ingredient", "mhera:" + input);
                    var output = new com.google.gson.JsonObject();
                    output.addProperty("id", result.toString());
                    json.add("result", output);
                    json.addProperty("experience", 0f);
                    json.addProperty("cookingtime", blast ? 100 : 200);
                    recipes.put(
                            Identifier.fromNamespaceAndPath(
                                    "mhera", (blast ? "blasting/" : "") + "ore_compat/" + input),
                            json);
                }
            }
        }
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
                var key = itemId == null ? null : Identifier.tryParse(itemId);
                if (key == null) return false;
                var item = BuiltInRegistries.ITEM.getOptional(key).orElse(null);
                return item != null && item != Items.AIR;
            }

            @Override
            public boolean fluidExists(String fluidId) {
                var key = fluidId == null ? null : Identifier.tryParse(fluidId);
                if (key == null) return false;
                var fluid = BuiltInRegistries.FLUID.getOptional(key).orElse(null);
                return fluid != null && fluid != Fluids.EMPTY;
            }

            @Override
            public java.util.List<String> itemTagMembers(String tagName) {
                var loc = Identifier.tryParse(tagName);
                if (loc == null) return java.util.List.of();
                return BuiltInRegistries.ITEM.get(TagKey.create(Registries.ITEM, loc)).stream()
                        .flatMap(set -> set.stream())
                        .map(holder -> BuiltInRegistries.ITEM.getKey(holder.value()).toString())
                        .toList();
            }

            @Override
            public boolean itemTagHasEntries(String tagName) {
                if (tagName == null || tagName.isBlank()) return false;
                boolean bound =
                        BuiltInRegistries.ITEM
                                .get(ItemTags.LOGS)
                                .map(set -> set.size() > 0)
                                .orElse(false);
                if (!bound) return true;
                return ProcessingMachine.matchesTagAlias(
                        tagName,
                        candidate -> {
                            var loc = Identifier.tryParse(candidate);
                            if (loc == null) return false;
                            return BuiltInRegistries.ITEM
                                    .get(TagKey.create(Registries.ITEM, loc))
                                    .map(set -> set.size() > 0)
                                    .orElse(false);
                        });
            }

            @Override
            public boolean fluidTagHasEntries(String tagName) {
                if (tagName == null || tagName.isBlank()) return false;
                boolean bound =
                        BuiltInRegistries.FLUID
                                .get(FluidTags.WATER)
                                .map(set -> set.size() > 0)
                                .orElse(false);
                if (!bound) return true;
                return ProcessingMachine.matchesTagAlias(
                        tagName,
                        candidate -> {
                            var loc = Identifier.tryParse(candidate);
                            if (loc == null) return false;
                            return BuiltInRegistries.FLUID
                                    .get(TagKey.create(Registries.FLUID, loc))
                                    .map(set -> set.size() > 0)
                                    .orElse(false);
                        });
            }
        };
    }

    private record FluidAdapter(ChemicalPoolFluidPort access)
            implements ResourceHandler<FluidResource> {
        @Override
        public int size() {
            return access.size();
        }

        @Override
        public FluidResource getResource(int slot) {
            var tank = access.tank(slot);
            return tank == null || tank.amount <= 0
                    ? FluidResource.EMPTY
                    : FluidResource.of(WorkshopPlatform.fluid(tank.id, tank.amount));
        }

        @Override
        public long getAmountAsLong(int slot) {
            var tank = access.tank(slot);
            return tank == null ? 0 : tank.amount;
        }

        @Override
        public long getCapacityAsLong(int slot, FluidResource resource) {
            var tank = access.tank(slot);
            return tank == null ? 0 : tank.capacity;
        }

        @Override
        public boolean isValid(int slot, FluidResource resource) {
            return !resource.isEmpty()
                    && resource.getComponentsPatch().isEmpty()
                    && access.canInsert(slot, WorkshopPlatform.fluidId(resource.toStack(1)));
        }

        @Override
        public int insert(
                int slot, FluidResource resource, int amount, TransactionContext transaction) {
            if (!isValid(slot, resource) || amount <= 0) return 0;
            String id = WorkshopPlatform.fluidId(resource.toStack(1));
            int accepted = access.insert(slot, id, amount, true);
            if (accepted > 0) {
                access.node().fluidJournal.updateSnapshots(transaction);
                return access.insert(slot, id, accepted, false);
            }
            return 0;
        }

        @Override
        public int extract(
                int slot, FluidResource resource, int amount, TransactionContext transaction) {
            if (resource.isEmpty()
                    || !access.isOutputSlot(slot)
                    || !resource.equals(getResource(slot))) {
                return 0;
            }
            String id = WorkshopPlatform.fluidId(resource.toStack(1));
            int taken = access.extract(slot, id, amount, true);
            if (taken > 0) {
                access.node().fluidJournal.updateSnapshots(transaction);
                return access.extract(slot, id, taken, false);
            }
            return 0;
        }
    }
}
