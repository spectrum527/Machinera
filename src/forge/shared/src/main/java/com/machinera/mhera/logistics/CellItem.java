package com.machinera.mhera.logistics;

import com.machinera.mhera.forge.content.ForgeContent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Native container for the legacy and universal cell families. */
public final class CellItem extends Item {
    private static final String CONTENTS = "Fluid";
    private final String path;

    CellItem(String path) {
        super(ForgeContent.itemProperties(path));
        this.path = path;
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack carried, CompoundTag ignored) {
        return createFluidCapability(carried);
    }

    /** Creates the fluid item capability provider for any built-in or external named cell stack. */
    public static ICapabilityProvider createFluidCapability(ItemStack carried) {
        return new FluidHandlerItemStack(carried, CellFamily.CAPACITY) {
            @Override
            public FluidStack getFluid() {
                return contents(container);
            }

            @Override
            public boolean canFillFluidType(FluidStack resource) {
                var family = CellFamily.of(path(container));
                return family != null && family.admits(fluidId(resource));
            }

            @Override
            protected void setFluid(FluidStack fluid) {
                container = withContents(container, fluid);
            }

            @Override
            protected void setContainerToEmpty() {
                setFluid(FluidStack.EMPTY);
            }
        };
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return stack.getTagElement(CONTENTS) == null || contents(stack).isEmpty()
                ? super.getMaxStackSize(stack)
                : 1;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (com.machinera.mhera.industrial.AcidTreatment.use(context))
            return InteractionResult.SUCCESS;
        var player = context.getPlayer();
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var face = context.getClickedFace();
        if (player == null) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            return interactWithBlock(server, pos, face, player, context.getHand())
                    ? InteractionResult.CONSUME
                    : InteractionResult.PASS;
        }
        return level.getBlockEntity(pos) instanceof com.machinera.mhera.access.MachineAccessTarget
                        || FluidUtil.getFluidHandler(level, pos, face).isPresent()
                ? InteractionResult.SUCCESS
                : InteractionResult.PASS;
    }

    /** Exchanges fluid with the clicked face before a machine opens its menu. */
    public static boolean interactWithBlock(
            ServerLevel level, BlockPos pos, Direction face, Player player, InteractionHand hand) {
        return level.mayInteract(player, pos)
                && player.mayUseItemAt(pos, face, player.getItemInHand(hand))
                && ((level.getBlockEntity(pos)
                                        instanceof
                                        com.machinera.mhera.access.MachineAccessTarget target
                                && target.exchangeHeldFluid(player, hand, face))
                        || FluidUtil.interactWithFluidHandler(player, hand, level, pos, face));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(
            Level world, Player player, InteractionHand hand) {
        return CellPickup.collect(
                world,
                player,
                hand,
                getPlayerPOVHitResult(world, player, ClipContext.Fluid.SOURCE_ONLY),
                CellFamily.CAPACITY);
    }

    @Override
    public void appendHoverText(
            ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        var fluid = contents(stack);
        if (!fluid.isEmpty()) {
            tooltip.add(fluid.getDisplayName().copy().append(" " + fluid.getAmount() + " mB"));
        }
    }

    static boolean hasEncodedFluid(ItemStack stack) {
        var data = stack.getTagElement(CONTENTS);
        return data != null && !TransportPlatform.loadFluid(data).isEmpty();
    }

    static FluidStack contents(ItemStack stack) {
        var data = stack.getTagElement(CONTENTS);
        var stored = data == null ? FluidStack.EMPTY : TransportPlatform.loadFluid(data);
        if (!stored.isEmpty()) return stored;
        String path = path(stack);
        var fixed = CellFamily.fluidForNamedCell(path);
        if (fixed == null) return FluidStack.EMPTY;
        var fluid = ForgeRegistries.FLUIDS.getValue(ResourceLocation.tryParse(fixed));
        return fluid == null ? FluidStack.EMPTY : new FluidStack(fluid, CellFamily.CAPACITY);
    }

    static ItemStack withContents(ItemStack stack, FluidStack fluid) {
        String current = path(stack);
        var family = CellFamily.of(current);
        if (family == null) {
            return stack;
        }
        String liquid = fluid.isEmpty() ? "" : fluidId(fluid);
        String target = family.resultingPath(liquid, fluid.getAmount());
        if (!current.equals(target)) {
            stack = retype(stack, target);
        }
        String actual = path(stack);
        if (!fluid.isEmpty()
                && (fluid.hasTag() || !liquid.equals(CellFamily.fluidForNamedCell(actual)))) {
            stack.addTagElement(CONTENTS, fluid.writeToNBT(new CompoundTag()));
        } else if (stack.getTag() != null) {
            stack.removeTagKey(CONTENTS);
        }
        return stack;
    }

    private static String path(ItemStack stack) {
        if (stack.getItem() instanceof CellItem cell) {
            return cell.path;
        }
        return CellFamily.itemPath(TransportPlatform.itemId(stack));
    }

    static ItemStack retype(ItemStack stack, String target) {
        if (stack.isEmpty() || target == null || target.isBlank()) {
            return stack.copy();
        }
        String fullId = CellFamily.normalizeId(target);
        var id = ResourceLocation.tryParse(fullId);
        if (id == null || !ForgeRegistries.ITEMS.containsKey(id)) {
            var copy = stack.copy();
            copy.setCount(1);
            return copy;
        }
        var saved = stack.save(new CompoundTag());
        saved.putString("id", fullId);
        saved.putByte("Count", (byte) 1);
        return ItemStack.of(saved);
    }

    static String fluidId(FluidStack fluid) {
        var id = ForgeRegistries.FLUIDS.getKey(fluid.getFluid());
        return id == null ? "" : id.toString();
    }
}
