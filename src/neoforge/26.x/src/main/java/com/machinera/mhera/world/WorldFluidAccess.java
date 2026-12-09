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
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

final class WorldFluidAccess {
    private WorldFluidAccess() {}

    static boolean handFluid(WorldMachine node, Player player, InteractionHand hand) {
        return net.neoforged.neoforge.transfer.fluid.FluidUtil.interactWithFluidHandler(
                player, hand, node.getBlockPos(), new Port(node));
    }

    static void install(IEventBus bus) {
        bus.addListener(
                RegisterCapabilitiesEvent.class,
                event -> {
                    event.registerBlockEntity(
                            Capabilities.Item.BLOCK,
                            WorldPlatform.machineType(),
                            (machine, side) ->
                                    MachineAccess.connects(machine, side)
                                            ? MachinePorts.item(
                                                    machine,
                                                    side,
                                                    itemPort(machine.inventory, side))
                                            : null);
                    event.registerBlockEntity(
                            Capabilities.Fluid.BLOCK,
                            WorldPlatform.machineType(),
                            (machine, side) ->
                                    machine.kind == WorldMachineBlock.Kind.CROPMATRON
                                                    && MachineAccess.connects(machine, side)
                                            ? MachinePorts.fluid(machine, side, new Port(machine))
                                            : null);
                });
    }

    private static WorldlyContainerWrapper itemPort(WorldInventory inventory, Direction side) {
        Direction face = side == null ? Direction.UP : side;
        return new WorldlyContainerWrapper(inventory, face) {
            @Override
            public boolean isValid(int slot, ItemResource item) {
                return !item.isEmpty()
                        && inventory.canPlaceItemThroughFace(slot, item.toStack(1), face);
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
        var handler = level.getCapability(Capabilities.Fluid.BLOCK, pos, side);
        if (handler == null) return 0;
        var resource = fluid(liquid);
        if (resource != null && resource != Fluids.EMPTY) {
            try (var transaction = Transaction.openRoot()) {
                int drained = handler.extract(FluidResource.of(resource), maximum, transaction);
                if (drained > 0) {
                    transaction.commit();
                    return drained;
                }
            }
        }
        try (var transaction = Transaction.openRoot()) {
            var batch =
                    ResourceHandlerUtil.extractFirst(
                            handler,
                            candidate ->
                                    candidate.getComponentsPatch().isEmpty()
                                            && WorkshopThermal.matchesCanonical(
                                                    fluidId(candidate.getFluid()), liquid),
                            maximum,
                            transaction);
            if (batch == null) return 0;
            transaction.commit();
            return batch.amount();
        }
    }

    private static Fluid fluid(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.FLUID.getValue(WorldNative.id(id));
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

    private static final class Port extends SnapshotJournal<int[]>
            implements ResourceHandler<FluidResource> {
        private final WorldMachine machine;

        Port(WorldMachine machine) {
            this.machine = machine;
        }

        @Override
        protected int[] createSnapshot() {
            return new int[] {
                machine.water(),
                machine.fertilizerSlurry(),
                machine.herbicide(),
                machine.herbicideKind().code()
            };
        }

        @Override
        protected void revertToSnapshot(int[] snapshot) {
            machine.setMatronTanks(
                    snapshot[0], snapshot[1], snapshot[2], HerbicideKind.byCode(snapshot[3]));
        }

        @Override
        protected void onRootCommit(int[] snapshot) {
            machine.setChanged();
        }

        @Override
        public int size() {
            return 3;
        }

        @Override
        public FluidResource getResource(int slot) {
            if (slot == 0) {
                return machine.water() <= 0 ? FluidResource.EMPTY : FluidResource.of(Fluids.WATER);
            }
            if (slot == 1) {
                return machine.fertilizerSlurry() <= 0
                        ? FluidResource.EMPTY
                        : FluidResource.of(fluid(CropMatronLogic.FERTILIZER_SLURRY_ID));
            }
            if (slot == 2) {
                var hKind = machine.herbicideKind();
                return machine.herbicide() <= 0 || hKind == HerbicideKind.NONE
                        ? FluidResource.EMPTY
                        : FluidResource.of(fluid(hKind.fluidId()));
            }
            return FluidResource.EMPTY;
        }

        @Override
        public long getAmountAsLong(int slot) {
            return switch (slot) {
                case 0 -> machine.water();
                case 1 -> machine.fertilizerSlurry();
                case 2 -> machine.herbicide();
                default -> 0;
            };
        }

        @Override
        public long getCapacityAsLong(int slot, FluidResource resource) {
            return slot >= 0 && slot < 3 ? CropMatronLogic.TANK_CAPACITY_MB : 0;
        }

        @Override
        public boolean isValid(int slot, FluidResource resource) {
            if (slot < 0
                    || slot >= 3
                    || resource.isEmpty()
                    || !resource.getComponentsPatch().isEmpty()) {
                return false;
            }
            String id = fluidId(resource.getFluid());
            if (slot == 0) {
                return WorkshopThermal.matchesCanonical(id, CropMatronLogic.WATER_ID);
            }
            if (slot == 1) {
                return WorkshopThermal.matchesCanonical(id, CropMatronLogic.FERTILIZER_SLURRY_ID);
            }
            var incoming = matchHerbicide(id);
            if (incoming == HerbicideKind.NONE) return false;
            var current = machine.herbicideKind();
            return current == HerbicideKind.NONE || current == incoming;
        }

        @Override
        public int insert(int slot, FluidResource resource, int amount, TransactionContext tx) {
            if (!isValid(slot, resource) || amount <= 0) return 0;
            int offered;
            HerbicideKind incomingKind = HerbicideKind.NONE;
            if (slot == 0) {
                offered = machine.fillWater(amount, false);
            } else if (slot == 1) {
                offered = machine.fillFertilizerSlurry(amount, false);
            } else {
                incomingKind = matchHerbicide(fluidId(resource.getFluid()));
                offered = machine.fillHerbicide(incomingKind, amount, false);
            }
            if (offered > 0) {
                updateSnapshots(tx);
                if (slot == 0) {
                    machine.setMatronTanks(
                            machine.water() + offered,
                            machine.fertilizerSlurry(),
                            machine.herbicide(),
                            machine.herbicideKind());
                } else if (slot == 1) {
                    machine.setMatronTanks(
                            machine.water(),
                            machine.fertilizerSlurry() + offered,
                            machine.herbicide(),
                            machine.herbicideKind());
                } else {
                    machine.setMatronTanks(
                            machine.water(),
                            machine.fertilizerSlurry(),
                            machine.herbicide() + offered,
                            incomingKind);
                }
            }
            return offered;
        }

        @Override
        public int extract(int slot, FluidResource resource, int amount, TransactionContext tx) {
            return 0;
        }
    }
}
