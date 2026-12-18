package com.machinera.mhera.compat.wikiera;

import com.machinera.mhera.content.ChemicalReactionRecipe;
import com.machinera.mhera.content.ChemicalReactionRecipes;
import com.machinera.mhera.content.FluidFuelRegistry;
import com.machinera.mhera.content.FluidFuelRegistry.FluidHeatFuel;
import com.machinera.mhera.content.FluidFuelRegistry.SemifluidFuel;
import com.machinera.mhera.content.FluidRecyclerLogic;
import com.machinera.mhera.content.ProcessingMachine;
import com.machinera.mhera.content.ThermalProcessRegistry;
import com.machinera.mhera.content.ThermalProcessRegistry.ClassicElectrolyzerRecipe;
import com.machinera.mhera.content.ThermalProcessRegistry.CokeKilnRecipe;
import com.machinera.mhera.content.ThermalProcessRegistry.ElectrolyzerRecipe;
import com.machinera.mhera.content.ThermalProcessRegistry.FermenterRecipe;
import com.machinera.mhera.content.UuValues;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.machinera.mhera.industrial.WorkshopRecipe;
import com.machinera.mhera.industrial.WorkshopRecipeRegistry;
import com.machinera.mhera.logistics.CellFamily;
import com.wikiera.core.api.EraRecipeProvider;
import com.wikiera.core.model.WikiBlock;
import com.wikiera.core.model.WikiItemStack;
import com.wikiera.core.model.WikiMachineRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.world.item.ItemStack;

/**
 * Wikiera {@link EraRecipeProvider} Java SPI exposing Machinera's active (pruned) machine recipes
 * across all supported Forge and NeoForge targets, including Chemical Reaction Pool, Electrolyzer,
 * Fermenter, Blast Furnace, Coke Kiln, Classic Electrolyzer, Processing Machines, Workshop
 * Machines, Mass Fabricator amplifiers, UU Assembly Bench, and fluid generators.
 */
public final class MheraRecipeProvider implements EraRecipeProvider {
    private static final List<String> PROCESSING_MACHINES =
            List.of("macerator", "extractor", "compressor");

    private static final List<String> WORKSHOP_MACHINES =
            List.of(
                    WorkshopRecipeRegistry.METAL_FORMER_ROLLING,
                    WorkshopRecipeRegistry.METAL_FORMER_EXTRUDING,
                    WorkshopRecipeRegistry.METAL_FORMER_CUTTING,
                    WorkshopRecipeRegistry.ORE_WASHER,
                    WorkshopRecipeRegistry.CENTRIFUGE,
                    WorkshopRecipeRegistry.BLAST_FURNACE,
                    WorkshopRecipeRegistry.ALLOY_FURNACE,
                    WorkshopRecipeRegistry.BLOCK_CUTTER,
                    WorkshopRecipeRegistry.CANNER_BOTTLE,
                    WorkshopRecipeRegistry.CANNER_ENRICH);

