package com.machinera.mhera.power;

import com.machinera.mhera.content.ProcessingUpgrades;
import com.machinera.mhera.energy.graph.PacketBudget;
import com.machinera.mhera.world.MachineAutomation;
import java.util.List;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Lightweight composition helper for Era-ecosystem addon machine block entities, encapsulating EU
 * network attachment, tick liveness tracking, upgrade math, redstone suppression, and automation
 * transfers without inheritance coupling.
 */
public final class EraMachineSupport {
    private boolean connected;
    private long lastTick = Long.MIN_VALUE;

    /** Connects {@code machine} to Machinera's world energy graph if not already connected. */
    public <T extends BlockEntity & WorldPowerPort> void connect(T machine) {
        if (machine == null || connected) {
            return;
        }
        WorldEnergy.connect(machine);
        connected = true;
    }

    /** Disconnects {@code machine} from Machinera's world energy graph and resets tick state. */
    public <T extends BlockEntity & WorldPowerPort> void disconnect(T machine) {
        if (machine != null && connected) {
            WorldEnergy.disconnect(machine);
        }
        connected = false;
        lastTick = Long.MIN_VALUE;
    }

    /** Marks {@code level}'s current game time as ticked by the owning machine. */
    public void markTicked(ServerLevel level) {
        if (level != null) {
            lastTick = level.getGameTime();
        }
    }

    /**
     * Returns {@code true} if {@code owner} is active and ticked on {@code level}'s current tick.
     */
    public boolean ranThisTick(BlockEntity owner, ServerLevel level) {
        return owner != null
                && level != null
                && !owner.isRemoved()
                && owner.getLevel() == level
                && lastTick == level.getGameTime();
    }

    /** Creates an {@link EuBuffer.Reading} snapshot for HUD probes. */
    public static EuBuffer.Reading bufferedEu(double stored, double capacity) {
        return new EuBuffer.Reading(Math.max(0.0, stored), Math.max(0.0, capacity));
    }

    /** Counts standard processing upgrades (including registered addon equivalents). */
    public static ProcessingUpgrades upgrades(List<ItemStack> upgradeStacks) {
        return upgradeStacks == null || upgradeStacks.isEmpty()
                ? ProcessingUpgrades.NONE
                : MachineAutomation.installed(upgradeStacks);
    }

    /** Counts total items matching {@code upgradeId} across {@code upgradeStacks}. */
    public static int upgradeCount(List<ItemStack> upgradeStacks, String upgradeId) {
        return MachineAutomation.countUpgrade(upgradeStacks, upgradeId);
    }

    /**
     * Computes operating statistics including both standard upgrades and registered addon
     * modifiers.
     */
    public static ProcessingUpgrades.Stats stats(
            int baseDuration,
            int baseEnergy,
            int reserve,
            int baseTier,
            List<ItemStack> upgradeStacks) {
        if (upgradeStacks == null || upgradeStacks.isEmpty()) {
            return ProcessingUpgrades.NONE.stats(baseDuration, baseEnergy, reserve, baseTier);
        }
        ProcessingUpgrades installed = MachineAutomation.installed(upgradeStacks);
        return installed.stats(
                baseDuration,
                baseEnergy,
                reserve,
                baseTier,
                id -> MachineAutomation.countUpgrade(upgradeStacks, id));
    }

    /** Computes effective packet EU/t limit for {@code baseTier} plus installed transformers. */
    public static double packetLimit(int baseTier, List<ItemStack> upgradeStacks) {
        int tier = Math.max(1, baseTier + upgrades(upgradeStacks).transformers());
        return PacketBudget.packetSize(tier);
    }

    /**
     * Checks whether the machine at {@code pos} is redstone-suppressed, accounting for any
     * installed {@code mhera:redstone_inverter_upgrade}.
     */
    public static boolean isRedstoneSuppressed(
            ServerLevel level, BlockPos pos, List<ItemStack> upgradeStacks) {
        return MachineAutomation.isRedstoneSuppressed(level, pos, upgradeStacks);
    }

    /** Executes multi-slot ejector/pulling upgrades via {@link MachineAutomation}. */
    public static boolean transferItems(
            ServerLevel level,
            BlockPos pos,
            Container inventory,
            int[] inputSlots,
            int[] outputSlots,
            List<ItemStack> upgradeStacks,
            BiPredicate<Integer, ItemStack> validInput) {
        return MachineAutomation.transfer(
                level, pos, inventory, inputSlots, outputSlots, upgradeStacks, validInput);
    }

    /** Executes fluid ejector/pulling upgrades via {@link MachineAutomation}. */
    public static boolean transferFluids(
            ServerLevel level,
            BlockPos pos,
            List<ItemStack> upgradeStacks,
            MachineAutomation.FluidTransferTarget target) {
        return MachineAutomation.transferFluids(level, pos, upgradeStacks, target);
    }
}
