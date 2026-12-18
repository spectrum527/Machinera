package com.machinera.mhera.industrial;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.access.ProcessingItemPort;
import com.machinera.mhera.access.ProcessingSlots;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

final class WorkshopInventory extends SimpleContainer implements ProcessingSlots {
    static final int SIZE = 27;
    static final int AUX_SLOT = 4;
    static final int WASHER_WATER_SLOT = 6;
    static final int WASHER_CONTAINER_RETURN_SLOT = 14;
    static final int OUTPUT_START = 9;
    static final int RETURN_SLOT = 13;
    static final int UPGRADE_START = 18;
    static final int COMPONENT_BAYS = 10;
    static final int UPGRADE_END = UPGRADE_START + 4;
    static final int POWER_ITEM_SLOT = 26;
    private final WorkshopNode node;

    static void dropOnReplacement(Level level, BlockPos pos, BlockState state, BlockState next) {
        if (state.is(next.getBlock()) || !(level instanceof ServerLevel server)) {
            return;
        }
        var entity = server.getBlockEntity(pos);
        if (entity instanceof WorkshopNode workshop) {
            Containers.dropContents(server, pos, workshop.inventory);
        } else if (entity instanceof ChemicalPoolNode pool) {
            Containers.dropContents(server, pos, pool.inventory);
        } else if (entity instanceof PowerNode power) {
            Containers.dropContents(server, pos, power.inventory);
        } else if (entity instanceof BoxNode box) {
            box.releaseContents(server, pos);
        }
    }

    WorkshopInventory(WorkshopNode node) {
        super(SIZE);
        this.node = node;
    }

    boolean protectPattern(int slot) {
        return slot >= WorkshopMatter.FIRST_PATTERN
                && (node.kind == WorkshopKind.UU_SCANNER
                        || node.kind == WorkshopKind.PATTERN_STORAGE);
    }

    int inputCount() {
        return node.kind.inputs(node.mode);
    }

    static boolean componentBay(WorkshopKind kind, int index) {
        return index >= 0
                && index < COMPONENT_BAYS
                && (kind == WorkshopKind.ELECTRIC_HEAT || kind == WorkshopKind.ELECTRIC_KINETIC);
    }