    private static final Map<String, String> TAG_REPRESENTATIVES =
            Map.ofEntries(
                    Map.entry("ingots/iron", "minecraft:iron_ingot"),
                    Map.entry("ingots/gold", "minecraft:gold_ingot"),
                    Map.entry("alloying/copper", "minecraft:copper_ingot"),
                    Map.entry("alloying/iron", "minecraft:iron_ingot"),
                    Map.entry("alloying/gold", "minecraft:gold_ingot"),
                    Map.entry("alloying/bronze", "mhera:bronze_ingot"),
                    Map.entry("alloying/tin", "mhera:tin_ingot"),
                    Map.entry("alloying/mhera_tin", "mhera:tin_ingot"),
                    Map.entry("alloying/mekanism_tin", "mekanism:ingot_tin"),
                    Map.entry("alloying/thermal_tin", "thermal:tin_ingot"),
                    Map.entry("alloying/lead", "mhera:lead_ingot"),
                    Map.entry("alloying/nickel", "thermal:nickel_ingot"),
                    Map.entry("alloying/silver", "mhera:silver_ingot"),
                    Map.entry("alloying/ender_pearl", "minecraft:ender_pearl"),
                    Map.entry("plates/iron", "mhera:iron_plate"),
                    Map.entry("plates/bronze", "mhera:bronze_plate"),
                    Map.entry("plates/tin", "mhera:tin_plate"),
                    Map.entry("dusts/diamond", "mhera:diamond_dust"),
                    Map.entry("dusts/redstone", "minecraft:redstone"),
                    Map.entry("coal_coke", "mhera:coke"),
                    Map.entry("dusts/iron", "mhera:iron_dust"),
                    Map.entry("ores/iron", "minecraft:iron_ore"),
                    Map.entry("raw_materials/iron", "minecraft:raw_iron"),
                    Map.entry("dusts/coal", "mhera:coal_dust"),
                    Map.entry("dusts/sulfur", "mhera:sulfur_dust"),
                    Map.entry("dusts/lapis", "mhera:lapis_dust"),
                    Map.entry("dusts/glowstone", "minecraft:glowstone_dust"),
                    Map.entry("dusts/salt", "mhera:mineral_salt"),
                    Map.entry("cobblestone", "minecraft:cobblestone"),
                    Map.entry("cobblestones", "minecraft:cobblestone"),
                    Map.entry("sand", "minecraft:sand"),
                    Map.entry("sands", "minecraft:sand"),
                    Map.entry("gravel", "minecraft:gravel"),
                    Map.entry("gravels", "minecraft:gravel"),
                    Map.entry("logs", "minecraft:oak_log"));

    @Override
    public String id() {
        return "mhera:machines";
    }

    @Override
    public List<WikiMachineRecipe> getRecipesForOutput(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return List.of();
        }
        String norm = itemId.trim();
        String fluidId = resolveFluidAlias(norm);
        var results = new ArrayList<WikiMachineRecipe>();

        // 1. Chemical Reaction Pool (active pruned catalog)
        for (ChemicalReactionRecipe recipe : ChemicalReactionRecipes.all()) {
            boolean producesItem =
                    recipe.itemOutputs().stream().anyMatch(o -> o.itemId().equalsIgnoreCase(norm));
            boolean producesFluid =
                    fluidId != null
                            && recipe.fluidOutputs().stream()
                                    .anyMatch(f -> f.fluidId().equalsIgnoreCase(fluidId));
            if (producesItem || producesFluid) {
                results.add(toChemicalPoolRecipe(recipe, null));
            }
        }

        // 2. Electrolyzer
        if (fluidId != null) {
            for (ElectrolyzerRecipe recipe : ThermalProcessRegistry.allElectrolyzerRecipes()) {
                if (producesFluid(recipe, fluidId)) {
                    results.add(toElectrolyzerRecipe(recipe));
                }
            }
        }

        // 3. Fermenter
        for (FermenterRecipe recipe : ThermalProcessRegistry.allFermenterRecipes()) {
            boolean producesItem =
                    !recipe.byproductItemId().isEmpty()
                            && recipe.byproductCount() > 0
                            && recipe.byproductItemId().equalsIgnoreCase(norm);
            boolean producesFluid =
                    fluidId != null && recipe.outputFluid().equalsIgnoreCase(fluidId);
            if (producesItem || producesFluid) {
                results.add(toFermenterRecipe(recipe));
            }
        }

        // 4. Coke Kiln
        for (CokeKilnRecipe recipe : ThermalProcessRegistry.allCokeKilnRecipes()) {
            boolean producesItem = recipe.outputItemId().equalsIgnoreCase(norm);
            boolean producesFluid =
                    fluidId != null
                            && recipe.byproductMb() > 0
                            && recipe.byproductFluid().equalsIgnoreCase(fluidId);
            if (producesItem || producesFluid) {
                results.add(toCokeKilnRecipe(recipe, null));
            }
        }

        // 5. Classic Electrolyzer
        for (ClassicElectrolyzerRecipe recipe :
                ThermalProcessRegistry.allClassicElectrolyzerRecipes()) {
            if (recipe.outputItemId().equalsIgnoreCase(norm)) {
                results.add(toClassicElectrolyzerRecipe(recipe));
            }
        }

