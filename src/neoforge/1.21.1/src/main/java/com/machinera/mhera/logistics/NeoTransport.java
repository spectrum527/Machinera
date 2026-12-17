package com.machinera.mhera.logistics;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.access.MachinePorts;
import com.machinera.mhera.content.TransportSpec;
import com.machinera.mhera.content.TransportSpec.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sided item and fluid handlers for NeoForge 21.1. */
final class NeoTransport {
    static final int CELL_CAPACITY = 1_000;

    private NeoTransport() {}

    static BlockEntityType<TransportNode> type(Block[] blocks) {
        return BlockEntityType.Builder.of(TransportNode::new, blocks).build(null);
    }

    static DeferredBlock<TransportBlock> block(DeferredRegister.Blocks blocks, TransportSpec spec) {
        return blocks.registerBlock(
                spec.path(),
                props -> TransportBlock.create(props, spec),
                TransportPlatform.properties(spec));
    }

    static void registerCapabilities(IEventBus bus) {
        bus.addListener(
                RegisterCapabilitiesEvent.class,
                event -> {
                    event.registerBlockEntity(
                            Capabilities.ItemHandler.BLOCK,
                            TransportPlatform.type(),
                            (node, side) ->
                                    node.spec.kind() == Kind.ITEM_PIPE
                                            ? new ItemPort(node, side)
                                            : null);
                    event.registerBlockEntity(
                            Capabilities.FluidHandler.BLOCK,
                            TransportPlatform.type(),
                            (node, side) -> {
                                if (node.spec.kind() == Kind.ITEM_PIPE) return null;
                                var port = new FluidPort(node, side);
                                if (!node.exposesMachineAccess()) return port;
                                return MachineAccess.connects(node, side)
                                        ? MachinePorts.fluid(node, side, port)
                                        : null;
                            });
                    event.registerItem(
                            Capabilities.FluidHandler.ITEM,
                            (stack, access) -> CellItem.handler(stack),
                            TransportPlatform.cells());
                });
    }

    static FluidStack bucketFluid(ItemStack stack) {
        return FluidUtil.getFluidContained(stack.copyWithCount(1)).orElse(FluidStack.EMPTY);
    }

    static ItemStack nozzleItem(TransportNode.Nozzle nozzle) {
        return BuiltInRegistries.ITEM
                .getOptional(ResourceLocation.fromNamespaceAndPath("mhera", nozzle.path()))
                .map(ItemStack::new)
                .orElse(ItemStack.EMPTY);
    }

    static net.minecraft.world.item.Item item(String fullId) {
        var id = ResourceLocation.tryParse(fullId);
        return id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
    }

