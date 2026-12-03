package com.machinera.mhera.industrial;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.access.MachinePorts;
import com.machinera.mhera.access.ProcessingItemPort;
import com.machinera.mhera.content.ChemicalReactionRecipe;
import com.machinera.mhera.content.ChemicalReactionRecipes;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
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

    static BlockEntityType<ChemicalPoolNode> type(Block[] blocks) {
        return new BlockEntityType<>(ChemicalPoolNode::new, blocks);
    }

    static void capabilities(IEventBus modBus) {
        modBus.addListener(
                RegisterCapabilitiesEvent.class,
                event -> {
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

    static void installDatapackLoader(IEventBus gameBus) {
        gameBus.addListener(
                AddServerReloadListenersEvent.class,
                event ->
                        event.addListener(
                                Identifier.fromNamespaceAndPath("mhera", "chemical_reaction"),
                                (ResourceManagerReloadListener) ChemicalPoolNative::reloadRecipes));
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