        // 6. Basic Processing Machines (Macerator / Extractor / Compressor)
        for (String machine : PROCESSING_MACHINES) {
            for (ProcessingMachine.Recipe recipe : ProcessingMachine.allRecipes(machine)) {
                if (recipe.output().equalsIgnoreCase(norm)) {
                    results.add(toProcessingRecipe(machine, recipe, null));
                }
            }
        }

        // 7. Workshop Machines (including dynamic Blast Furnace clean-gas recipes)
        for (String machine : WORKSHOP_MACHINES) {
            for (WorkshopRecipe recipe : WorkshopRecipeRegistry.recipesFor(machine)) {
                boolean matches =
                        WorkshopRecipeRegistry.CANNER_ENRICH.equals(machine)
                                ? fluidId != null
                                        && !recipe.outputs().isEmpty()
                                        && recipe.outputs().get(0).id().equalsIgnoreCase(fluidId)
                                : recipe.outputs().stream()
                                        .anyMatch(o -> o.id().equalsIgnoreCase(norm));
                if (matches) {
                    results.add(toWorkshopRecipe(machine, recipe, null));
                }
            }
        }

        // 8. Mass Fabricator / Matter Generator amplifiers
        if ("mhera:uu_matter".equalsIgnoreCase(norm)
                || "mhera:uu_matter".equalsIgnoreCase(fluidId)) {
            for (var amp : ThermalProcessRegistry.allAmplifiers().entrySet()) {
                results.add(toAmplifierRecipe(amp.getKey(), amp.getValue()));
            }
        }

        // 9. UU Assembly Bench
        for (UuValues.AssemblyRecipe recipe : UuValues.allAssemblyRecipes()) {
            if (recipe.outputId().equalsIgnoreCase(norm)) {
                results.add(toUuAssemblyRecipe(recipe));
            }
        }

        // 10. Fluid Recycler
        if (FluidRecyclerLogic.OUTPUT_ITEM_ID.equalsIgnoreCase(norm)) {
            results.add(
                    new WikiMachineRecipe(
                            "mhera:fluid_recycler",
                            "",
                            List.of(),
                            List.of(WikiItemStack.of(FluidRecyclerLogic.OUTPUT_ITEM_ID, 1)),
                            FluidRecyclerLogic.BASE_ENERGY_PER_TICK,
                            FluidRecyclerLogic.BASE_CYCLE_TICKS,
                            FluidRecyclerLogic.FLUID_PER_SCRAP_MB + " mB Any Fluid",
                            "",
                            WikiBlock.ProgressStyle.ARROW,
                            "FE"));
        }

