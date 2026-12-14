package com.machinera.mhera.power;

import com.machinera.mhera.energy.graph.EnergyGraph.Ports;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Loaded directional FE endpoint. Bridge methods also use whole FE. */
public interface WorldPowerPort extends FeBuffer {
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

    /** Physical owner of the balance and the tick allowance. */
    default WorldPowerPort energyOwner() {
        return this;
    }

    @Override
    default long feStored() {
        return this instanceof EuBuffer b ? Math.max(0, (long) b.bufferedEu().stored()) : 0;
    }

    @Override
    default long feCapacity() {
        return this instanceof EuBuffer b ? Math.max(0, (long) b.bufferedEu().capacity()) : 0;
    }

    @Override
    default long maxReceive() {
        return 4096;
    }

    @Override
    default long maxExtract() {
        return Long.MAX_VALUE;
    }

    /** Additional limit on one face, sharing the same whole-device allowance. */
    default long faceLimit(net.minecraft.core.Direction side, boolean input) {
        return Long.MAX_VALUE;
    }

    @Override
    default long receiveFe(long amount, boolean simulate) {
        long room = feCapacity() - feStored();
        if (this instanceof EuBuffer bridge) {
            // A fractional generation credit still occupies space. Truncating the two
            // operands independently can make a 4,799.5 FE gap look like a whole cell.
            var reading = bridge.bufferedEu();
            room = Math.min(room, (long) Math.floor(reading.capacity() - reading.stored()));
        }
        long n = Math.max(0, Math.min(amount, room));
        return simulate || n == 0 ? n : (long) receive(n);
    }

    @Override
    default long extractFe(long amount, boolean simulate) {
        long n = Math.max(0, Math.min(amount, (long) offer()));
        return simulate || n == 0 ? n : (long) draw(n);
    }

    /** Available whole FE, after redstone and local controls. */
    default double offer() {
        return 0;
    }

    /** Commits a lossless debit. */
    default double draw(double requested) {
        return 0;
    }

    /** Commits and returns the amount actually accepted in FE. */
    default double receive(double offered) {
        return 0;
    }

    /** Whether this endpoint acts as a pass-through conductor in the FE network graph. */
    default boolean conducts() {
        return false;
    }

    /**
     * Whether this node is a passive (non-ticking) network participant that should join FE
     * settlement without reporting {@link #ranThisTick(ServerLevel)} as {@code true}. Defaults to
     * {@code false} (zero-value safe for dynamic proxies).
     */
    default boolean passiveNetworkNode() {
        return false;
    }
}
