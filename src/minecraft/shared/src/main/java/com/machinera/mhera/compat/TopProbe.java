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
import java.util.Locale;
import mcjty.theoneprobe.api.IProbeHitData;
import mcjty.theoneprobe.api.IProbeHitEntityData;
import mcjty.theoneprobe.api.IProbeInfo;
import mcjty.theoneprobe.api.IProbeInfoEntityProvider;
import mcjty.theoneprobe.api.IProbeInfoProvider;
import mcjty.theoneprobe.api.ITheOneProbe;
import mcjty.theoneprobe.api.ProbeMode;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

final class TopProbe {
    private TopProbe() {}

    static Void register(ITheOneProbe probe) {
        probe.registerProvider(new TopBlockProvider());
        probe.registerEntityProvider(new Entities());
        return null;
    }

    abstract static class Blocks implements IProbeInfoProvider {
        @Override
        public void addProbeInfo(
                ProbeMode mode,
                IProbeInfo info,
                Player player,
                Level level,
                BlockState state,
                IProbeHitData hit) {
            var pos = hit.getPos();
            if (!(level instanceof ServerLevel server) || !level.hasChunkAt(pos)) return;
            var device = level.getBlockEntity(pos);
            if (device instanceof EuBuffer buffer) {
                var reading = buffer.bufferedEu();
                if (reading.capacity() > 0) {
                    info.text(
                            Component.translatable(
                                    "top.mhera.energy",
                                    eu(reading.stored()),
                                    eu(reading.capacity())));
                }
            }
            if (TopHost.isCable(state)
                    || (device instanceof WorldPowerPort port && port.conducts())) {
                info.text(Component.translatable("top.mhera.conductor"));
            }
            if (device instanceof FluidContentsProvider fluids) {
                fluids.fluidContents().forEach(contents -> fluid(info, contents));
            } else if (device instanceof TransportNode transport) {
                transport.fluidContents().ifPresent(contents -> fluid(info, contents));
            }
            if (device instanceof PowerOutputProvider powerOut) {
                powerOut.displayedEuOutput(server)
                        .ifPresent(
                                output ->
                                        info.text(
                                                Component.translatable(
                                                        "top.mhera.output", eu(output))));
            }
            if (device instanceof WorldHeatSource heat && heat.isHeatSource()) {
                info.text(
                        Component.translatable(
                                "top.mhera.heat_output",
                                heat.currentHeatOutput(),
                                heat.maxHeatOutput()));
            }
            if (device instanceof WorldKineticSource kinetic && kinetic.isKineticSource()) {
                info.text(
                        Component.translatable(
                                "top.mhera.kinetic_output", kinetic.currentKineticOutput()));
            }
            if (device instanceof WorkshopNode node && node.isFluidRecycler()) {
                info.text(
                        Component.translatable(
                                "top.mhera.fluid_recycler_progress",
                                node.destroyedFluidMb(),
                                FluidRecyclerLogic.FLUID_PER_SCRAP_MB));
            }
        }
    }

    private static void fluid(IProbeInfo info, FluidContents contents) {
        info.text(
                Component.translatable(
                        "top.mhera.fluid",
                        contents.name(),
                        contents.amount(),
                        contents.capacity()));
    }

    private static String eu(double amount) {
        if (!Double.isFinite(amount)) return "0";
        var display = new DecimalFormat("0.###", DecimalFormatSymbols.getInstance(Locale.ROOT));
        display.setRoundingMode(RoundingMode.HALF_UP);
        String digits = display.format(BigDecimal.valueOf(amount));
        return digits.equals("-0") ? "0" : digits;
    }

    private static final class Entities implements IProbeInfoEntityProvider {
        @Override
        public String getID() {
            return "mhera:electric_entity";
        }

        @Override
        public void addProbeEntityInfo(
                ProbeMode mode,
                IProbeInfo info,
                Player player,
                Level level,
                Entity entity,
                IProbeHitEntityData hit) {
            if (!(level instanceof ServerLevel) || !TopHost.electricBoat(entity)) return;
            var pack = TopHost.riderBattery(entity);
            info.text(
                    pack.isEmpty()
                            ? Component.translatable("top.mhera.no_rider_battery")
                            : Component.translatable(
                                    "top.mhera.rider_battery",
                                    pack.getHoverName(),
                                    eu(TopHost.stored(pack)),
                                    eu(TopHost.capacity(pack))));
        }
    }
}
