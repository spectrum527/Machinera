package com.machinera.mhera.industrial;

import com.machinera.mhera.content.FluidFuelRegistry;
import com.machinera.mhera.content.ThermalProcessRegistry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** Thermal fluid processors and canonical fluid-tag equivalence checks shared across loaders. */
public final class WorkshopThermal {
    static final String WATER = "minecraft:water";
    static final String HOT_WATER = "mhera:hot_water";
    static final String DISTILLED = "mhera:distilled_water";
    static final String STEAM = "mhera:steam";
    static final String SUPERHEATED = "mhera:superheated_steam";
    private static final String BIOGAS = "mhera:biogas";
    private static final String HOT_COOLANT = "mhera:hot_coolant";
    private static final int EXCHANGER_MAX_HU = 100;
    static final int BOILER_SCALE_LIMIT = 10_000;
    private static final HeatExchange COOLANT_EXCHANGE = new HeatExchange("mhera:coolant", 1, 10);
    private static final HeatExchange WATER_EXCHANGE = new HeatExchange(WATER, 4, 1);

    private record HeatExchange(String output, int mbPerBatch, int huPerBatch) {}

    private record BlastGasCache(long revision, Set<String> exactIds, List<String> tags) {}

    private static volatile BlastGasCache blastGasCache;

    private WorkshopThermal() {}

    static boolean tick(WorkshopNode node, ServerLevel level) {
        boolean active;
        var facing = WorkshopBlock.direction(node.getBlockState());
        switch (node.kind) {
            case SEMIFLUID -> active = semifluid(node);
            case RADIOISOTOPE_HEAT -> {
                clearStaleHeatDelivery(node, level);
                active = pellets(node) > 0;
            }
            case FLUID_HEAT -> {
                clearStaleHeatDelivery(node, level);
                node.refillContainers(0, WorkshopInventory.OUTPUT_START);
                active = node.inlet.amount > 0;
            }
            case FERMENTER -> active = ferment(node, level, facing);
            case STEAM_BOILER -> active = boil(node, level, facing);
            case CONDENSER -> active = condense(node, level, facing);
            case STEAM_REPRESSURIZER -> active = repressurize(node, level, facing);
            case SOLAR_DISTILLER -> active = distill(node, level, facing);
            case HEAT_EXCHANGER -> {
                clearStaleHeatDelivery(node, level);
                WorkshopDevices.push(node, node.outlet, level, facing.getOpposite(), 1000);
                active = node.handledAt >= level.getGameTime() - 1 && node.auxiliaryUnits > 0;
            }
            default -> {
                return false;
            }
        }
        node.setActive(level, active);
        return true;
    }

