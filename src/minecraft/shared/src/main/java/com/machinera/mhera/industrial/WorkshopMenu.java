package com.machinera.mhera.industrial;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.content.ElectrolyzerFaceRouting;
import com.machinera.mhera.content.FluidRecyclerLogic;
import com.machinera.mhera.content.FluidSpreaderLogic;
import com.machinera.mhera.gui.DeviceAccessMenu;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Workshop slots and synchronized quantities, using separate halves for values that exceed a short.
 */
public final class WorkshopMenu extends DeviceAccessMenu {
    static final int BTN_ELEC_ROLE_NEXT_BASE = 60; // 60..65
    static final int BTN_ELEC_ROLE_PREV_BASE = 66; // 66..71
    static final int BTN_ELEC_PUSH_TOGGLE_BASE = 72; // 72..77
    static final int BTN_ELEC_RESET_ROUTING = 78;
    static final int BTN_ELEC_TANK_INTERACT_BASE = 80; // 80..83
    static final int BTN_ELEC_TANK_DUMP_BASE = 84; // 84..87
    static final int BTN_SPREADER_TANK_INTERACT = 90;
    static final int BTN_SPREADER_TANK_DUMP = 91;
    static final int BTN_FLUID_RECYCLER_TANK_INTERACT = 92;
    static final int BTN_FLUID_RECYCLER_TANK_DUMP = 93;

    private static final int MACHINE_SLOTS = WorkshopInventory.SIZE;
    private static final int DATA_SIZE = Metric.values().length * 2;

    private final WorkshopNode machine;
    private final WorkshopKind kind;
    private final WorkshopLayout layout;
    private final Container inventory;
    private final ContainerData data;

    WorkshopMenu(int id, Inventory player, WorkshopNode machine) {
        this(id, player, machine.kind, machine.inventory, machine, live(machine));
    }

    /** Creates the client inventory using the server's registered machine kind. */
    public static WorkshopMenu fromNetwork(int id, Inventory player, FriendlyByteBuf buffer) {
        var kind = buffer.readEnum(WorkshopKind.class);
        return new WorkshopMenu(
                id,
                player,
                kind,
                new SimpleContainer(MACHINE_SLOTS),
                null,
                new SimpleContainerData(DATA_SIZE));
    }