    int installedComponents(String id) {
        int count = 0;
        for (int index = 0; index < COMPONENT_BAYS; index++) {
            var stack = getItem(index);
            if (WorkshopPlatform.itemId(stack).equals(id)) count += stack.getCount();
        }
        return Math.min(COMPONENT_BAYS, count);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == POWER_ITEM_SLOT) {
            return acceptsPowerItem(node.kind, stack, node.energyTier());
        }
        if (componentBay(node.kind, slot)) {
            String id =
                    node.kind == WorkshopKind.ELECTRIC_HEAT ? "mhera:coil" : "mhera:electric_motor";
            return WorkshopPlatform.itemId(stack).equals(id);
        }
        if (node.kind == WorkshopKind.ORE_WASHER) {
            if (slot == WASHER_WATER_SLOT) return acceptsWasherWater(stack);
            if (slot < inputCount()) return WorkshopPlans.storedInput(node.kind, node.mode, stack);
        }
        if (node.kind == WorkshopKind.BLAST_FURNACE && slot < inputCount()) {
            return WorkshopPlans.storedInput(node.kind, node.mode, stack);
        }
        if (node.kind == WorkshopKind.ALLOY_FURNACE && slot < inputCount()) {
            return AlloyFurnace.accepts(this, slot, stack);
        }
        if (slot >= UPGRADE_START && slot < UPGRADE_END) {
            return WorkshopAutomation.canInstall(node, stack);
        }
        if (slot == AUX_SLOT && node.kind.auxiliarySlot()) {
            String id = WorkshopPlatform.itemId(stack);
            return switch (node.kind) {
                case BLOCK_CUTTER -> WorkshopRecipeRegistry.bladeHardness(id) > 0;
                case ELECTRIC_HEAT -> id.equals("mhera:coil");
                case BLAST_FURNACE -> acceptsBlastGas(stack);
                default -> false;
            };
        }
        if (node.kind == WorkshopKind.FLUID_BOTTLER && slot < 2) {
            return acceptsBottlerInput(slot, stack);
        }
        if (node.kind == WorkshopKind.PUMP && slot == 0) {
            return WorkshopPlatform.canSupplyContainer(stack, true);
        }
        if (node.kind == WorkshopKind.FLUID_SPREADER && slot == 0) {
            return acceptsSpreaderFluid(stack);
        }
        if (node.kind == WorkshopKind.FLUID_RECYCLER && slot == 0) {
            return acceptsFluidRecyclerContainer(stack);
        }
        if (node.kind == WorkshopKind.ELECTROLYZER) {
            return acceptsElectrolyzerInput(slot, stack);
        }
        if (node.kind == WorkshopKind.CLASSIC_CANNER && slot < 2) {
            return WorkshopPlans.acceptsClassicPair(stack, getItem(1 - slot));
        }
        if (node.kind == WorkshopKind.CANNER || node.kind == WorkshopKind.SOLID_CANNER) {
            return slot < 2
                    && WorkshopPlans.acceptsCanningInput(
                            node.kind, node.mode, slot, stack, getItem(1 - slot));
        }
        if (slot < node.kind.inputs(node.mode)) {
            String id = WorkshopPlatform.itemId(stack);
            switch (node.kind) {
                case COKE_KILN, COKE_HATCH -> {
                    return WorkshopCokeKiln.suitable(stack);
                }
                case UU_ASSEMBLY -> {
                    return slot == 0
                            ? WorkshopPlans.acceptsUuTemplate(stack)
                            : id.equals("mhera:uu_matter");
                }
                case RADIOISOTOPE_HEAT -> {
                    return id.equals("mhera:rtg_pellet");
                }
                case FLUID_HEAT, SEMIFLUID -> {
                    return acceptsFluidFuel(node.kind, stack);
                }
                case CLASSIC_ELECTROLYZER -> {
                    return com.machinera.mhera.content.ThermalProcessRegistry
                                    .findClassicElectrolyzer(node.mode != 0, id)
                            != null;
                }
                case MASS_FABRICATOR, CLASSIC_MASS, MATTER_GENERATOR -> {
                    return WorkshopMatter.scrap(id) > 0;
                }
                case UU_SCANNER -> {
                    return WorkshopMatter.scannable(stack);
                }
                case ELECTRIC_KINETIC -> {
                    return id.equals("mhera:electric_motor");
                }
                case STEAM_TURBINE -> {
                    return id.equals("mhera:steam_turbine");
                }
                case WIND_KINETIC -> {
                    return com.machinera.mhera.power.RotorRegistry.isRegistered(id);
                }
                case WATER_KINETIC -> {
                    return WorkshopKinetic.validWaterRotor(stack);
                }
                default -> {}
            }
        }
        return slot < node.kind.inputs(node.mode)
                && (node.kind != WorkshopKind.SOLID_HEAT
                        || node.getLevel() instanceof net.minecraft.server.level.ServerLevel level
                                && WorkshopPlatform.solidFuelTime(level, stack) >= 4);
    }

    static boolean acceptsPowerItem(WorkshopKind kind, ItemStack stack, int tier) {
        return kind.chargesItem()
                ? PowerPlatform.acceptsCharge(stack, tier)
                : kind.dischargesItem() && PowerPlatform.canDischarge(stack, tier);
    }

    static boolean acceptsWasherWater(ItemStack stack) {
        return WorkshopCells.canDrain(
                stack, WorkshopKind.ORE_WASHER.inputVolume(), WorkshopThermal::isWater);
    }

    static boolean acceptsBottlerInput(int slot, ItemStack stack) {
        return WorkshopContainers.accepts(
                stack, slot == 0, WorkshopKind.FLUID_BOTTLER.outputVolume());
    }

    static boolean acceptsFluidFuel(WorkshopKind kind, ItemStack stack) {
        return WorkshopCells.canDrain(
                stack, kind.inputVolume(), fluid -> WorkshopThermal.validFuel(kind, fluid));
    }

    static boolean acceptsBlastGas(ItemStack stack) {
        return WorkshopCells.canDrain(
                stack, WorkshopKind.BLAST_FURNACE.inputVolume(), WorkshopThermal::isBlastGas);
    }

    static boolean acceptsSpreaderFluid(ItemStack stack) {
        return WorkshopCells.canDrain(
                stack,
                WorkshopKind.FLUID_SPREADER.inputVolume(),
                fluid ->
                        com.machinera.mhera.content.PortableSprayRegistry.isChemicalAgent(
                                fluid, tag -> WorkshopPlatform.fluidTagged(fluid, tag)));
    }

    static boolean acceptsFluidRecyclerContainer(ItemStack stack) {
        return WorkshopCells.canDrain(
                stack, WorkshopKind.FLUID_RECYCLER.inputVolume(), WorkshopPlatform::fluidExists);
    }

    static boolean acceptsElectrolyzerInput(int slot, ItemStack stack) {
        if (slot == 0) {
            return WorkshopCells.canDrain(
                    stack,
                    WorkshopKind.ELECTROLYZER.inputVolume(),
                    fluid ->
                            com.machinera.mhera.content.ThermalProcessRegistry.findElectrolyzer(
                                            fluid, tag -> WorkshopPlatform.fluidTagged(fluid, tag))
                                    != null);
        }
        if (slot >= 1 && slot <= 3) {
            return WorkshopPlatform.canSupplyContainer(stack, true);
        }
        return false;
    }

    @Override
    public int[] getSlotsForFace(Direction direction) {
        var input =
                switch (node.kind) {
                    case BLAST_FURNACE -> IntStream.of(0, AUX_SLOT);
                    case ORE_WASHER -> IntStream.of(0, WASHER_WATER_SLOT);
                    case ELECTROLYZER -> IntStream.of(0, 1, 2, 3);
                    case UU_ASSEMBLY -> IntStream.of(1);
                    case ELECTRIC_HEAT,
                            ELECTRIC_KINETIC,
                            WIND_KINETIC,
                            WATER_KINETIC,
                            STEAM_TURBINE,
                            RADIOISOTOPE_HEAT ->
                            IntStream.empty();
                    default -> IntStream.range(0, node.kind.inputs(0));
                };
        if (node.kind.chargesItem() || node.kind.dischargesItem()) {
            input = IntStream.concat(input, IntStream.of(POWER_ITEM_SLOT));
        }
        var output =
                node.kind == WorkshopKind.ELECTROLYZER
                        ? IntStream.of(
                                OUTPUT_START, OUTPUT_START + 1, OUTPUT_START + 2, OUTPUT_START + 3)
                        : IntStream.range(OUTPUT_START, OUTPUT_START + node.kind.outputSlots());
        if (node.kind == WorkshopKind.BLAST_FURNACE || node.kind == WorkshopKind.FLUID_RECYCLER) {
            output = IntStream.concat(output, IntStream.of(RETURN_SLOT));
        } else if (node.kind == WorkshopKind.ORE_WASHER) {
            output = IntStream.concat(output, IntStream.of(WASHER_CONTAINER_RETURN_SLOT));
        }
        return (direction == Direction.UP
                        ? IntStream.concat(input, output)
                        : IntStream.concat(output, input))
                .toArray();
    }

    private boolean isMaterialInput(int slot) {
        return switch (node.kind) {
            case BLAST_FURNACE -> slot == 0 || slot == AUX_SLOT;
            case ORE_WASHER -> slot == 0 || slot == WASHER_WATER_SLOT;
            case ELECTROLYZER -> slot >= 0 && slot <= 3;
            case UU_ASSEMBLY -> slot == 1;
            case ELECTRIC_HEAT,
                    ELECTRIC_KINETIC,
                    WIND_KINETIC,
                    WATER_KINETIC,
                    STEAM_TURBINE,
                    RADIOISOTOPE_HEAT ->
                    false;
            default -> slot >= 0 && slot < inputCount();
        };
    }

    boolean acceptsAutomationMaterial(ServerLevel level, int slot, ItemStack item) {
        return !item.isEmpty()
                && isMaterialInput(slot)
                && !acceptsPowerItem(node.kind, item, node.energyTier())
                && WorkshopPlans.validAutomationInput(node, level, slot, item);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction direction) {
        if (stack.isEmpty() || !MachineAccess.allowsInput(node, direction)) return false;
        if (slot == POWER_ITEM_SLOT) {
            int tier = node.energyTier();
            return node.kind.chargesItem()
                    ? acceptsPowerItem(node.kind, stack, tier)
                            && !ProcessingItemPort.chargeComplete(stack, tier)
                    : node.kind.dischargesItem() && ProcessingItemPort.canSupplyCharge(stack, tier);
        }
        return node.getLevel() instanceof ServerLevel level
                && acceptsAutomationMaterial(level, slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        if (stack.isEmpty() || !MachineAccess.allowsOutput(node, direction)) return false;
        return (slot >= OUTPUT_START && slot < OUTPUT_START + node.kind.outputSlots())
                || (node.kind == WorkshopKind.ELECTROLYZER
                        && slot >= OUTPUT_START
                        && slot < OUTPUT_START + 4)
                || ((node.kind == WorkshopKind.BLAST_FURNACE
                                || node.kind == WorkshopKind.FLUID_RECYCLER)
                        && slot == RETURN_SLOT)
                || (node.kind == WorkshopKind.ORE_WASHER && slot == WASHER_CONTAINER_RETURN_SLOT)
                || (slot == POWER_ITEM_SLOT
                        && node.kind.chargesItem()
                        && ProcessingItemPort.chargeComplete(stack, node.energyTier()))
                || (slot == 0 && node.kind == WorkshopKind.SOLID_HEAT && isFuelProduct(stack));
    }

    boolean isFuelProduct(ItemStack stack) {
        return !node.completedFuel.isEmpty()
                && !stack.isEmpty()
                && stack.getCount() <= node.completedFuel.getCount()
                && WorkshopPlatform.sameItem(stack, node.completedFuel);
    }

    @Override
    public int automationLimit(int slot, ItemStack stack) {
        return slot == POWER_ITEM_SLOT
                ? PowerPlatform.powerSlotLimit(stack)
                : stack.getMaxStackSize();
    }

    @Override
    public boolean stillValid(Player player) {
        return WorkshopPlatform.canOpen(node, player);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (node.getLevel() != null) {
            node.setChanged();
        }
    }
}
