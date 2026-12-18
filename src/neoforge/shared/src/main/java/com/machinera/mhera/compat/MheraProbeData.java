package com.machinera.mhera.compat;

import com.machinera.mhera.content.FluidRecyclerLogic;
import com.machinera.mhera.industrial.WorkshopNode;
import com.machinera.mhera.logistics.FluidContents;
import com.machinera.mhera.logistics.FluidContentsProvider;
import com.machinera.mhera.logistics.TransportNode;
import com.machinera.mhera.power.EuBuffer;
import com.machinera.mhera.power.PowerOutputProvider;
import com.machinera.mhera.power.WorldHeatSource;
import com.machinera.mhera.power.WorldKineticSource;
import com.machinera.mhera.power.WorldPowerPort;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared server-to-client telemetry serialization for Machinera and Era-addon blocks and electric
 * vehicles, consumed by Jade and WTHIT without linking any optional mod APIs.
 */
final class MheraProbeData {
    private static final String PRESENT = "mhera_probe";
    private static final String EU_STORED = "mhera_eu";
    private static final String EU_CAP = "mhera_eu_cap";
    private static final String CONDUCTOR = "mhera_cable";
    private static final String OUTPUT = "mhera_out";
    private static final String HAS_OUTPUT = "mhera_has_out";
    private static final String HEAT_OUT = "mhera_heat_out";
    private static final String HEAT_MAX = "mhera_heat_max";
    private static final String HAS_HEAT_OUT = "mhera_has_heat_out";
    private static final String KINETIC_OUT = "mhera_kinetic_out";
    private static final String HAS_KINETIC_OUT = "mhera_has_kinetic_out";
    private static final String FLUIDS = "mhera_fluids";
    private static final String HAS_FLUID_RECYCLER = "mhera_has_fluid_recycler";
    private static final String DESTROYED_FLUID = "mhera_destroyed_fluid_mb";
    private static final String ENTITY_BOAT = "mhera_boat";
    private static final String HAS_BATTERY = "mhera_has_bat";
    private static final String BATTERY_NAME = "mhera_bat_name";

    private MheraProbeData() {}

    static void writeBlock(
            CompoundTag tag, ServerLevel level, BlockState state, BlockEntity device) {
        boolean any = false;
        if (device instanceof EuBuffer buffer) {
            var reading = buffer.bufferedEu();
            if (reading.capacity() > 0) {
                tag.putDouble(EU_STORED, reading.stored());
                tag.putDouble(EU_CAP, reading.capacity());
                any = true;
            }
        }
        if ((state != null && TopHost.isCable(state))
                || (device instanceof WorldPowerPort port && port.conducts())) {
            tag.putBoolean(CONDUCTOR, true);
            any = true;
        }
        var fluidList = new ListTag();
        if (device instanceof FluidContentsProvider fluids) {
            fluids.fluidContents().forEach(c -> addFluid(fluidList, c));
        } else if (device instanceof TransportNode transport) {
            transport.fluidContents().ifPresent(c -> addFluid(fluidList, c));
        }
        if (device instanceof PowerOutputProvider powerOut) {
            powerOut.displayedEuOutput(level)
                    .ifPresent(
                            out -> {
                                tag.putBoolean(HAS_OUTPUT, true);
                                tag.putDouble(OUTPUT, out);
                            });
            if (ProbeNbt.getBoolean(tag, HAS_OUTPUT)) any = true;
        }
        if (device instanceof WorldHeatSource heat && heat.isHeatSource()) {
            tag.putBoolean(HAS_HEAT_OUT, true);
            tag.putInt(HEAT_OUT, heat.currentHeatOutput());
            tag.putInt(HEAT_MAX, heat.maxHeatOutput());
            any = true;
        }
        if (device instanceof WorldKineticSource kinetic && kinetic.isKineticSource()) {
            tag.putBoolean(HAS_KINETIC_OUT, true);
            tag.putInt(KINETIC_OUT, kinetic.currentKineticOutput());
            any = true;
        }
        if (!fluidList.isEmpty()) {
            tag.put(FLUIDS, fluidList);
            any = true;
        }
        if (device instanceof WorkshopNode node && node.isFluidRecycler()) {
            tag.putBoolean(HAS_FLUID_RECYCLER, true);
            tag.putInt(DESTROYED_FLUID, node.destroyedFluidMb());
            any = true;
        }
        if (any) {
            tag.putBoolean(PRESENT, true);
        }
    }

