package com.machinera.mhera.power;

import com.machinera.mhera.energy.graph.EnergyGraph.Ports;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * The loaded-side EU service supplied by a native Machinera block entity. Units are EU and EU per
 * packet.
 */
public interface WorldPowerPort {
    /** Native coordinate in the owner's level. */
    BlockPos getBlockPos();

    /** Whether this entity has left its level. */
    boolean isRemoved();

    /** True only when the installed block entity was ticking in the current server tick. */
    boolean ranThisTick(ServerLevel level);

    /** Oriented input/output faces; a device cannot bridge a conductor path. */
    Ports energyPorts();

    /** Whether the device can act as a source in its current mode. */
    default boolean source() {
        return !energyPorts().outputs().isEmpty();
    }

    /** Energy offered in a single packet from the current buffer. */
    default double offer() {
        return 0;
    }

    /** Number of budgeted packets for this source in this tick, before any EU is transferred. */
    default int packetsPerTick() {
        return 1;
    }

    /** Commits the source debit, including path loss. */
    default double draw(double requested) {
        return 0;
    }

    /** Commits and returns the amount actually accepted from one packet. */
    default double receive(double offered) {
        return 0;
    }

    /** Maximum rated input packet used by the world's overload rule. */
    default double packetLimit() {
        return Double.POSITIVE_INFINITY;
    }

    /** Whether this endpoint acts as a pass-through conductor in the EU network graph. */
    default boolean conducts() {
        return false;
    }

    /** Per-block EU line loss applied when {@link #conducts()} returns {@code true}. */
    default double lineLoss() {
        return 0;
    }

    /** Whether this conductor shocks nearby living entities while carrying power. */
    default boolean exposedConductor() {
        return false;
    }

    /**
     * Optional overload hook invoked when an arrived packet exceeds {@link #packetLimit()} and
     * overvoltage explosions are enabled.
     *
     * @return {@code true} if this endpoint handled the overload itself; {@code false} (default,
     *     zero-value safe for dynamic proxies) to run Machinera's standard {@link
     *     WorldEnergy#defaultOverload(ServerLevel, BlockPos)} explosion
     */
    default boolean onOverload(ServerLevel level, double arrivedVoltage) {
        return false;
    }

    /**
     * Whether this node is a passive (non-ticking) network participant that should join EU
     * settlement without reporting {@link #ranThisTick(ServerLevel)} as {@code true}. Defaults to
     * {@code false} (zero-value safe for dynamic proxies).
     */
    default boolean passiveNetworkNode() {
        return false;
    }
}