    static boolean hasItemPort(ServerLevel level, BlockPos pos, Direction side) {
        return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side) != null;
    }

    static int predict(
            ServerLevel level,
            BlockPos pos,
            Direction side,
            ItemStack stack,
            java.util.List<ItemStack> reserved) {
        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        if (handler == null) return 0;
        if (reserved.isEmpty())
            return stack.getCount()
                    - ItemHandlerHelper.insertItemStacked(handler, stack.copy(), true).getCount();
        return ItemCapacity.predict(
                handler.getSlots(),
                stack,
                reserved,
                handler::getStackInSlot,
                (slot, offered) ->
                        offered.getCount()
                                - handler.insertItem(slot, offered.copy(), true).getCount(),
                TransportPlatform::sameItem);
    }

    static int offerItem(ServerLevel level, BlockPos pos, Direction side, ItemStack stack) {
        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        if (handler == null) {
            return 0;
        }
        return stack.getCount()
                - ItemHandlerHelper.insertItemStacked(handler, stack.copy(), false).getCount();
    }

    static int slots(ServerLevel level, BlockPos pos, Direction side) {
        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        return handler == null ? 0 : handler.getSlots();
    }

    static ItemStack pull(
            ServerLevel level,
            BlockPos pos,
            Direction side,
            int slot,
            int amount,
            boolean simulate) {
        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        return handler == null || slot >= handler.getSlots()
                ? ItemStack.EMPTY
                : handler.extractItem(slot, amount, simulate);
    }

    static boolean hasFluidPort(ServerLevel level, BlockPos pos, Direction side) {
        return level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side) != null;
    }

    static int offerFluid(
            ServerLevel level,
            BlockPos pos,
            Direction side,
            FluidKey key,
            int amount,
            boolean simulate) {
        var handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
        return handler == null
                ? 0
                : handler.fill(
                        key.stack(amount),
                        simulate
                                ? IFluidHandler.FluidAction.SIMULATE
                                : IFluidHandler.FluidAction.EXECUTE);
    }

    static LiquidNetwork.Batch takeFluid(
            ServerLevel level, BlockPos pos, Direction side, FluidKey requested, int amount) {
        var handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
        if (handler == null) {
            return null;
        }
        var liquid =
                requested == null
                        ? handler.drain(amount, IFluidHandler.FluidAction.EXECUTE)
                        : handler.drain(requested.stack(amount), IFluidHandler.FluidAction.EXECUTE);
        return liquid.isEmpty()
                ? null
                : new LiquidNetwork.Batch(new FluidKey(liquid), liquid.getAmount());
    }

    static ItemStack exchangeCursor(TransportNode node, ItemStack carried, Player who) {
        var single = carried.copy();
        single.setCount(1);
        var port = new FluidPort(node, Direction.UP);
        var result = FluidUtil.tryEmptyContainer(single, port, Integer.MAX_VALUE, who, true);
        if (!result.isSuccess())
            result = FluidUtil.tryFillContainer(single, port, Integer.MAX_VALUE, who, true);
        return result.isSuccess() ? result.getResult() : null;
    }

    static boolean containerInteraction(
            TransportNode node, Direction side, Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (held.isEmpty() || held.getCapability(Capabilities.FluidHandler.ITEM) == null) {
            return false;
        }
        if (node.getLevel() instanceof ServerLevel) {
            FluidUtil.interactWithFluidHandler(player, hand, new FluidPort(node, side, true));
        }
        return true;
    }

    private record ItemPort(TransportNode node, Direction side) implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 && TransportPlatform.available(node)
                    ? node.cargo.copy()
                    : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack)) {
                return stack;
            }
            int inserted = node.insertItem(side, stack, simulate, node.getLevel().getGameTime());
            if (!simulate && inserted > 0) {
                node.flushCommittedVisualSync();
            }
            return stack.copyWithCount(stack.getCount() - inserted);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 0) {
                return ItemStack.EMPTY;
            }
            var extracted = TransportPlatform.extract(node, side, amount, simulate);
            if (!simulate && !extracted.isEmpty()) {
                node.flushCommittedVisualSync();
            }
            return extracted;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? node.spec.capacity() : 0;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && TransportPlatform.available(node) && node.permitsInbound(side);
        }
    }

    private record FluidPort(TransportNode node, Direction side, boolean manual)
            implements IFluidHandler {
        FluidPort(TransportNode node, Direction side) {
            this(node, side, false);
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tank == 0 && TransportPlatform.available(node)
                    ? TransportPlatform.fluid(node)
                    : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank == 0 ? node.spec.capacity() : 0;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank == 0
                    && TransportPlatform.available(node)
                    && (manual ? node.open(side) : node.permitsInbound(side))
                    && !stack.isEmpty();
        }

        @Override
        public int fill(FluidStack stack, FluidAction action) {
            if (!isFluidValid(0, stack)) {
                return 0;
            }
            int accepted =
                    node.fill(side, new FluidKey(stack), stack.getAmount(), action.simulate());
            if (!action.simulate() && accepted > 0) {
                node.flushCommittedVisualSync();
            }
            return accepted;
        }

        @Override
        public FluidStack drain(FluidStack stack, FluidAction action) {
            return stack.isEmpty()
                    ? FluidStack.EMPTY
                    : drain(new FluidKey(stack), stack.getAmount(), action);
        }

        @Override
        public FluidStack drain(int amount, FluidAction action) {
            return drain(node.liquid, amount, action);
        }

        private FluidStack drain(FluidKey key, int amount, FluidAction action) {
            if (key == null
                    || !TransportPlatform.available(node)
                    || (!manual && !node.permitsOutbound(side))) {
                return FluidStack.EMPTY;
            }
            int moved = node.drain(side, key, amount, action.simulate());
            if (!action.simulate() && moved > 0) {
                node.flushCommittedVisualSync();
            }
            return moved == 0 ? FluidStack.EMPTY : key.stack(moved);
        }
    }
}