    static List<Component> readBlock(CompoundTag tag) {
        if (tag == null || !ProbeNbt.getBoolean(tag, PRESENT)) return List.of();
        var lines = new ArrayList<Component>();
        double cap = ProbeNbt.getDouble(tag, EU_CAP);
        if (cap > 0) {
            lines.add(
                    Component.translatable(
                            "top.mhera.energy", eu(ProbeNbt.getDouble(tag, EU_STORED)), eu(cap)));
        }
        if (ProbeNbt.getBoolean(tag, CONDUCTOR)) {
            lines.add(Component.translatable("top.mhera.conductor"));
        }
        for (var entry : ProbeNbt.getCompounds(tag, FLUIDS)) {
            lines.add(
                    Component.translatable(
                            "top.mhera.fluid",
                            ProbeNbt.getString(entry, "name"),
                            ProbeNbt.getInt(entry, "amount"),
                            ProbeNbt.getInt(entry, "cap")));
        }
        if (ProbeNbt.getBoolean(tag, HAS_OUTPUT)) {
            lines.add(
                    Component.translatable(
                            "top.mhera.output", eu(ProbeNbt.getDouble(tag, OUTPUT))));
        }
        if (ProbeNbt.getBoolean(tag, HAS_HEAT_OUT)) {
            lines.add(
                    Component.translatable(
                            "top.mhera.heat_output",
                            ProbeNbt.getInt(tag, HEAT_OUT),
                            ProbeNbt.getInt(tag, HEAT_MAX)));
        }
        if (ProbeNbt.getBoolean(tag, HAS_KINETIC_OUT)) {
            lines.add(
                    Component.translatable(
                            "top.mhera.kinetic_output", ProbeNbt.getInt(tag, KINETIC_OUT)));
        }
        if (ProbeNbt.getBoolean(tag, HAS_FLUID_RECYCLER)) {
            lines.add(
                    Component.translatable(
                            "top.mhera.fluid_recycler_progress",
                            ProbeNbt.getInt(tag, DESTROYED_FLUID),
                            FluidRecyclerLogic.FLUID_PER_SCRAP_MB));
        }
        return lines;
    }

    static void writeEntity(CompoundTag tag, Entity entity) {
        if (!TopHost.electricBoat(entity)) return;
        tag.putBoolean(ENTITY_BOAT, true);
        var pack = TopHost.riderBattery(entity);
        if (!pack.isEmpty()) {
            tag.putBoolean(HAS_BATTERY, true);
            tag.putString(BATTERY_NAME, pack.getHoverName().getString());
            tag.putDouble(EU_STORED, TopHost.stored(pack));
            tag.putDouble(EU_CAP, TopHost.capacity(pack));
        }
    }

    static List<Component> readEntity(CompoundTag tag) {
        if (tag == null || !ProbeNbt.getBoolean(tag, ENTITY_BOAT)) return List.of();
        if (!ProbeNbt.getBoolean(tag, HAS_BATTERY)) {
            return List.of(Component.translatable("top.mhera.no_rider_battery"));
        }
        return List.of(
                Component.translatable(
                        "top.mhera.rider_battery",
                        ProbeNbt.getString(tag, BATTERY_NAME),
                        eu(ProbeNbt.getDouble(tag, EU_STORED)),
                        eu(ProbeNbt.getDouble(tag, EU_CAP))));
    }

    private static void addFluid(ListTag list, FluidContents contents) {
        var entry = new CompoundTag();
        entry.putString("name", contents.name().getString());
        entry.putInt("amount", contents.amount());
        entry.putInt("cap", contents.capacity());
        list.add(entry);
    }

    private static String eu(double amount) {
        if (!Double.isFinite(amount)) return "0";
        var display = new DecimalFormat("0.###", DecimalFormatSymbols.getInstance(Locale.ROOT));
        display.setRoundingMode(RoundingMode.HALF_UP);
        String digits = display.format(BigDecimal.valueOf(amount));
        return digits.equals("-0") ? "0" : digits;
    }
}
