package com.machinera.mhera.world;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.access.MachinePorts;
import com.machinera.mhera.content.CropMatronLogic;
import com.machinera.mhera.content.CropMatronLogic.HerbicideKind;
import com.machinera.mhera.industrial.WorkshopThermal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

final class WorldFluidAccess {
    private WorldFluidAccess() {}

    static boolean handFluid(WorldMachine node, Player player, InteractionHand hand) {
        return net.neoforged.neoforge.fluids.FluidUtil.interactWithFluidHandler(
                player, hand, new Port(node));
    }

    static void install(IEventBus bus) {
        bus.addListener(
                RegisterCapabilitiesEvent.class,
                event -> {
                    event.registerBlockEntity(
                            Capabilities.ItemHandler.BLOCK,
                            WorldPlatform.machineType(),
                            (machine, side) ->
                                    MachineAccess.connects(machine, side)
                                            ? MachinePorts.item(
                                                    machine,
                                                    side,
                                                    itemPort(machine.inventory, side))
                                            : null);
                    event.registerBlockEntity(
                            Capabilities.FluidHandler.BLOCK,
                            WorldPlatform.machineType(),
                            (machine, side) ->
                                    machine.kind == WorldMachineBlock.Kind.CROPMATRON
                                                    && MachineAccess.connects(machine, side)
                                            ? MachinePorts.fluid(machine, side, new Port(machine))
                                            : null);
                });
    }

    private static SidedInvWrapper itemPort(WorldInventory inventory, Direction side) {
        Direction face = side == null ? Direction.UP : side;
        return new SidedInvWrapper(inventory, face) {
            @Override
            public boolean isItemValid(int slot, ItemStack item) {
                return inventory.canPlaceItemThroughFace(slot, item, face);
            }
        };
    }

    static boolean refillFoam(
            Level level, BlockPos pos, Direction side, ItemStack stack, FoamEquip tool) {
        if (!(level instanceof ServerLevel server)) return false;
        int drawn = drain(server, pos, side, "mhera:construction_foam", tool.room(stack));
        if (drawn <= 0) return false;
        tool.add(stack, drawn);
        return true;
    }

    static int drain(ServerLevel level, BlockPos pos, Direction side, String liquid, int maximum) {
        if (maximum <= 0 || !level.hasChunkAt(pos)) return 0;
        var handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
        if (handler == null) return 0;
        var resource = fluid(liquid);
        if (resource != null && resource != Fluids.EMPTY) {
            int exact =
                    handler.drain(
                                    new FluidStack(resource, maximum),
                                    IFluidHandler.FluidAction.EXECUTE)
                            .getAmount();
            if (exact > 0) return exact;
        }
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            var stored = handler.getFluidInTank(tank);
            if (stored.isEmpty() || !stored.getComponentsPatch().isEmpty()) continue;
            if (!WorkshopThermal.matchesCanonical(fluidId(stored.getFluid()), liquid)) continue;
            var drained =
                    handler.drain(
                            new FluidStack(
                                    stored.getFluid(), Math.min(maximum, stored.getAmount())),
                            IFluidHandler.FluidAction.EXECUTE);
            if (!drained.isEmpty() && drained.getComponentsPatch().isEmpty())
                return drained.getAmount();
        }
        return 0;
    }

    private static Fluid fluid(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.FLUID.get(WorldNative.id(id));
    }

    private static String fluidId(Fluid fluid) {
        return net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluid).toString();
    }

    private static HerbicideKind matchHerbicide(String fluidId) {
        if (WorkshopThermal.matchesCanonical(fluidId, CropMatronLogic.SODIUM_CHLORATE_ID)) {
            return HerbicideKind.SODIUM_CHLORATE;
        }
        if (WorkshopThermal.matchesCanonical(fluidId, CropMatronLogic.ORGANIC_HERBICIDE_ID)) {
            return HerbicideKind.ORGANIC_HERBICIDE;
        }
        return HerbicideKind.NONE;
    }

    static final class Port implements IFluidHandler {
        private final WorldMachine machine;

        Port(WorldMachine machine) {
            this.machine = machine;
        }

        @Override
        public int getTanks() {
            return 3;
        }

        @Override
        public int getTankCapacity(int slot) {
            return slot >= 0 && slot < 3 ? CropMatronLogic.TANK_CAPACITY_MB : 0;
        }

        @Override
        public FluidStack getFluidInTank(int slot) {
            if (slot == 0) {
                return machine.water() <= 0
                        ? FluidStack.EMPTY
                        : new FluidStack(Fluids.WATER, machine.water());
            }
            if (slot == 1) {
                return machine.fertilizerSlurry() <= 0
                        ? FluidStack.EMPTY
                        : new FluidStack(
                                fluid(CropMatronLogic.FERTILIZER_SLURRY_ID),
                                machine.fertilizerSlurry());
            }
            if (slot == 2) {
                var hKind = machine.herbicideKind();
                return machine.herbicide() <= 0 || hKind == HerbicideKind.NONE
                        ? FluidStack.EMPTY
                        : new FluidStack(fluid(hKind.fluidId()), machine.herbicide());
            }
            return FluidStack.EMPTY;
        }

        @Override
        public boolean isFluidValid(int slot, FluidStack stack) {
            if (getTankCapacity(slot) == 0
                    || stack.isEmpty()
                    || !stack.getComponentsPatch().isEmpty()) return false;
            String id = fluidId(stack.getFluid());
            if (slot == 0) {
                return WorkshopThermal.matchesCanonical(id, CropMatronLogic.WATER_ID);
            }
            if (slot == 1) {
                return WorkshopThermal.matchesCanonical(id, CropMatronLogic.FERTILIZER_SLURRY_ID);
            }
            if (slot == 2) {
                var incoming = matchHerbicide(id);
                if (incoming == HerbicideKind.NONE) return false;
                var current = machine.herbicideKind();
                return current == HerbicideKind.NONE || current == incoming;
            }
            return false;
        }

        @Override
        public int fill(FluidStack stack, FluidAction action) {
            if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty()) return 0;
            String id = fluidId(stack.getFluid());
            if (WorkshopThermal.matchesCanonical(id, CropMatronLogic.WATER_ID)) {
                return machine.fillWater(stack.getAmount(), action.execute());
            }
            if (WorkshopThermal.matchesCanonical(id, CropMatronLogic.FERTILIZER_SLURRY_ID)) {
                return machine.fillFertilizerSlurry(stack.getAmount(), action.execute());
            }
            var hKind = matchHerbicide(id);
            if (hKind != HerbicideKind.NONE) {
                return machine.fillHerbicide(hKind, stack.getAmount(), action.execute());
            }
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack stack, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int max, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }
}