    static boolean isWater(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, WATER, "minecraft:water", "c:water");
    }

    private static boolean isHotWater(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, HOT_WATER, "c:hot_water");
    }

    static boolean isDistilledWater(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, DISTILLED, "c:distilled_water");
    }

    static boolean isSteam(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, STEAM, "c:steam");
    }

    static boolean isSuperheatedSteam(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, SUPERHEATED, "c:superheated_steam");
    }

    static boolean isBiogas(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, BIOGAS, "c:biogas");
    }

    static boolean isCreosote(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, "mhera:creosote", "c:creosote");
    }

    static boolean isLava(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, "minecraft:lava", "minecraft:lava", "c:lava");
    }

    static boolean isPahoehoeLava(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, "mhera:pahoehoe_lava", "c:pahoehoe_lava");
    }

    static boolean isBiomass(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, "mhera:biomass", "c:biomass");
    }

    static boolean isCoolant(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, "mhera:coolant", "c:coolant");
    }

    static boolean isHotCoolant(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, HOT_COOLANT, "c:hot_coolant");
    }

    static boolean isAir(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, "mhera:air", "c:air");
    }

    static boolean isOxygen(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, WorkshopDevices.OXYGEN, "c:oxygen");
    }

    static boolean isHydrogen(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, WorkshopDevices.HYDROGEN, "c:hydrogen");
    }

    static boolean isBrine(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, "mhera:brine", "c:brine");
    }

    static boolean isSodiumHydroxide(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, "mhera:sodium_hydroxide", "c:sodium_hydroxide");
    }

    static boolean isChlorine(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, "mhera:chlorine", "c:chlorine");
    }

    static boolean isSodiumChlorideSolution(String fluid) {
        return WorkshopPlatform.fluidMatches(
                fluid, "mhera:sodium_chloride_solution", "c:sodium_chloride_solution");
    }

    static boolean isSodiumChlorateSolution(String fluid) {
        return WorkshopPlatform.fluidMatches(
                fluid, "mhera:sodium_chlorate_solution", "c:sodium_chlorate_solution");
    }

    static boolean isOrganicHerbicide(String fluid) {
        return WorkshopPlatform.fluidMatches(
                fluid, "mhera:organic_herbicide", "c:organic_herbicide");
    }

    static boolean isFertilizerSlurry(String fluid) {
        return WorkshopPlatform.fluidMatches(
                fluid, "mhera:fertilizer_slurry", "c:fertilizer_slurry");
    }

    static boolean isBlastGas(String fluid) {
        if (fluid == null || fluid.isEmpty()) {
            return false;
        }
        BlastGasCache cache = currentBlastGasCache();
        if (cache.exactIds().contains(fluid)) {
            return true;
        }
        if (cache.exactIds().contains("mhera:air") && isAir(fluid)) {
            return true;
        }
        if (cache.exactIds().contains(WorkshopDevices.OXYGEN) && isOxygen(fluid)) {
            return true;
        }
        if (cache.exactIds().contains(WorkshopDevices.HYDROGEN) && isHydrogen(fluid)) {
            return true;
        }
        for (String tag : cache.tags()) {
            if (WorkshopPlatform.fluidTagged(fluid, tag)) {
                return true;
            }
        }
        return false;
    }

    private static BlastGasCache currentBlastGasCache() {
        long rev = WorkshopRecipeRegistry.revision();
        BlastGasCache cache = blastGasCache;
        if (cache != null && cache.revision() == rev) {
            return cache;
        }
        var ids = new HashSet<String>();
        var tags = new ArrayList<String>();
        for (var recipe : WorkshopRecipes.forType(WorkshopRecipeRegistry.BLAST_FURNACE)) {
            String gas = WorkshopPlans.blastGasId(recipe);
            if (gas == null || gas.isEmpty()) {
                continue;
            }
            if (gas.startsWith("#")) {
                String tag = gas.substring(1);
                if (!tag.isEmpty() && !tags.contains(tag)) {
                    tags.add(tag);
                }
            } else {
                ids.add(gas);
            }
        }
        var rebuilt = new BlastGasCache(rev, Set.copyOf(ids), List.copyOf(tags));
        blastGasCache = rebuilt;
        return rebuilt;
    }

    static boolean isUuMatter(String fluid) {
        return WorkshopPlatform.fluidMatches(fluid, "mhera:uu_matter", "c:uu_matter");
    }

    /**
     * Checks whether {@code fluid} satisfies a machine or recipe's canonical {@code required} fluid
     * ID, either by exact match or via cross-loader common fluid tags.
     */
    public static boolean matchesCanonical(String fluid, String required) {
        if (fluid == null || fluid.isEmpty() || required == null || required.isEmpty()) {
            return false;
        }
        if (required.startsWith("#")) {
            return required.length() > 1
                    && WorkshopPlatform.fluidTagged(fluid, required.substring(1));
        }
        if (fluid.equals(required)) {
            return true;
        }
        return switch (required) {
            case WATER -> isWater(fluid);
            case HOT_WATER -> isHotWater(fluid);
            case DISTILLED -> isDistilledWater(fluid);
            case STEAM -> isSteam(fluid);
            case SUPERHEATED -> isSuperheatedSteam(fluid);
            case BIOGAS -> isBiogas(fluid);
            case "mhera:creosote" -> isCreosote(fluid);
            case "minecraft:lava" -> isLava(fluid);
            case "mhera:pahoehoe_lava" -> isPahoehoeLava(fluid);
            case "mhera:biomass" -> isBiomass(fluid);
            case "mhera:coolant" -> isCoolant(fluid);
            case HOT_COOLANT -> isHotCoolant(fluid);
            case "mhera:air" -> isAir(fluid);
            case "mhera:uu_matter" -> isUuMatter(fluid);
            case "mhera:construction_foam" ->
                    WorkshopPlatform.fluidMatches(
                            fluid, "mhera:construction_foam", "c:construction_foam");
            case WorkshopDevices.HYDROGEN -> isHydrogen(fluid);
            case WorkshopDevices.OXYGEN -> isOxygen(fluid);
            case "mhera:brine" -> isBrine(fluid);
            case "mhera:sodium_hydroxide" -> isSodiumHydroxide(fluid);
            case "mhera:chlorine" -> isChlorine(fluid);
            case "mhera:sodium_chloride_solution" -> isSodiumChlorideSolution(fluid);
            case "mhera:sodium_chlorate_solution" -> isSodiumChlorateSolution(fluid);
            case "mhera:organic_herbicide" -> isOrganicHerbicide(fluid);
            case "mhera:fertilizer_slurry" -> isFertilizerSlurry(fluid);
            default -> false;
        };
    }

    static boolean validFuel(WorkshopKind kind, String fluid) {
        if (fluid == null || fluid.isEmpty()) return false;
        if (kind == WorkshopKind.FLUID_HEAT) {
            return FluidFuelRegistry.findFluidHeat(
                            fluid, tag -> WorkshopPlatform.fluidTagged(fluid, tag))
                    != null;
        }
        return FluidFuelRegistry.findSemifluid(
                        fluid, tag -> WorkshopPlatform.fluidTagged(fluid, tag))
                != null;
    }

    private static boolean semifluid(WorkshopNode node) {
        node.refillContainers(0, WorkshopInventory.OUTPUT_START);
        if (node.inlet.amount <= 0) return false;
        var fuel =
                FluidFuelRegistry.findSemifluid(
                        node.inlet.id, tag -> WorkshopPlatform.fluidTagged(node.inlet.id, tag));
        if (fuel == null || node.inlet.amount < fuel.mbPerTick()) {
            return false;
        }
        int produced = fuel.euPerTick();
        if (node.energy + produced > node.kind.capacity) {
            return false;
        }
        node.inlet.drain(fuel.mbPerTick(), false);
        node.energy += produced;
        node.setChanged();
        return true;
    }

    private static int pellets(WorkshopNode node) {
        int pellets = 0;
        for (int slot = 0; slot < node.kind.inputs(node.mode); slot++) {
            if (WorkshopPlatform.itemId(node.inventory.getItem(slot)).equals("mhera:rtg_pellet")) {
                pellets++;
            }
        }
        return pellets;
    }

    private static void clearStaleHeatDelivery(WorkshopNode node, ServerLevel level) {
        if (node.handledAt < level.getGameTime() - 1 && node.auxiliaryUnits != 0) {
            node.auxiliaryUnits = 0;
        }
    }

    static int maxHeatOutput(WorkshopNode node) {
        return switch (node.kind) {
            case RADIOISOTOPE_HEAT ->
                    switch (pellets(node)) {
                        case 1 -> 2;
                        case 2 -> 4;
                        case 3 -> 10;
                        case 4 -> 20;
                        case 5 -> 30;
                        case 6 -> 40;
                        default -> 0;
                    };
            case FLUID_HEAT -> {
                if (node.inlet.amount <= 0) yield 0;
                var fuel =
                        FluidFuelRegistry.findFluidHeat(
                                node.inlet.id,
                                tag -> WorkshopPlatform.fluidTagged(node.inlet.id, tag));
                yield fuel == null || node.inlet.amount < fuel.mbPerTick() ? 0 : fuel.huPerTick();
            }
            case HEAT_EXCHANGER -> {
                int stored = Math.min(EXCHANGER_MAX_HU, Math.max(0, node.heat));
                int available = coolFluid(node.inlet, node.outlet, EXCHANGER_MAX_HU - stored, true);
                yield Math.min(EXCHANGER_MAX_HU, stored + available);
            }
            default -> 0;
        };
    }

    static int drawHeat(WorkshopNode node, ServerLevel level, int maximum) {
        long time = level.getGameTime();
        if (node.handledAt != time) {
            node.handledAt = time;
            node.auxiliaryUnits = 0;
        }
        int nativeHeat = maxHeatOutput(node);
        int offered = Math.max(0, Math.min(maximum, nativeHeat - node.auxiliaryUnits));
        if (offered > 0) {
            if (node.kind == WorkshopKind.FLUID_HEAT && node.auxiliaryUnits == 0) {
                var fuel =
                        FluidFuelRegistry.findFluidHeat(
                                node.inlet.id,
                                tag -> WorkshopPlatform.fluidTagged(node.inlet.id, tag));
                node.inlet.drain(fuel == null ? 1 : fuel.mbPerTick(), false);
            }
            node.auxiliaryUnits += offered;
            node.setChanged();
        }
        return offered;
    }

    private static boolean ferment(WorkshopNode node, ServerLevel level, Direction facing) {
        WorkshopDevices.push(node, node.outlet, level, facing.getOpposite(), 400);
        if (node.inlet.amount <= 0) {
            return false;
        }
        var recipe =
                ThermalProcessRegistry.findFermenter(
                        node.inlet.id, tag -> WorkshopPlatform.fluidTagged(node.inlet.id, tag));
        if (recipe == null
                || node.inlet.amount < recipe.inputMb()
                || node.outlet.fill(recipe.outputFluid(), recipe.outputMb(), true)
                        != recipe.outputMb()) {
            return false;
        }
        boolean hasByproduct =
                !recipe.byproductItemId().isEmpty()
                        && recipe.byproductCount() > 0
                        && recipe.byproductIntervalCycles() > 0;
        boolean fertilize = hasByproduct && node.cycles >= recipe.byproductIntervalCycles() - 1;
        var fertilizer =
                fertilize
                        ? WorkshopPlatform.stack(recipe.byproductItemId(), recipe.byproductCount())
                        : net.minecraft.world.item.ItemStack.EMPTY;
        if (fertilize && (fertilizer.isEmpty() || !node.canOutputTo(0, fertilizer))) {
            return false;
        }
        int obtained = WorkshopDevices.neighboringHeat(node, level, facing, 100);
        if (obtained <= 0) {
            return false;
        }
        node.heat += obtained;
        if (node.heat >= recipe.heatCost()) {
            node.heat -= recipe.heatCost();
            node.inlet.drain(recipe.inputMb(), false);
            node.outlet.fill(recipe.outputFluid(), recipe.outputMb(), false);
            if (hasByproduct) {
                node.cycles = (node.cycles + 1) % recipe.byproductIntervalCycles();
                if (fertilize) {
                    node.appendOutput(fertilizer);
                }
            }
        }
        node.setChanged();
        return true;
    }

    static int boilingThreshold(int mode) {
        return mode == 0 ? 20_000 : 60_000;
    }

    private static boolean boil(WorkshopNode node, ServerLevel level, Direction facing) {
        WorkshopDevices.push(node, node.outlet, level, facing.getOpposite(), 1000);
        int delivered = WorkshopDevices.neighboringHeat(node, level, facing, 100);
        int temperature =
                Math.min(100000, Math.max(0, node.heat + (delivered > 0 ? delivered : -1)));
        String gas = node.mode == 0 ? STEAM : SUPERHEATED;
        int threshold = boilingThreshold(node.mode);
        boolean producing =
                node.inlet.amount > 0
                        && temperature >= threshold
                        && node.outlet.fill(gas, 100, true) == 100
                        && node.cycles < BOILER_SCALE_LIMIT;
        int boilCost = node.mode == 0 ? 110 : 300;
        if (producing) {
            if (isWater(node.inlet.id) && !isDistilledWater(node.inlet.id)) {
                node.cycles++;
            }
            node.inlet.drain(1, false);
            node.outlet.fill(gas, 100, false);
            temperature = Math.max(0, temperature - boilCost);
        }
        if (node.heat != temperature || producing) {
            node.heat = temperature;
            node.setChanged();
        }
        return delivered > 0 || producing;
    }

    private static HeatExchange exchangeFor(String fluid) {
        // A tag supplied by a pack must not override either built-in fluid's heat yield.
        if (HOT_WATER.equals(fluid)) return WATER_EXCHANGE;
        if (HOT_COOLANT.equals(fluid)) return COOLANT_EXCHANGE;
        if (isHotCoolant(fluid)) return COOLANT_EXCHANGE;
        return isHotWater(fluid) ? WATER_EXCHANGE : null;
    }

    static boolean canExchange(String fluid) {
        return exchangeFor(fluid) != null;
    }

    // Preview and extraction use the same whole batches. Excess coolant heat stays in the buffer.
    static int coolFluid(
            WorkshopNode.Tank inlet, WorkshopNode.Tank outlet, int demand, boolean simulate) {
        if (demand <= 0 || inlet.amount == 0) return 0;
        var exchange = exchangeFor(inlet.id);
        if (exchange == null) return 0;
        int needed = (demand + exchange.huPerBatch - 1) / exchange.huPerBatch;
        int volume = Math.min(inlet.amount, needed * exchange.mbPerBatch);
        int batches = outlet.fill(exchange.output, volume, true) / exchange.mbPerBatch;
        if (!simulate && batches > 0) {
            int converted = batches * exchange.mbPerBatch;
            inlet.drain(converted, false);
            outlet.fill(exchange.output, converted, false);
        }
        return batches * exchange.huPerBatch;
    }

    static int exchangeHeat(WorkshopNode node, ServerLevel level, int maximum) {
        long tick = level.getGameTime();
        if (node.handledAt != tick) {
            node.handledAt = tick;
            node.auxiliaryUnits = 0;
        }
        int able = Math.min(maximum, EXCHANGER_MAX_HU - node.auxiliaryUnits);
        node.heat += coolFluid(node.inlet, node.outlet, able - node.heat, false);
        int heat = Math.min(able, node.heat);
        if (heat > 0) {
            node.heat -= heat;
            node.auxiliaryUnits += heat;
            node.setChanged();
        }
        return heat;
    }

    private static boolean distill(WorkshopNode node, ServerLevel level, Direction facing) {
        WorkshopDevices.push(node, node.outlet, level, facing, 1000);
        var sky = node.getBlockPos().above();
        if (node.inlet.amount == 0
                || node.outlet.fill(DISTILLED, 1, true) != 1
                || !level.dimensionType().hasSkyLight()
                || level.getSkyDarken() >= 4
                || !level.canSeeSky(sky)
                || level.isRainingAt(sky)) {
            return false;
        }
        if (++node.progress >= node.kind.duration) {
            node.inlet.drain(1, false);
            node.outlet.fill(DISTILLED, 1, false);
            node.progress = 0;
        }
        node.setChanged();
        return true;
    }

    private static boolean repressurize(WorkshopNode node, ServerLevel level, Direction facing) {
        WorkshopDevices.push(node, node.outlet, level, facing, 1000);
        int batch = Math.min(node.inlet.amount, 100);
        int ratio = isSuperheatedSteam(node.inlet.id) ? 2 : 1;
        if (batch <= 0
                || node.energy < node.kind.workingEu
                || node.outlet.fill(STEAM, batch * ratio, true) != batch * ratio) {
            return false;
        }
        node.inlet.drain(batch, false);
        node.outlet.fill(STEAM, batch * ratio, false);
        node.energy -= node.kind.workingEu;
        node.setChanged();
        return true;
    }

    private static boolean condense(WorkshopNode node, ServerLevel level, Direction facing) {
        WorkshopDevices.push(node, node.outlet, level, facing, 1000);
        if (node.energy < node.kind.workingEu
                || node.inlet.amount < 1000
                || node.outlet.fill(DISTILLED, 1, true) != 1) {
            return false;
        }
        node.inlet.drain(1000, false);
        node.outlet.fill(DISTILLED, 1, false);
        node.energy -= node.kind.workingEu;
        node.setChanged();
        return true;
    }
}
