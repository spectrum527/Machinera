package com.machinera.mhera.logistics;

import com.machinera.mhera.content.TransportSpec;
import com.machinera.mhera.content.TransportSpec.Kind;
import com.machinera.mhera.forge.ForgeVersion;
import com.machinera.mhera.forge.content.ForgeContent;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Wires the shared transport devices to Forge registration, item handlers and fluid handlers. */
public final class TransportPlatform {
    private static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, "mhera");
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, "mhera");
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "mhera");
    private static final RegistryObject<BlockEntityType<TransportNode>> NODE =
            ENTITIES.register(
                    "transport",
                    () ->
                            BlockEntityType.Builder.of(
                                            TransportNode::new,
                                            ForgeRegistries.BLOCKS.getValues().stream()
                                                    .filter(TransportBlock.class::isInstance)
                                                    .toArray(Block[]::new))
                                    .build(null));
    private static final RegistryObject<Item> PUMP_LV =
            ITEMS.register(
                    "pump_cover_lv", () -> new Item(ForgeContent.itemProperties("pump_cover_lv")));
    private static final RegistryObject<Item> PUMP_MV =
            ITEMS.register(
                    "pump_cover_mv", () -> new Item(ForgeContent.itemProperties("pump_cover_mv")));

    private TransportPlatform() {}

    /** Registers placeable logistics blocks, tools and fluid containers with the mod bus. */
    public static void register(IEventBus modBus) {
        TransportSpec.DEVICES.forEach(
                (path, spec) -> {
                    var block =
                            BLOCKS.register(
                                    path,
                                    () ->
                                            TransportBlock.create(
                                                    ForgeVersion.metalProperties()
                                                            .strength(2, 6)
                                                            .noOcclusion()
                                                            .sound(SoundType.METAL)
                                                            .requiresCorrectToolForDrops(),
                                                    spec));
                    ITEMS.register(
                            path,
                            () -> new BlockItem(block.get(), ForgeContent.itemProperties(path)));
                });
        ITEMS.register("wrench", () -> new ServiceTool(true));
        ITEMS.register("crowbar", () -> new ServiceTool(false));
        for (var family : CellFamily.values()) {
            ITEMS.register(family.emptyPath(), () -> new CellItem(family.emptyPath()));
            family.namedLiquids()
                    .keySet()
                    .forEach(path -> ITEMS.register(path, () -> new CellItem(path)));
        }
        CellRecipes.install(modBus);
        TankMenus.install(modBus);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (net.minecraftforge.event.entity.player.ItemTooltipEvent event) ->
                        appendTankTooltip(event.getItemStack(), event.getToolTip()));
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist
                == net.minecraftforge.api.distmarker.Dist.CLIENT) TankMenus.clients(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
    }

    static BlockEntityType<TransportNode> type() {
        return NODE.get();
    }

    static String itemId(ItemStack stack) {
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id == null ? "" : id.toString();
    }

    static boolean sameItem(ItemStack left, ItemStack right) {
        return ItemStack.isSameItemSameTags(left, right) && left.areCapsCompatible(right);
    }

    static ItemStack coverItem(int rate) {
        return new ItemStack((rate == 32 ? PUMP_LV : PUMP_MV).get());
    }

    static ItemStack nozzleItem(TransportNode.Nozzle nozzle) {
        var id = ResourceLocation.fromNamespaceAndPath("mhera", nozzle.path());
        var item = ForgeRegistries.ITEMS.getValue(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    static boolean hasItemPort(ServerLevel level, BlockPos pos, Direction side) {
        return itemHandler(level, pos, side).isPresent();
    }

    static int predict(
            ServerLevel level,
            BlockPos pos,
            Direction side,
            ItemStack stack,
            java.util.List<ItemStack> reserved) {
        var handler = itemHandler(level, pos, side).orElse(null);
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

    private static Optional<IItemHandler> itemHandler(Level world, BlockPos pos, Direction side) {
        if (world.hasChunkAt(pos)) {
            var entity = world.getBlockEntity(pos);
            if (entity != null) {
                return entity.getCapability(ForgeCapabilities.ITEM_HANDLER, side).resolve();
            }
        }
        return Optional.empty();
    }

    static int offerItem(Level world, BlockPos pos, Direction side, ItemStack offered) {
        return itemHandler(world, pos, side)
                .map(
                        port -> {
                            var remaining =
                                    ItemHandlerHelper.insertItemStacked(
                                            port, offered.copy(), false);
                            return offered.getCount() - remaining.getCount();
                        })
                .orElse(0);
    }

    static int slots(ServerLevel level, BlockPos pos, Direction side) {
        var handler = itemHandler(level, pos, side).orElse(null);
        return handler == null ? 0 : handler.getSlots();
    }

    static ItemStack pull(
            ServerLevel level,
            BlockPos pos,
            Direction side,
            int slot,
            int amount,
            boolean simulate) {
        var handler = itemHandler(level, pos, side).orElse(null);
        return handler == null || slot >= handler.getSlots()
                ? ItemStack.EMPTY
                : handler.extractItem(slot, amount, simulate);
    }

    private static Optional<IFluidHandler> fluidHandler(Level world, BlockPos pos, Direction side) {
        return world.hasChunkAt(pos)
                ? FluidUtil.getFluidHandler(world, pos, side).resolve()
                : Optional.empty();
    }

    static boolean hasFluidPort(Level world, BlockPos pos, Direction side) {
        return fluidHandler(world, pos, side).isPresent();
    }

    static int offerFluid(
            Level world, BlockPos pos, Direction side, FluidKey key, int amount, boolean simulate) {
        return fluidHandler(world, pos, side)
                .map(port -> port.fill(key.stack(amount), action(simulate)))
                .orElse(0);
    }

    static LiquidNetwork.Batch takeFluid(
            Level world, BlockPos pos, Direction side, FluidKey key, int amount) {
        var result =
                fluidHandler(world, pos, side)
                        .map(
                                port ->
                                        key == null
                                                ? port.drain(
                                                        amount, IFluidHandler.FluidAction.EXECUTE)
                                                : port.drain(
                                                        key.stack(amount),
                                                        IFluidHandler.FluidAction.EXECUTE))
                        .orElse(FluidStack.EMPTY);
        return result.isEmpty()
                ? null
                : new LiquidNetwork.Batch(new FluidKey(result), result.getAmount());
    }

    static final String TANK_FLUID_TAG = "mhera_fluid";

    /** Whether the stack represents one of Machinera's fluid storage blocks. */
    public static boolean isTank(ItemStack stack) {
        return !stack.isEmpty()
                && stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof TransportBlock transport
                && transport.spec.kind() == Kind.TANK;
    }

    /** Whether a fluid storage item currently carries retained fluid. */
    public static boolean tankContainsFluid(ItemStack stack) {
        return !readTankFluid(stack).isEmpty();
    }

    /** Returns a single empty copy of the given fluid storage item with stored fluid stripped. */
    public static ItemStack emptyTank(ItemStack stack) {
        if (!isTank(stack)) return ItemStack.EMPTY;
        var copy = stack.copy();
        copy.setCount(1);
        copy.removeTagKey(TANK_FLUID_TAG);
        if (copy.getTag() != null && copy.getTag().isEmpty()) {
            copy.setTag(null);
        }
        return copy;
    }

    // Forge's serialized tank and cell payloads store a string outside the item registry.
    static FluidStack loadFluid(CompoundTag tag) {
        String id = tag.getString("FluidName");
        String current = com.machinera.mhera.content.IndustrialFluid.savedId(id);
        if (!id.equals(current)) {
            tag = tag.copy();
            tag.putString("FluidName", current);
        }
        return FluidStack.loadFluidStackFromNBT(tag);
    }

    static FluidStack readTankFluid(ItemStack stack) {
        if (!isTank(stack)) return FluidStack.EMPTY;
        var tag = stack.getTagElement(TANK_FLUID_TAG);
        if (tag == null) return FluidStack.EMPTY;
        var fluid = loadFluid(tag);
        if (fluid.isEmpty()) return FluidStack.EMPTY;
        int capacity = ((TransportBlock) ((BlockItem) stack.getItem()).getBlock()).spec.capacity();
        return fluid.getAmount() > capacity ? new FluidStack(fluid, capacity) : fluid;
    }

    static void retainFluidOnDrops(TransportNode node, List<ItemStack> drops) {
        if (node.spec.kind() != Kind.TANK || node.liquid == null || node.amount <= 0) {
            return;
        }
        var tankItem = node.getBlockState().getBlock().asItem();
        int stored = Math.min(node.spec.capacity(), node.amount);
        if (stored <= 0) return;
        var saved = node.liquid.stack(stored).writeToNBT(new CompoundTag());
        for (var drop : drops) {
            if (drop.is(tankItem)) {
                drop.addTagElement(TANK_FLUID_TAG, saved.copy());
            }
        }
    }

    static void restoreTankFluid(TransportNode node, ItemStack stack) {
        if (node.spec.kind() != Kind.TANK) return;
        var fluid = readTankFluid(stack);
        if (fluid.isEmpty()) return;
        node.liquid = new FluidKey(fluid);
        node.amount = Math.min(node.spec.capacity(), fluid.getAmount());
        node.pendingFluidVisualSync = true;
        node.setChanged();
        node.flushCommittedVisualSync();
    }

    static void appendTankTooltip(ItemStack stack, List<Component> tooltip) {
        var fluid = readTankFluid(stack);
        if (fluid.isEmpty()) return;
        int capacity = ((TransportBlock) ((BlockItem) stack.getItem()).getBlock()).spec.capacity();
        tooltip.add(
                Component.translatable(
                                "tooltip.mhera.tank.stored",
                                fluid.getDisplayName(),
                                fluid.getAmount(),
                                capacity)
                        .withStyle(ChatFormatting.AQUA));
        tooltip.add(
                Component.translatable("tooltip.mhera.tank.empty_hint")
                        .withStyle(ChatFormatting.GRAY));
    }

    /** Whether the stack belongs to a registered Machinera cell family (built-in or addon). */
    public static boolean isCell(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.getItem() instanceof CellItem
                || CellFamily.of(CellFamily.itemPath(itemId(stack))) != null;
    }

    /** Whether a cell already contains any liquid, including saved legacy contents. */
    public static boolean cellContainsFluid(ItemStack cell) {
        return cellContents(cell).amount() > 0;
    }

    /** Reads one cell's liquid without changing the stack or requiring an empty destination. */
    public static CellFamily.Contents cellContents(ItemStack cell) {
        var liquid = isCell(cell) ? CellItem.contents(cell) : FluidStack.EMPTY;
        return measure(liquid);
    }

    static CellFamily.Contents bucketContents(ItemStack stack) {
        return measure(bucketFluid(stack));
    }

    private static FluidStack bucketFluid(ItemStack stack) {
        var single = stack.copy();
        single.setCount(1);
        return FluidUtil.getFluidContained(single).orElse(FluidStack.EMPTY);
    }

    private static CellFamily.Contents measure(FluidStack liquid) {
        return new CellFamily.Contents(
                liquid.isEmpty() ? "" : CellItem.fluidId(liquid), liquid.getAmount());
    }

    static ItemStack fillFromBucket(ItemStack cell, ItemStack bucket) {
        var fluid = bucketFluid(bucket);
        var single = cell.copy();
        single.setCount(1);
        var handler = FluidUtil.getFluidHandler(single).orElse(null);
        return handler != null
                        && fluid.getAmount() == CellFamily.CAPACITY
                        && handler.fill(fluid, IFluidHandler.FluidAction.EXECUTE)
                                == CellFamily.CAPACITY
                ? handler.getContainer()
                : ItemStack.EMPTY;
    }

    static ItemStack bindCell(ItemStack cell, ItemStack result) {
        var shell = emptyCellRemainder(cell);
        if (shell.hasTag()) result.getOrCreateTag().merge(shell.getTag());
        return result;
    }

    /**
     * Builds the reusable shell from one native or addon fluid cell while retaining its item data.
     */
    public static ItemStack emptyCellRemainder(ItemStack cell) {
        if (!isCell(cell)) return ItemStack.EMPTY;
        var copy = cell.copy();
        copy.setCount(1);
        return CellItem.withContents(copy, FluidStack.EMPTY);
    }

    /** Returns a universal shell for a specialized capsule consumed by its own device. */
    public static ItemStack emptyUniversalCell(ItemStack capsule) {
        if (capsule.isEmpty()) return ItemStack.EMPTY;
        return CellItem.withContents(
                CellItem.retype(capsule, CellFamily.UNIVERSAL.emptyPath()), FluidStack.EMPTY);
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
        return node.open(side)
                && FluidUtil.getFluidHandler(player.getItemInHand(hand)).isPresent()
                && (!(node.getLevel() instanceof ServerLevel)
                        || FluidUtil.interactWithFluidHandler(
                                player, hand, new FluidPort(node, side, true)));
    }

    private static IFluidHandler.FluidAction action(boolean simulate) {
        return simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE;
    }

    record ItemPort(TransportNode node, Direction side) implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? node.cargo.copy() : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack incoming, boolean simulate) {
            if (!isItemValid(slot, incoming) || node.getLevel() == null) {
                return incoming;
            }
            int accepted =
                    node.insertItem(
                            side,
                            incoming,
                            simulate || !(node.getLevel() instanceof ServerLevel),
                            node.getLevel().getGameTime());
            if (accepted == 0) {
                return incoming;
            }
            if (!simulate && node.getLevel() instanceof ServerLevel) {
                node.flushCommittedVisualSync();
            }
            var leftover = incoming.copy();
            leftover.shrink(accepted);
            return leftover.isEmpty() ? ItemStack.EMPTY : leftover;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 0 || node.isRemoved()) return ItemStack.EMPTY;
            var result =
                    node.transit.extract(
                            side, amount, simulate || !(node.getLevel() instanceof ServerLevel));
            if (!simulate && !result.isEmpty()) node.flushCommittedVisualSync();
            return result;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? node.spec.capacity() : 0;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && !stack.isEmpty() && node.permitsInbound(side);
        }
    }

    record FluidPort(TransportNode node, Direction side, boolean manual) implements IFluidHandler {
        FluidPort(TransportNode node, Direction side) {
            this(node, side, false);
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tank != 0 || node.liquid == null
                    ? FluidStack.EMPTY
                    : node.liquid.stack(node.amount);
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank == 0 ? node.spec.capacity() : 0;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack fluid) {
            return tank == 0 && !fluid.isEmpty() && (manual || node.permitsInbound(side));
        }

        @Override
        public int fill(FluidStack offered, FluidAction action) {
            if (!isFluidValid(0, offered)) {
                return 0;
            }
            int accepted =
                    node.fill(side, new FluidKey(offered), offered.getAmount(), simulate(action));
            if (!simulate(action) && accepted > 0) {
                node.flushCommittedVisualSync();
            }
            return accepted;
        }

        @Override
        public FluidStack drain(FluidStack requested, FluidAction action) {
            if (requested.isEmpty() || (!manual && !node.permitsOutbound(side))) {
                return FluidStack.EMPTY;
            }
            var key = new FluidKey(requested);
            int moved = node.drain(side, key, requested.getAmount(), simulate(action));
            if (!simulate(action) && moved > 0) {
                node.flushCommittedVisualSync();
            }
            return drained(key, moved);
        }

        @Override
        public FluidStack drain(int requested, FluidAction action) {
            var key = node.liquid;
            if (key == null || (!manual && !node.permitsOutbound(side))) {
                return FluidStack.EMPTY;
            }
            int moved = node.drain(side, key, requested, simulate(action));
            if (!simulate(action) && moved > 0) {
                node.flushCommittedVisualSync();
            }
            return drained(key, moved);
        }

        private boolean simulate(FluidAction action) {
            return action.simulate() || !(node.getLevel() instanceof ServerLevel);
        }

        private static FluidStack drained(FluidKey key, int amount) {
            return amount > 0 ? key.stack(amount) : FluidStack.EMPTY;
        }
    }

    private static final class ServiceTool extends Item {
        ServiceTool(boolean wrench) {
            super(
                    ForgeContent.itemProperties(wrench ? "wrench" : "crowbar")
                            .durability(wrench ? 160 : 240));
        }

        @Override
        public boolean doesSneakBypassUse(
                ItemStack stack, LevelReader level, BlockPos pos, Player player) {
            return true;
        }
    }
}