        var probe = safeItemStack(norm);
        if (!probe.isEmpty()) {
            int cost =
                    UuValues.scanCostMicroliters(norm, tag -> WorkshopPlatform.tagged(probe, tag));
            if (cost > 0) results.add(toReplicationRecipe(norm, cost));
        }
        return results;
    }

    @Override
    public List<WikiMachineRecipe> getRecipesForInput(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return List.of();
        }
        String norm = itemId.trim();
        String fluidId = resolveFluidAlias(norm);
        ItemStack probe = safeItemStack(norm);
        var results = new ArrayList<WikiMachineRecipe>();

        // 1. Chemical Reaction Pool (active pruned catalog)
        for (ChemicalReactionRecipe recipe : ChemicalReactionRecipes.all()) {
            boolean usesItem =
                    recipe.itemInputs().stream()
                            .anyMatch(i -> matchesItemRef(i.idOrTag(), norm, probe));
            boolean usesFluid =
                    fluidId != null
                            && recipe.fluidInputs().stream()
                                    .anyMatch(f -> f.fluidId().equalsIgnoreCase(fluidId));
            if (usesItem || usesFluid) {
                results.add(toChemicalPoolRecipe(recipe, norm));
            }
        }

        // 2. Electrolyzer
        if (fluidId != null) {
            for (ElectrolyzerRecipe recipe : ThermalProcessRegistry.allElectrolyzerRecipes()) {
                if (matchesFluidRef(recipe.inputFluid(), fluidId)) {
                    results.add(toElectrolyzerRecipe(recipe));
                }
            }
        }

        // 3. Fermenter
        if (fluidId != null) {
            for (FermenterRecipe recipe : ThermalProcessRegistry.allFermenterRecipes()) {
                if (matchesFluidRef(recipe.inputFluid(), fluidId)) {
                    results.add(toFermenterRecipe(recipe));
                }
            }
        }

        // 4. Coke Kiln
        for (CokeKilnRecipe recipe : ThermalProcessRegistry.allCokeKilnRecipes()) {
            if (matchesItemRef(recipe.inputIdOrTag(), norm, probe)) {
                results.add(toCokeKilnRecipe(recipe, norm));
            }
        }

        // 5. Classic Electrolyzer
        for (ClassicElectrolyzerRecipe recipe :
                ThermalProcessRegistry.allClassicElectrolyzerRecipes()) {
            if (recipe.inputItemId().equalsIgnoreCase(norm)) {
                results.add(toClassicElectrolyzerRecipe(recipe));
            }
        }

        // 6. Basic Processing Machines
        for (String machine : PROCESSING_MACHINES) {
            for (ProcessingMachine.Recipe recipe : ProcessingMachine.allRecipes(machine)) {
                if (matchesItemRef(recipe.input(), norm, probe)) {
                    results.add(toProcessingRecipe(machine, recipe, norm));
                }
            }
        }

        // 7. Workshop Machines
        for (String machine : WORKSHOP_MACHINES) {
            for (WorkshopRecipe recipe : WorkshopRecipeRegistry.recipesFor(machine)) {
                if (matchesWorkshopInput(machine, recipe, norm, fluidId, probe)) {
                    results.add(toWorkshopRecipe(machine, recipe, norm));
                }
            }
        }

        // 8. Mass Fabricator / Matter Generator amplifiers
        int ampValue = ThermalProcessRegistry.amplifierValue(norm);
        if (ampValue > 0) {
            results.add(toAmplifierRecipe(norm, ampValue));
        }

        // 9. UU Assembly Bench
        for (UuValues.AssemblyRecipe recipe : UuValues.allAssemblyRecipes()) {
            if (recipe.templateId().equalsIgnoreCase(norm)
                    || "mhera:uu_matter".equalsIgnoreCase(norm)) {
                results.add(toUuAssemblyRecipe(recipe));
            }
        }

        // Cells and buckets identify liquid UU unambiguously. The bare item is solid UU.
        if ("mhera:uu_matter".equals(fluidId) && !norm.equals(fluidId)) {
            for (var recipe : UuValues.allReplicationRecipes()) {
                results.add(toReplicationRecipe(recipe.itemId(), recipe.microliters()));
            }
        }

        // 10. Semifluid & Fluid Heat Generators
        if (fluidId != null) {
            var semifluid =
                    FluidFuelRegistry.findSemifluid(
                            fluidId, tag -> WorkshopPlatform.fluidTagged(fluidId, tag));
            if (semifluid != null) results.add(toSemifluidRecipe(semifluid));
            var heat =
                    FluidFuelRegistry.findFluidHeat(
                            fluidId, tag -> WorkshopPlatform.fluidTagged(fluidId, tag));
            if (heat != null) results.add(toFluidHeatRecipe(heat));
        }

        return results;
    }

    private static WikiMachineRecipe toChemicalPoolRecipe(
            ChemicalReactionRecipe recipe, String matchedInput) {
        var inputs = new ArrayList<WikiItemStack>(recipe.itemInputs().size());
        for (var in : recipe.itemInputs()) {
            inputs.add(toDisplayStack(in.idOrTag(), in.count(), matchedInput));
        }
        var outputs = new ArrayList<WikiItemStack>(recipe.itemOutputs().size());
        for (var out : recipe.itemOutputs()) {
            outputs.add(WikiItemStack.of(out.itemId(), out.count()));
        }
        String fluidIn =
                recipe.fluidInputs().stream()
                        .map(f -> f.amountMb() + " mB " + f.fluidId())
                        .collect(Collectors.joining(" + "));
        String fluidOut =
                recipe.fluidOutputs().stream()
                        .map(f -> f.amountMb() + " mB " + f.fluidId())
                        .collect(Collectors.joining(" + "));
        boolean heated = recipe.isHeated();
        String machineId =
                heated ? "mhera:heated_chemical_reaction_pool" : "mhera:chemical_reaction_pool";
        String machineName =
                heated
                        ? "Heated Chemical Reaction Pool ("
                                + recipe.heatTier().name().toLowerCase(Locale.ROOT)
                                + ")"
                        : "Chemical Reaction Pool";
        return new WikiMachineRecipe(
                machineId,
                machineName,
                inputs,
                outputs,
                recipe.effectiveEnergyPerTick(),
                recipe.duration(),
                fluidIn,
                fluidOut,
                heated ? WikiBlock.ProgressStyle.SMELT : WikiBlock.ProgressStyle.ARROW,
                "FE");
    }

    private static WikiMachineRecipe toElectrolyzerRecipe(ElectrolyzerRecipe recipe) {
        var outs = new ArrayList<String>(3);
        outs.add(recipe.primaryMb() + " mB " + recipe.primaryFluid());
        if (recipe.hasSecondary()) {
            outs.add(recipe.secondaryMb() + " mB " + recipe.secondaryFluid());
        }
        if (recipe.hasTertiary()) {
            outs.add(recipe.tertiaryMb() + " mB " + recipe.tertiaryFluid());
        }
        int euPerTick = recipe.energyPerTick() > 0 ? recipe.energyPerTick() : 128;
        int duration = recipe.durationTicks() > 0 ? recipe.durationTicks() : 200;
        return new WikiMachineRecipe(
                "mhera:electrolyzer",
                "Electrolyzer",
                List.of(),
                List.of(),
                euPerTick,
                duration,
                recipe.inputMb() + " mB " + recipe.inputFluid(),
                String.join(" + ", outs),
                WikiBlock.ProgressStyle.ENERGY,
                "FE");
    }

    private static WikiMachineRecipe toFermenterRecipe(FermenterRecipe recipe) {
        var outputs = new ArrayList<WikiItemStack>();
        if (!recipe.byproductItemId().isEmpty() && recipe.byproductCount() > 0) {
            outputs.add(WikiItemStack.of(recipe.byproductItemId(), recipe.byproductCount()));
        }
        return new WikiMachineRecipe(
                "mhera:fermenter",
                "Fermenter",
                List.of(),
                outputs,
                0,
                recipe.heatCost(),
                recipe.inputMb() + " mB " + recipe.inputFluid() + " (" + recipe.heatCost() + " HU)",
                recipe.outputMb() + " mB " + recipe.outputFluid(),
                WikiBlock.ProgressStyle.SMELT,
                "FE");
    }

    private static WikiMachineRecipe toCokeKilnRecipe(CokeKilnRecipe recipe, String matchedInput) {
        String fluidOut =
                recipe.byproductMb() > 0
                        ? recipe.byproductMb() + " mB " + recipe.byproductFluid()
                        : "";
        return new WikiMachineRecipe(
                "mhera:coke_kiln",
                "Coke Kiln",
                List.of(toDisplayStack(recipe.inputIdOrTag(), 1, matchedInput)),
                List.of(WikiItemStack.of(recipe.outputItemId(), recipe.outputCount())),
                0,
                recipe.durationTicks() > 0 ? recipe.durationTicks() : 1200,
                "",
                fluidOut,
                WikiBlock.ProgressStyle.SMELT,
                "FE");
    }

    private static WikiMachineRecipe toClassicElectrolyzerRecipe(ClassicElectrolyzerRecipe recipe) {
        int delta = Math.abs(recipe.energyDeltaEu());
        return new WikiMachineRecipe(
                "mhera:classic_electrolyzer",
                "Classic Electrolyzer",
                List.of(WikiItemStack.of(recipe.inputItemId(), 1)),
                List.of(WikiItemStack.of(recipe.outputItemId(), 1)),
                0,
                recipe.durationTicks() > 0 ? recipe.durationTicks() : 200,
                "",
                "",
                WikiBlock.ProgressStyle.ENERGY,
                "FE",
                delta);
    }

    private static WikiMachineRecipe toProcessingRecipe(
            String machine, ProcessingMachine.Recipe recipe, String matchedInput) {
        WikiBlock.ProgressStyle style =
                switch (machine) {
                    case "macerator" -> WikiBlock.ProgressStyle.MACERATE;
                    case "extractor" -> WikiBlock.ProgressStyle.EXTRACT;
                    case "compressor" -> WikiBlock.ProgressStyle.COMPRESS;
                    default -> WikiBlock.ProgressStyle.ARROW;
                };
        String name =
                switch (machine) {
                    case "macerator" -> "Macerator";
                    case "extractor" -> "Extractor";
                    case "compressor" -> "Compressor";
                    default -> machine;
                };
        return new WikiMachineRecipe(
                "mhera:" + machine,
                name,
                List.of(toDisplayStack(recipe.input(), recipe.inputCount(), matchedInput)),
                List.of(WikiItemStack.of(recipe.output(), recipe.outputCount())),
                8,
                300,
                "",
                "",
                style,
                "FE");
    }

    private static WikiMachineRecipe toWorkshopRecipe(
            String machine, WorkshopRecipe recipe, String matchedInput) {
        boolean isBlast = WorkshopRecipeRegistry.BLAST_FURNACE.equals(machine);
        boolean isEnrich = WorkshopRecipeRegistry.CANNER_ENRICH.equals(machine);
        boolean firstIsFluid = (isBlast && recipe.inputs().size() >= 2) || isEnrich;
        var inputs = new ArrayList<WikiItemStack>();
        for (int i = firstIsFluid ? 1 : 0; i < recipe.inputs().size(); i++) {
            var in = recipe.inputs().get(i);
            inputs.add(toDisplayStack(in.id(), in.count(), matchedInput));
        }
        var outputs = new ArrayList<WikiItemStack>();
        String fluidOut = "";
        if (isEnrich && !recipe.outputs().isEmpty()) {
            var flOut = recipe.outputs().get(0);
            fluidOut = flOut.count() + " mB " + flOut.id();
        } else {
            for (var out : recipe.outputs()) {
                outputs.add(WikiItemStack.of(out.id(), out.count()));
            }
        }
        String fluidIn = "";
        int duration =
                recipe.requirements()
                        .getOrDefault(
                                "duration",
                                switch (machine) {
                                    case "ore_washer", "centrifuge", "block_cutter" -> 500;
                                    case "canner_bottle", "canner_enrich" -> 100;
                                    case "blast_furnace" -> 4000;
                                    default -> 200;
                                });
        int euPerTick =
                switch (machine) {
                    case "blast_furnace" -> 0;
                    case "ore_washer", WorkshopRecipeRegistry.ALLOY_FURNACE -> 64;
                    case "centrifuge" -> 192;
                    case "block_cutter" -> 128;
                    case "canner_bottle", "canner_enrich" -> 4;
                    default -> 40;
                };
        if (isBlast && !recipe.inputs().isEmpty()) {
            var gas = recipe.inputs().get(0);
            fluidIn = gas.count() + " mB " + gas.id();
        } else if (isEnrich && !recipe.inputs().isEmpty()) {
            var flIn = recipe.inputs().get(0);
            fluidIn = flIn.count() + " mB " + flIn.id();
        } else if (WorkshopRecipeRegistry.ORE_WASHER.equals(machine)) {
            int water = recipe.requirements().getOrDefault("amount", 100);
            fluidIn = water + " mB minecraft:water";
        }
        return new WikiMachineRecipe(
                workshopMachineBlock(machine),
                workshopMachineName(machine),
                inputs,
                outputs,
                euPerTick,
                duration,
                fluidIn,
                fluidOut,
                workshopStyle(machine),
                "FE");
    }

    private static WikiMachineRecipe toAmplifierRecipe(String itemId, int value) {
        return new WikiMachineRecipe(
                "mhera:mass_fabricator",
                "", // Wikiera resolves the localized machine name from its item stack.
                List.of(WikiItemStack.of(itemId, 1)),
                List.of(WikiItemStack.of("mhera:uu_matter", 1)),
                0,
                1,
                "",
                value + " amp",
                WikiBlock.ProgressStyle.ENERGY,
                "FE");
    }

    private static WikiMachineRecipe toReplicationRecipe(String item, int microliters) {
        String amount =
                java.math.BigDecimal.valueOf(microliters, 3).stripTrailingZeros().toPlainString();
        return new WikiMachineRecipe(
                "mhera:replicator",
                "",
                List.of(),
                List.of(WikiItemStack.of(item, 1)),
                128,
                3,
                amount + " mB UU",
                "",
                WikiBlock.ProgressStyle.ARROW,
                "FE");
    }

    private static WikiMachineRecipe toUuAssemblyRecipe(UuValues.AssemblyRecipe recipe) {
        return new WikiMachineRecipe(
                "mhera:uu_assembly_bench",
                "",
                List.of(
                        WikiItemStack.of(recipe.templateId(), 1),
                        WikiItemStack.of("mhera:uu_matter", recipe.uuCost())),
                List.of(WikiItemStack.of(recipe.outputId(), recipe.outputCount())),
                16,
                160,
                "",
                "",
                WikiBlock.ProgressStyle.ARROW,
                "FE");
    }

    private static WikiMachineRecipe toSemifluidRecipe(SemifluidFuel fuel) {
        return new WikiMachineRecipe(
                "mhera:semifluid_generator",
                "Semifluid Generator",
                List.of(),
                List.of(),
                fuel.euPerTick(),
                1,
                fuel.mbPerTick() + " mB/t " + fuel.idOrTag(),
                fuel.euPerTick() + " FE/t",
                WikiBlock.ProgressStyle.ENERGY,
                "FE");
    }

    private static WikiMachineRecipe toFluidHeatRecipe(FluidHeatFuel fuel) {
        return new WikiMachineRecipe(
                "mhera:fluid_heat_generator",
                "Liquid Fuel Firebox",
                List.of(),
                List.of(),
                0,
                1,
                fuel.mbPerTick() + " mB/t " + fuel.idOrTag(),
                fuel.huPerTick() + " HU/t",
                WikiBlock.ProgressStyle.SMELT,
                "HU");
    }

    private static boolean matchesWorkshopInput(
            String machine, WorkshopRecipe recipe, String itemId, String fluidId, ItemStack probe) {
        boolean isBlast = WorkshopRecipeRegistry.BLAST_FURNACE.equals(machine);
        boolean isEnrich = WorkshopRecipeRegistry.CANNER_ENRICH.equals(machine);
        if ((isBlast && recipe.inputs().size() >= 2) || isEnrich) {
            var fluidSpec = recipe.inputs().get(0);
            if (fluidId != null && matchesFluidRef(fluidSpec.id(), fluidId)) {
                return true;
            }
            for (int i = 1; i < recipe.inputs().size(); i++) {
                if (matchesItemRef(recipe.inputs().get(i).id(), itemId, probe)) {
                    return true;
                }
            }
            return false;
        }
        for (var in : recipe.inputs()) {
            if (matchesItemRef(in.id(), itemId, probe)) {
                return true;
            }
        }
        return false;
    }

    private static boolean producesFluid(ElectrolyzerRecipe recipe, String fluidId) {
        if (recipe.primaryFluid().equalsIgnoreCase(fluidId)) return true;
        if (recipe.hasSecondary() && recipe.secondaryFluid().equalsIgnoreCase(fluidId)) return true;
        return recipe.hasTertiary() && recipe.tertiaryFluid().equalsIgnoreCase(fluidId);
    }

    private static boolean matchesFluidRef(String ref, String fluidId) {
        if (ref == null || ref.isEmpty() || fluidId == null || fluidId.isEmpty()) return false;
        if (ref.startsWith("#")) {
            try {
                return WorkshopPlatform.fluidTagged(fluidId, ref.substring(1));
            } catch (Throwable ignored) {
                return false;
            }
        }
        return ref.equalsIgnoreCase(fluidId);
    }

    private static boolean matchesItemRef(String ref, String itemId, ItemStack probe) {
        if (ref == null || ref.isEmpty() || itemId == null || itemId.isEmpty()) return false;
        if (!ref.startsWith("#")) {
            return ref.equalsIgnoreCase(itemId);
        }
        String tag = ref.substring(1);
        if (WorkshopPlatform.knownTagMember(tag, itemId)) {
            return true;
        }
        return !probe.isEmpty() && WorkshopPlatform.tagged(probe, tag);
    }

    private static WikiItemStack toDisplayStack(String idOrTag, int count, String matchedInput) {
        if (idOrTag == null || !idOrTag.startsWith("#")) {
            return WikiItemStack.of(idOrTag, count);
        }
        if (matchedInput != null && !matchedInput.isEmpty()) {
            ItemStack probe = safeItemStack(matchedInput);
            if (matchesItemRef(idOrTag, matchedInput, probe)) {
                return WikiItemStack.of(matchedInput, count);
            }
        }
        String raw = idOrTag.substring(1).toLowerCase(Locale.ROOT);
        int colon = raw.indexOf(':');
        String path = colon >= 0 ? raw.substring(colon + 1) : raw;
        String rep = TAG_REPRESENTATIVES.get(path);
        if (rep != null) {
            return WikiItemStack.of(rep, count);
        }
        return WikiItemStack.of(idOrTag, count);
    }

    private static ItemStack safeItemStack(String id) {
        try {
            return WorkshopPlatform.itemStack(id, 1);
        } catch (Throwable ignored) {
            return ItemStack.EMPTY;
        }
    }

    private static String resolveFluidAlias(String itemOrFluidId) {
        String cellFluid = CellFamily.fluidForNamedCell(itemOrFluidId);
        if (cellFluid != null && !cellFluid.isEmpty()) {
            return cellFluid;
        }
        if (itemOrFluidId.endsWith("_bucket") && itemOrFluidId.length() > "_bucket".length()) {
            return itemOrFluidId.substring(0, itemOrFluidId.length() - "_bucket".length());
        }
        return itemOrFluidId;
    }

    private static String workshopMachineBlock(String machine) {
        return switch (machine) {
            case WorkshopRecipeRegistry.METAL_FORMER_ROLLING,
                    WorkshopRecipeRegistry.METAL_FORMER_EXTRUDING,
                    WorkshopRecipeRegistry.METAL_FORMER_CUTTING ->
                    "mhera:metal_former";
            case WorkshopRecipeRegistry.ORE_WASHER -> "mhera:ore_washing_plant";
            case WorkshopRecipeRegistry.CANNER_BOTTLE, WorkshopRecipeRegistry.CANNER_ENRICH ->
                    "mhera:canner";
            default -> "mhera:" + machine;
        };
    }

    private static String workshopMachineName(String machine) {
        return switch (machine) {
            case WorkshopRecipeRegistry.METAL_FORMER_ROLLING -> "Metal Former (Rolling)";
            case WorkshopRecipeRegistry.METAL_FORMER_EXTRUDING -> "Metal Former (Extruding)";
            case WorkshopRecipeRegistry.METAL_FORMER_CUTTING -> "Metal Former (Cutting)";
            case WorkshopRecipeRegistry.ORE_WASHER -> "Ore Washing Plant";
            case WorkshopRecipeRegistry.CENTRIFUGE -> "Thermal Centrifuge";
            case WorkshopRecipeRegistry.BLAST_FURNACE -> "Blast Furnace";
            case WorkshopRecipeRegistry.ALLOY_FURNACE -> "Alloy Furnace";
            case WorkshopRecipeRegistry.BLOCK_CUTTER -> "Block Cutting Machine";
            case WorkshopRecipeRegistry.CANNER_BOTTLE -> "Fluid/Solid Canning Machine";
            case WorkshopRecipeRegistry.CANNER_ENRICH -> "Fluid Enricher";
            default -> machine;
        };
    }

    private static WikiBlock.ProgressStyle workshopStyle(String machine) {
        return switch (machine) {
            case WorkshopRecipeRegistry.BLAST_FURNACE,
                    WorkshopRecipeRegistry.CENTRIFUGE,
                    WorkshopRecipeRegistry.ALLOY_FURNACE ->
                    WikiBlock.ProgressStyle.SMELT;
            case WorkshopRecipeRegistry.METAL_FORMER_ROLLING,
                    WorkshopRecipeRegistry.METAL_FORMER_EXTRUDING ->
                    WikiBlock.ProgressStyle.COMPRESS;
            case WorkshopRecipeRegistry.ORE_WASHER -> WikiBlock.ProgressStyle.EXTRACT;
            default -> WikiBlock.ProgressStyle.ARROW;
        };
    }
}
