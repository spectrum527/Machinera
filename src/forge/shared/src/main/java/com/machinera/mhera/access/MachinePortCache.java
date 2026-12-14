package com.machinera.mhera.access;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

/** Holds Forge's invalidation tokens for the actual machine and physical side. */
public final class MachinePortCache {
    private final BlockEntity owner;
    private final Map<Direction, LazyOptional<IItemHandler>> inventories = new HashMap<>();
    private final Map<Direction, LazyOptional<IFluidHandler>> tanks = new HashMap<>();

    private final Map<Direction, LazyOptional<net.minecraftforge.energy.IEnergyStorage>> energy =
            new HashMap<>();

    /** Cached energy view for the requested physical side. */
    public LazyOptional<net.minecraftforge.energy.IEnergyStorage> energy(Direction face) {
        var present = energy.get(face);
        if (present != null) return present;
        var view = MachinePorts.energy(owner, face);
        if (view == null) return LazyOptional.empty();
        return energy.computeIfAbsent(face, key -> LazyOptional.of(() -> view));
    }

    /** Starts an empty cache, including an independent entry for unsided requests. */
    public MachinePortCache(BlockEntity owner) {
        this.owner = owner;
    }

    /** Returns an invalidatable native inventory view. */
    public LazyOptional<IItemHandler> item(Direction face, Supplier<IItemHandler> factory) {
        if (!MachineAccess.connects(owner, face)) return LazyOptional.empty();
        return inventories.computeIfAbsent(
                face, key -> LazyOptional.of(() -> MachinePorts.item(owner, key, factory.get())));
    }

    /** Returns an invalidatable native fluid view. */
    public LazyOptional<IFluidHandler> fluid(Direction face, Supplier<IFluidHandler> factory) {
        if (!MachineAccess.connects(owner, face)) return LazyOptional.empty();
        return tanks.computeIfAbsent(
                face, key -> LazyOptional.of(() -> MachinePorts.fluid(owner, key, factory.get())));
    }

    /** Invalidates inventory and tank listeners and energy listeners. */
    public void invalidate() {
        var previousEnergy = java.util.List.copyOf(energy.values());
        energy.clear();
        previousEnergy.forEach(LazyOptional::invalidate);
        var previousItems = java.util.List.copyOf(inventories.values());
        var previousFluids = java.util.List.copyOf(tanks.values());
        inventories.clear();
        tanks.clear();
        previousItems.forEach(LazyOptional::invalidate);
        previousFluids.forEach(LazyOptional::invalidate);
    }
}