    private WorkshopMenu(
            int id,
            Inventory player,
            WorkshopKind kind,
            Container inventory,
            WorkshopNode machine,
            ContainerData data) {
        super(WorkshopPlatform.menuType(), id, player, machine);
        this.kind = kind;
        this.layout = WorkshopLayout.of(kind);
        this.inventory = inventory;
        this.machine = machine;
        this.data = data;
        for (int index = 0; index < MACHINE_SLOTS; index++) {
            int slot = index;
            var point = layout.slot(index);
            addSlot(
                    new Slot(inventory, index, point.x(), point.y()) {
                        @Override
                        public boolean isActive() {
                            return layout.shows(slot) && role(slot) != Role.HIDDEN;
                        }

                        @Override
                        public boolean mayPlace(ItemStack item) {
                            var purpose = role(slot);
                            return layout.shows(slot)
                                    && purpose.insertable
                                    && (machine == null
                                            ? acceptsClientInput(slot, item)
                                            : machine.inventory.canPlaceItem(slot, item));
                        }

                        @Override
                        public boolean mayPickup(Player player) {
                            var purpose = role(slot);
                            return layout.shows(slot)
                                    && purpose != Role.HIDDEN
                                    && purpose != Role.PATTERN;
                        }

                        @Override
                        public int getMaxStackSize(ItemStack stack) {
                            return slot == WorkshopInventory.POWER_ITEM_SLOT
                                    ? Math.min(
                                            super.getMaxStackSize(stack),
                                            PowerPlatform.powerSlotLimit(stack))
                                    : super.getMaxStackSize(stack);
                        }

                        @Override
                        public int getMaxStackSize() {
                            return WorkshopInventory.componentBay(kind, slot)
                                            || role(slot) == Role.TEMPLATE
                                            || kind == WorkshopKind.RADIOISOTOPE_HEAT && slot < 6
                                    ? 1
                                    : super.getMaxStackSize();
                        }
                    });
        }
        var playerSlots = layout.player;
        int playerX = playerSlots == null ? 0 : playerSlots.x();
        int playerY = playerSlots == null ? 0 : playerSlots.rows();
        int hotbarY = playerSlots == null ? 0 : playerSlots.hotbar();
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addPlayerSlot(
                        player, 9 + row * 9 + column, playerX + 18 * column, playerY + 18 * row);
            }
        }
        for (int column = 0; column < 9; column++) {
            addPlayerSlot(player, column, playerX + 18 * column, hotbarY);
        }
        addDataSlots(data);
        addAccessData();
    }

    private void addPlayerSlot(Inventory inventory, int index, int x, int y) {
        addSlot(
                new Slot(inventory, index, x, y) {
                    @Override
                    public boolean isActive() {
                        return layout.player != null;
                    }
                });
    }

    private boolean acceptsClientInput(int slot, ItemStack item) {
        if (slot == WorkshopInventory.POWER_ITEM_SLOT) {
            return WorkshopInventory.acceptsPowerItem(kind, item, get(Metric.TIER));
        }
        if (kind == WorkshopKind.ORE_WASHER) {
            if (slot == WorkshopInventory.WASHER_WATER_SLOT)
                return WorkshopInventory.acceptsWasherWater(item);
            if (slot < kind.inputs(mode())) return WorkshopPlans.storedInput(kind, mode(), item);
        }
        if (kind == WorkshopKind.BLAST_FURNACE) {
            if (slot == WorkshopInventory.AUX_SLOT) return WorkshopInventory.acceptsBlastGas(item);
            if (slot < kind.inputs(mode())) return WorkshopPlans.storedInput(kind, mode(), item);
        }
        if (kind == WorkshopKind.FLUID_BOTTLER && slot < 2) {
            return WorkshopInventory.acceptsBottlerInput(slot, item);
        }
        if (kind == WorkshopKind.ALLOY_FURNACE) {
            return slot < kind.inputs(mode())
                    ? AlloyFurnace.accepts(inventory, slot, item)
                    : WorkshopAutomation.canInstall(kind, item);
        }
        if (kind == WorkshopKind.SEMIFLUID
                && slot >= WorkshopInventory.UPGRADE_START
                && slot < WorkshopInventory.UPGRADE_END)
            return WorkshopAutomation.canInstall(kind, item);
        if ((kind == WorkshopKind.FLUID_HEAT || kind == WorkshopKind.SEMIFLUID) && slot == 0) {
            return WorkshopInventory.acceptsFluidFuel(kind, item);
        }
        if (kind == WorkshopKind.WIND_KINETIC && slot == 0) {
            return com.machinera.mhera.power.RotorRegistry.isRegistered(
                    WorkshopPlatform.itemId(item));
        }
        if (kind == WorkshopKind.WATER_KINETIC && slot == 0) {
            return WorkshopKinetic.validWaterRotor(item);
        }
        if (kind == WorkshopKind.ELECTROLYZER) {
            if (slot >= WorkshopInventory.UPGRADE_START && slot < WorkshopInventory.UPGRADE_END) {
                return WorkshopAutomation.canInstall(kind, item);
            }
            return WorkshopInventory.acceptsElectrolyzerInput(slot, item);
        }
        if (kind == WorkshopKind.FLUID_SPREADER) {
            if (slot >= WorkshopInventory.UPGRADE_START && slot < WorkshopInventory.UPGRADE_END) {
                return WorkshopAutomation.canInstall(kind, item);
            }
            return slot == 0 && WorkshopInventory.acceptsSpreaderFluid(item);
        }
        if (kind == WorkshopKind.FLUID_RECYCLER) {
            if (slot >= WorkshopInventory.UPGRADE_START && slot < WorkshopInventory.UPGRADE_END) {
                return WorkshopAutomation.canInstall(kind, item);
            }
            return slot == 0 && WorkshopInventory.acceptsFluidRecyclerContainer(item);
        }
        if (kind == WorkshopKind.CLASSIC_CANNER && slot < 2) {
            return WorkshopPlans.acceptsClassicPair(item, inventory.getItem(1 - slot));
        }
        return slot >= 2
                || (kind != WorkshopKind.CANNER && kind != WorkshopKind.SOLID_CANNER)
                || WorkshopPlans.acceptsCanningInput(
                        kind, mode(), slot, item, inventory.getItem(1 - slot));
    }

    WorkshopLayout layout() {
        return layout;
    }

    /** Identifies the machine represented by this live native menu. */
    public String device() {
        return kind.path;
    }

    /** The original backdrop selected for this particular machine. */
    public String atlas() {
        return layout.atlas;
    }

    /** Native slot labels include controls and transfer roles specific to each workshop kind. */
    public Component slotLabel(int index) {
        if (index < 0 || index >= MACHINE_SLOTS) {
            return Component.empty();
        }
        if (kind == WorkshopKind.STEAM_TURBINE && index == 0) {
            return Component.translatable("item.mhera.steam_turbine");
        }
        if (index == 0
                && (kind == WorkshopKind.WIND_KINETIC || kind == WorkshopKind.WATER_KINETIC)) {
            return Component.translatable(
                    "gui.mhera.workshop.slot."
                            + (kind == WorkshopKind.WIND_KINETIC ? "wind_rotor" : "water_rotor"));
        }
        return Component.translatable("gui.mhera.workshop.slot." + role(index).key);
    }

    private Role role(int slot) {
        if (slot == WorkshopInventory.POWER_ITEM_SLOT) {
            if (kind.chargesItem()) return Role.CHARGE;
            return kind.dischargesItem() ? Role.DISCHARGE : Role.HIDDEN;
        }
        if (WorkshopInventory.componentBay(kind, slot)) {
            return kind == WorkshopKind.ELECTRIC_HEAT ? Role.COIL : Role.MOTOR;
        }
        if (kind == WorkshopKind.PATTERN_STORAGE) {
            return slot == WorkshopMatter.FIRST_PATTERN + Math.floorMod(get(Metric.CYCLES), 12)
                    ? Role.PATTERN
                    : Role.HIDDEN;
        }
        if (kind == WorkshopKind.UU_SCANNER) {
            boolean recorded = !inventory.getItem(WorkshopMatter.FIRST_PATTERN).isEmpty();
            if (slot == WorkshopMatter.FIRST_PATTERN || slot == 0) {
                return slot == 0
                        ? (recorded ? Role.HIDDEN : Role.INPUT)
                        : (recorded ? Role.PATTERN : Role.HIDDEN);
            }
        }
        if (kind == WorkshopKind.ORE_WASHER) {
            if (slot == WorkshopInventory.WASHER_WATER_SLOT) return Role.DRAIN;
            if (slot == WorkshopInventory.WASHER_CONTAINER_RETURN_SLOT) return Role.VESSEL_RETURN;
        }
        if (kind == WorkshopKind.BLAST_FURNACE && slot == WorkshopInventory.RETURN_SLOT) {
            return Role.RETURN;
        }
        if (kind == WorkshopKind.ELECTROLYZER) {
            if (slot == 0) return Role.DRAIN;
            if (slot >= 1 && slot <= 3) return Role.FILL;
            if (slot == WorkshopInventory.OUTPUT_START) return Role.RETURN;
            if (kind == WorkshopKind.FLUID_SPREADER) {
                if (slot == 0) return Role.DRAIN;
                if (slot == WorkshopInventory.OUTPUT_START) return Role.RETURN;
            }
            if (slot >= WorkshopInventory.OUTPUT_START + 1
                    && slot <= WorkshopInventory.OUTPUT_START + 3) {
                return Role.OUTPUT;
            }
        }
        if (kind == WorkshopKind.FLUID_SPREADER) {
            if (slot == 0) return Role.DRAIN;
            if (slot == WorkshopInventory.OUTPUT_START) return Role.RETURN;
        }
        if (kind == WorkshopKind.FLUID_RECYCLER) {
            if (slot == 0) return Role.DRAIN;
            if (slot == WorkshopInventory.RETURN_SLOT) return Role.RETURN;
        }
        if (slot >= WorkshopInventory.OUTPUT_START
                && slot < WorkshopInventory.OUTPUT_START + kind.outputSlots()) {
            return Role.OUTPUT;
        }
        if (slot >= WorkshopInventory.UPGRADE_START
                && slot < WorkshopInventory.UPGRADE_END
                && WorkshopAutomation.supported(kind)) {
            return Role.UPGRADE;
        }
        if (slot == WorkshopInventory.AUX_SLOT && kind.auxiliarySlot()) {
            return switch (kind) {
                case BLOCK_CUTTER -> Role.BLADE;
                case ELECTRIC_HEAT -> Role.COIL;
                case BLAST_FURNACE -> Role.AIR;
                default -> Role.HIDDEN;
            };
        }
        if (slot >= kind.inputs(get(Metric.MODE))
                && (slot != 1 || inventory.getItem(slot).isEmpty())) {
            return Role.HIDDEN;
        }
        return switch (kind) {
            case PUMP -> Role.FILL;
            case FLUID_BOTTLER -> slot == 0 ? Role.FILL : Role.DRAIN;
            case CANNER ->
                    slot == 1
                            ? Role.INPUT
                            : switch (mode()) {
                                case 1 -> Role.FILL;
                                case 2 -> Role.DRAIN;
                                default -> Role.CONTAINER;
                            };
            case CLASSIC_CANNER, SOLID_CANNER -> slot == 1 ? Role.CONTAINER : Role.INPUT;
            case UU_ASSEMBLY -> slot == 0 ? Role.TEMPLATE : Role.MATTER;
            case MASS_FABRICATOR, CLASSIC_MASS, MATTER_GENERATOR -> Role.SCRAP;
            case RADIOISOTOPE_HEAT -> Role.PELLET;
            case ELECTRIC_KINETIC -> Role.MOTOR;
            case WIND_KINETIC, WATER_KINETIC, STEAM_TURBINE -> Role.ROTOR;
            case SOLID_HEAT, FLUID_HEAT, SEMIFLUID -> Role.FUEL;
            default -> Role.INPUT;
        };
    }

    private static ContainerData live(WorkshopNode machine) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                var metric = Metric.values()[index / 2];
                int value =
                        switch (metric) {
                            case ENERGY -> (int) machine.energy;
                            case CAPACITY -> machine.energyCapacity();
                            case PROGRESS ->
                                    machine.kind == WorkshopKind.FLUID_RECYCLER
                                            ? machine.destroyedFluidMb
                                            : machine.kind == WorkshopKind.ELECTROLYZER
                                                            && machine.cycleDuration == 0
                                                    ? machine.progress / 2
                                                    : machine.progress;
                            case DURATION ->
                                    machine.kind == WorkshopKind.FLUID_RECYCLER
                                            ? FluidRecyclerLogic.FLUID_PER_SCRAP_MB
                                            : machine.cycleDuration > 0
                                                    ? machine.cycleDuration
                                                    : machine.kind.duration;
                            case HEAT -> machine.heat;
                            case ACTIVE ->
                                    machine.getBlockState().getValue(WorkshopBlock.ACTIVE) ? 1 : 0;
                            case MODE -> machine.mode;
                            case CYCLES -> machine.cycles;
                            case KINETIC ->
                                    machine.isKineticSource()
                                            ? machine.currentKineticOutput()
                                            : machine.auxiliaryUnits;
                            case WIND_STRENGTH ->
                                    machine.kind == WorkshopKind.WIND_KINETIC
                                                    && machine.getLevel()
                                                            instanceof ServerLevel level
                                            ? WorkshopKinetic.windStrength(
                                                    machine,
                                                    level,
                                                    WorkshopBlock.direction(
                                                            machine.getBlockState()))
                                            : 0;
                            case PRODUCT -> WorkshopPlatform.previewItemId(machine.preview);
                            case IN_FLUID -> WorkshopPlatform.previewFluidId(machine.inlet.id);
                            case IN_AMOUNT -> machine.inlet.amount;
                            case OUT_FLUID ->
                                    WorkshopPlatform.previewFluidId(
                                            WorkshopCokeKiln.displayedOutlet(machine).id);
                            case OUT_AMOUNT -> WorkshopCokeKiln.displayedOutlet(machine).amount;
                            case BY_FLUID -> WorkshopPlatform.previewFluidId(machine.byproduct.id);
                            case BY_AMOUNT -> machine.byproduct.amount;
                            case TERT_FLUID -> WorkshopPlatform.previewFluidId(machine.tertiary.id);
                            case TERT_AMOUNT -> machine.tertiary.amount;
                            case FACE_ROUTING ->
                                    machine.kind == WorkshopKind.ELECTROLYZER
                                            ? machine.faceRouting.pack()
                                            : ElectrolyzerFaceRouting.DEFAULT_PACKED;
                            case FACING ->
                                    WorkshopBlock.direction(machine.getBlockState())
                                            .get3DDataValue();
                            case TIER -> machine.energyTier();
                            case HEAT_OUTPUT -> machine.currentHeatOutput();
                            case HEAT_MAX -> machine.maxHeatOutput();
                            case HEATER_COILS -> machine.installedHeaterCoils();
                            case STIRLING_PENDING -> machine.stirlingPendingTenths;
                        };
                return index % 2 == 0 ? value & 0xffff : value >>> 16;
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return DATA_SIZE;
            }
        };
    }

    private int get(Metric metric) {
        int index = metric.ordinal() * 2;
        return data.get(index + 1) << 16 | data.get(index) & 0xffff;
    }

    /** Returns the whole FE currently stored in the main buffer. */
    public int energy() {
        return get(Metric.ENERGY);
    }

    public int capacity() {
        return get(Metric.CAPACITY);
    }

    int stirlingPendingTenths() {
        return get(Metric.STIRLING_PENDING);
    }

    boolean fabricatesMatter() {
        return WorkshopMatter.massFabricator(kind);
    }

    /** Work toward the next output, in credited FE for UU-Matter or ticks for timed recipes. */
    public int progress() {
        // The server already credits the amplifier to the synchronized energy buffer.
        return fabricatesMatter()
                ? Math.min(energy(), WorkshopMatter.UU_ENERGY)
                : get(Metric.PROGRESS);
    }

    int progressTarget() {
        return fabricatesMatter() ? WorkshopMatter.UU_ENERGY : duration();
    }

    /** Recipe length in ticks, or zero for machines without a timed cycle. */
    public int duration() {
        return get(Metric.DURATION);
    }

    /** Deposits left by boiling ordinary water, reported only by the steam generator. */
    public int boilerScale() {
        return kind == WorkshopKind.STEAM_BOILER
                ? Math.min(get(Metric.CYCLES), WorkshopThermal.BOILER_SCALE_LIMIT)
                : 0;
    }

    public int heat() {
        return get(Metric.HEAT);
    }

    /** Live heat output in HU/t synchronized for heat generators and exchangers. */
    public int heatOutput() {
        return get(Metric.HEAT_OUTPUT);
    }

    /** Maximum available heat output in HU/t synchronized for heat generators and exchangers. */
    public int maxHeatOutput() {
        return get(Metric.HEAT_MAX);
    }

    /** Installed coil count synchronized for the Electric Heater. */
    public int heaterCoils() {
        return get(Metric.HEATER_COILS);
    }

    /** Whether this machine is a heat generator or heat exchanger. */
    public boolean heatSource() {
        return kind.heatSource();
    }

    public boolean active() {
        return get(Metric.ACTIVE) != 0;
    }

    int mode() {
        return get(Metric.MODE);
    }

    /** Kinetic KU/t synchronized to this machine menu. */
    public int motion() {
        return get(Metric.KINETIC);
    }

    boolean overWind() {
        return kind == WorkshopKind.WIND_KINETIC
                && motion() > 0
                && get(Metric.WIND_STRENGTH) > WindRotorMount.maxSafeWind(inventory.getItem(0));
    }

    int rotorDurability() {
        return WindRotorMount.maxDurability(inventory.getItem(0));
    }

    int rotorRemaining() {
        return Math.max(0, rotorDurability() - inventory.getItem(0).getDamageValue());
    }

    Component patternName() {
        for (int slot = WorkshopMatter.FIRST_PATTERN;
                slot < WorkshopMatter.FIRST_PATTERN + 12;
                slot++) {
            if (slots.get(slot).isActive() && !inventory.getItem(slot).isEmpty()) {
                return inventory.getItem(slot).getHoverName();
            }
        }
        return Component.translatable("gui.mhera.workshop.empty");
    }

    /** Synchronized Fluid Spreader operational status. */
    public FluidSpreaderLogic.Status spreaderStatus() {
        return FluidSpreaderLogic.Status.byCode(get(Metric.KINETIC));
    }

    /** Returns a translated live recipe product or idle state. */
    public Component job() {
        if (fabricatesMatter()) {
            return Component.translatable(
                    kind == WorkshopKind.MATTER_GENERATOR
                            ? "gui.mhera.workshop.matter_liquid"
                            : "gui.mhera.workshop.matter_solid");
        }
        if (kind == WorkshopKind.FLUID_SPREADER) {
            return Component.translatable(
                    "gui.mhera.workshop." + spreaderStatus().translationSuffix());
        }
        if (kind == WorkshopKind.REPLICATOR && mode() == 0) return controlLabel();
        int result = get(Metric.PRODUCT);
        if (result != 0) {
            return Component.translatable(
                    "gui.mhera.workshop.job", WorkshopPlatform.previewItem(result).getHoverName());
        }
        return Component.translatable(
                active() ? "gui.mhera.workshop.running" : "gui.mhera.workshop.waiting");
    }

    /** Whether this menu represents the industrial fluid Electrolyzer. */
    public boolean isElectrolyzer() {
        return kind == WorkshopKind.ELECTROLYZER;
    }

    /** Synchronized six-face fluid routing state for the industrial Electrolyzer. */
    public ElectrolyzerFaceRouting electrolyzerRouting() {
        return ElectrolyzerFaceRouting.fromPacked(get(Metric.FACE_ROUTING));
    }

    /** Synchronized world facing direction of this placed workshop machine. */
    public Direction facing() {
        int raw = get(Metric.FACING);
        if (raw < 0 || raw >= 6 || (!kind.sixDirections() && raw < 2)) {
            return Direction.NORTH;
        }
        return Direction.from3DDataValue(raw);
    }

    /** Number and contents of the visibly distinct tanks in this machine. */
    public TankReadout tank(int row) {
        return switch (row) {
            case 0 ->
                    new TankReadout(
                            switch (kind) {
                                case STEAM_TURBINE -> "turbine_inlet";
                                case STIRLING_KINETIC -> "stirling_cold";
                                default -> kind.singleTank() ? "tank" : "intake";
                            },
                            kind.inputVolume(),
                            get(Metric.IN_AMOUNT),
                            WorkshopPlatform.previewFluid(get(Metric.IN_FLUID)));
            case 1 ->
                    new TankReadout(
                            switch (kind) {
                                case STEAM_TURBINE -> "turbine_water";
                                case STIRLING_KINETIC -> "stirling_hot";
                                default -> "fluid_out";
                            },
                            kind == WorkshopKind.COKE_KILN
                                    ? WorkshopKind.COKE_GRATE.outputVolume()
                                    : kind.singleTank() ? 0 : kind.outputVolume(),
                            get(Metric.OUT_AMOUNT),
                            WorkshopPlatform.previewFluid(get(Metric.OUT_FLUID)));
            case 2 ->
                    new TankReadout(
                            kind == WorkshopKind.STEAM_TURBINE
                                    ? "turbine_exhaust"
                                    : "fluid_byproduct",
                            kind.byproductVolume(),
                            get(Metric.BY_AMOUNT),
                            WorkshopPlatform.previewFluid(get(Metric.BY_FLUID)));
            case 3 ->
                    new TankReadout(
                            "fluid_tertiary",
                            kind.tertiaryVolume(),
                            get(Metric.TERT_AMOUNT),
                            WorkshopPlatform.previewFluid(get(Metric.TERT_FLUID)));
            default -> throw new IndexOutOfBoundsException(row);
        };
    }

    int tankFluid(int row) {
        return get(
                switch (row) {
                    case 0 -> Metric.IN_FLUID;
                    case 1 -> Metric.OUT_FLUID;
                    case 2 -> Metric.BY_FLUID;
                    case 3 -> Metric.TERT_FLUID;
                    default -> throw new IndexOutOfBoundsException(row);
                });
    }

    /** Visible tank role, maximum volume, actual volume and translated fluid type. */
    public record TankReadout(String role, int maximum, int amount, Component liquid) {}

    /** Whether to show the heat meter for heat-driven or heat-producing blocks. */
    public boolean heatMeter() {
        return kind.heatMeter();
    }

    /** Whether the screen has a server-authoritative control. */
    public boolean hasControl() {
        return kind.modes() > 1
                || kind == WorkshopKind.UU_SCANNER
                || kind == WorkshopKind.PATTERN_STORAGE;
    }

    /** Localized name of the selected mode or the separate graph action. */
    public Component controlLabel() {
        String action =
                switch (kind) {
                    case UU_SCANNER -> "record";
                    case PATTERN_STORAGE -> "next_pattern";
                    default -> kind.path + "." + get(Metric.MODE);
                };
        return Component.translatable("gui.mhera.workshop." + action);
    }

    @Override
    protected boolean clickDeviceButton(Player player, int action) {
        if (machine == null || !stillValid(player)) {
            return false;
        }
        if (kind == WorkshopKind.ELECTROLYZER) {
            return clickElectrolyzerButton(player, action);
        }
        if (kind == WorkshopKind.FLUID_SPREADER) {
            if (action == BTN_SPREADER_TANK_INTERACT) {
                return !player.isSpectator() && machine.interactSpreaderTank(player, false);
            }
            if (action == BTN_SPREADER_TANK_DUMP) {
                return !player.isSpectator() && machine.interactSpreaderTank(player, true);
            }
        }
        if (kind == WorkshopKind.FLUID_RECYCLER) {
            if (action == BTN_FLUID_RECYCLER_TANK_INTERACT) {
                return !player.isSpectator() && machine.interactFluidRecyclerTank(player, false);
            }
            if (action == BTN_FLUID_RECYCLER_TANK_DUMP) {
                return !player.isSpectator() && machine.interactFluidRecyclerTank(player, true);
            }
        }
        if (layout.controls.stream().noneMatch(control -> control.action() == action)) {
            return false;
        }
        if (kind == WorkshopKind.CANNER && action == 1) {
            if (!player.isSpectator()) {
                machine.swapTanks();
            }
            return true;
        }
        if (kind == WorkshopKind.REPLICATOR) {
            machine.selectMode(action - 1);
        } else if (kind.modes() > 1) {
            machine.cycleMode();
        } else if (machine.getLevel() instanceof ServerLevel level) {
            WorkshopMatter.recordOrSelect(machine, level, player, action == 1 ? -1 : 1);
        }
        return true;
    }

    private boolean clickElectrolyzerButton(Player player, int action) {
        if (player.isSpectator()) {
            return false;
        }
        if (action >= BTN_ELEC_ROLE_NEXT_BASE && action < BTN_ELEC_ROLE_NEXT_BASE + 6) {
            if (machine.faceRouting.cycleRole(action - BTN_ELEC_ROLE_NEXT_BASE, 1)) {
                machine.setChanged();
                MachineAccess.refresh(machine);
            }
            return true;
        }
        if (action >= BTN_ELEC_ROLE_PREV_BASE && action < BTN_ELEC_ROLE_PREV_BASE + 6) {
            if (machine.faceRouting.cycleRole(action - BTN_ELEC_ROLE_PREV_BASE, -1)) {
                machine.setChanged();
                MachineAccess.refresh(machine);
            }
            return true;
        }
        if (action >= BTN_ELEC_PUSH_TOGGLE_BASE && action < BTN_ELEC_PUSH_TOGGLE_BASE + 6) {
            if (machine.faceRouting.toggleAutoPush(action - BTN_ELEC_PUSH_TOGGLE_BASE)) {
                machine.setChanged();
                MachineAccess.refresh(machine);
            }
            return true;
        }
        if (action == BTN_ELEC_RESET_ROUTING) {
            if (!machine.faceRouting.isDefault()) {
                machine.faceRouting.resetDefaults();
                machine.setChanged();
                MachineAccess.refresh(machine);
            }
            return true;
        }
        if (action >= BTN_ELEC_TANK_INTERACT_BASE && action < BTN_ELEC_TANK_INTERACT_BASE + 4) {
            return machine.interactElectrolyzerTank(
                    player, action - BTN_ELEC_TANK_INTERACT_BASE, false);
        }
        if (action >= BTN_ELEC_TANK_DUMP_BASE && action < BTN_ELEC_TANK_DUMP_BASE + 4) {
            return machine.interactElectrolyzerTank(player, action - BTN_ELEC_TANK_DUMP_BASE, true);
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return machine == null
                || inventory.stillValid(player)
                        && (kind != WorkshopKind.COKE_KILN || WorkshopCokeKiln.complete(machine));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        var source = slots.get(index);
        if (!source.hasItem() || !source.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        var current = source.getItem();
        var old = current.copy();
        if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(current, MACHINE_SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!insertIntoWorkshop(current)) {
            return ItemStack.EMPTY;
        }
        if (current.isEmpty()) {
            source.set(ItemStack.EMPTY);
        } else {
            source.setChanged();
        }
        source.onTake(player, current);
        return old;
    }

    private boolean insertIntoWorkshop(ItemStack stack) {
        int powerItem = WorkshopInventory.POWER_ITEM_SLOT;
        if (slots.get(powerItem).mayPlace(stack)
                && moveItemStackTo(stack, powerItem, powerItem + 1, false)) {
            return true;
        }
        if (WorkshopInventory.componentBay(kind, 0)) {
            return moveItemStackTo(stack, 0, WorkshopInventory.COMPONENT_BAYS, false);
        }
        if (kind == WorkshopKind.ORE_WASHER) {
            int tankSlot = WorkshopInventory.WASHER_WATER_SLOT;
            if (slots.get(tankSlot).mayPlace(stack)
                    && moveItemStackTo(stack, tankSlot, tankSlot + 1, false)) {
                return true;
            }
        }

        if (slots.get(WorkshopInventory.UPGRADE_START).mayPlace(stack)
                && moveItemStackTo(
                        stack,
                        WorkshopInventory.UPGRADE_START,
                        WorkshopInventory.UPGRADE_END,
                        false)) {
            return true;
        }
        if (kind.auxiliarySlot()
                && slots.get(WorkshopInventory.AUX_SLOT).mayPlace(stack)
                && moveItemStackTo(
                        stack, WorkshopInventory.AUX_SLOT, WorkshopInventory.AUX_SLOT + 1, false)) {
            return true;
        }
        if (kind == WorkshopKind.ELECTROLYZER) {
            if (slots.get(0).mayPlace(stack) && moveItemStackTo(stack, 0, 1, false)) {
                return true;
            }
            for (int slot = 1; slot <= 3; slot++) {
                if (slots.get(slot).mayPlace(stack)
                        && moveItemStackTo(stack, slot, slot + 1, false)) {
                    return true;
                }
            }
            return false;
        }
        int inputs = kind.inputs(get(Metric.MODE));
        if (kind == WorkshopKind.CANNER || kind == WorkshopKind.SOLID_CANNER) {
            for (int slot = 0; slot < inputs; slot++) {
                if (slots.get(slot).mayPlace(stack)
                        && moveItemStackTo(stack, slot, slot + 1, false)) return true;
            }
            return false;
        }
        return inputs > 0
                && (kind != WorkshopKind.ORE_WASHER
                                && kind != WorkshopKind.BLAST_FURNACE
                                && kind != WorkshopKind.FLUID_SPREADER
                                && kind != WorkshopKind.FLUID_RECYCLER
                        || slots.get(0).mayPlace(stack))
                && moveItemStackTo(stack, 0, inputs, false);
    }

    private enum Metric {
        ENERGY,
        CAPACITY,
        PROGRESS,
        DURATION,
        HEAT,
        ACTIVE,
        MODE,
        CYCLES,
        KINETIC,
        PRODUCT,
        IN_FLUID,
        IN_AMOUNT,
        OUT_FLUID,
        OUT_AMOUNT,
        BY_FLUID,
        BY_AMOUNT,
        TERT_FLUID,
        TERT_AMOUNT,
        FACE_ROUTING,
        FACING,
        TIER,
        HEAT_OUTPUT,
        HEAT_MAX,
        HEATER_COILS,
        STIRLING_PENDING,
        WIND_STRENGTH
    }

    private enum Role {
        HIDDEN("hidden", false),
        INPUT("input", true),
        CONTAINER("container", true),
        OUTPUT("output", false),
        FILL("fill", true),
        DRAIN("drain", true),
        CHARGE("charge", true),
        DISCHARGE("discharge", true),
        RETURN("return", false),
        VESSEL_RETURN("container_return", false),
        COIL("coil", true),
        UPGRADE("upgrade", true),
        BLADE("blade", true),
        AIR("air", true),
        SCRAP("scrap", true),
        PELLET("pellet", true),
        MOTOR("motor", true),
        ROTOR("rotor", true),
        FUEL("fuel", true),
        MATTER("matter", true),
        TEMPLATE("template", true),
        PATTERN("pattern", false);

        final String key;
        final boolean insertable;

        Role(String key, boolean insertable) {
            this.key = key;
            this.insertable = insertable;
        }
    }
}
