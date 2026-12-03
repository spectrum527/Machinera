package com.machinera.mhera.industrial;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.access.MachinePorts;
import com.machinera.mhera.access.ProcessingItemPort;
import com.machinera.mhera.content.ChemicalReactionRecipe;
import com.machinera.mhera.content.ChemicalReactionRecipes;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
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

    static BlockEntityType<ChemicalPoolNode> type(Block[] blocks) {
        return BlockEntityType.Builder.of(ChemicalPoolNode::new, blocks).build(null);
    }

    static void capabilities(IEventBus modBus) {
        modBus.addListener(
                RegisterCapabilitiesEvent.class,
                event -> {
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

    static void installDatapackLoader(IEventBus gameBus) {
        gameBus.addListener(
                AddReloadListenerEvent.class,
                event ->
                        event.addListener(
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
