package com.machinera.mhera.compat;

import com.machinera.mhera.content.ChemicalReactionRecipes;
import com.machinera.mhera.content.ElectricalTooltipCatalog;
import com.machinera.mhera.content.FluidFuelRegistry;
import com.machinera.mhera.content.FluidRecyclerLogic;
import com.machinera.mhera.content.FluidSpreaderLogic;
import com.machinera.mhera.content.PortableSprayRegistry;
import com.machinera.mhera.content.ProcessingMachine;
import com.machinera.mhera.content.RecyclerRules;
import com.machinera.mhera.content.ThermalProcessRegistry;
import com.machinera.mhera.content.UuValues;
import com.machinera.mhera.industrial.ContainerFillingProvider;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Shared recipe catalog for Machinera's machine processing categories, consumed by both JEI and EMI
 * plugins across NeoForge 1.21.1, 26.1.2, and 26.2 without importing any viewer API.
 */
final class MheraRecipeCatalog {
    enum SourceKind {
        PROCESSING,
        WORKSHOP,
        CANNER_ENRICH,
        FLUID_BOTTLER,
        COKE_KILN,
        RECYCLER,
        FLUID_RECYCLER,
        ELECTROLYZER,
        CLASSIC_ELECTROLYZER,
        FERMENTER,
        MASS_FABRICATOR,
        UU_ASSEMBLY,
        REPLICATOR,
        CHEMICAL_REACTION_POOL,
        HEATED_CHEMICAL_REACTION_POOL,
        SEMIFLUID_GENERATOR,
        FLUID_HEAT_GENERATOR,
        CHEMICAL_SPRAY
    }

    record CategorySpec(
            String id,
            String titleKey,
            boolean blockTitle,
            String iconItemId,
            List<String> catalystItemIds,
            SourceKind source) {}

    record ItemInput(String tag, int count, List<ItemStack> stacks) {
        boolean isTag() {
            return tag != null && !tag.isEmpty();
        }
    }

    record FluidAmount(String fluidId, int amountMb) {}

    record MachineRecipe(
            String id,
            List<ItemInput> itemInputs,
            List<FluidAmount> fluidInputs,
            List<ItemStack> itemOutputs,
            List<FluidAmount> fluidOutputs,
            String note) {
        int inputSlots() {
            return itemInputs.size() + fluidInputs.size();
        }

        int outputSlots() {
            return itemOutputs.size() + fluidOutputs.size();
        }
    }

    static final List<CategorySpec> CATEGORIES =
            List.of(
                    category(
                            "macerator",
                            "mhera:macerator",
                            List.of("mhera:macerator"),
                            SourceKind.PROCESSING),
                    category(
                            "extractor",
                            "mhera:extractor",
                            List.of("mhera:extractor"),
                            SourceKind.PROCESSING),
                    category(
                            "compressor",
                            "mhera:compressor",
                            List.of("mhera:compressor"),
                            SourceKind.PROCESSING),
                    category(
                            "metal_former_rolling",
                            "mhera:metal_former",
                            List.of("mhera:metal_former"),
                            SourceKind.WORKSHOP),
                    category(
                            "metal_former_extruding",
                            "mhera:metal_former",
                            List.of("mhera:metal_former"),
                            SourceKind.WORKSHOP),
                    category(
                            "metal_former_cutting",
                            "mhera:metal_former",
                            List.of("mhera:metal_former"),
                            SourceKind.WORKSHOP),
                    category(
                            "ore_washer",
                            "mhera:ore_washing_plant",
                            List.of("mhera:ore_washing_plant"),
                            SourceKind.WORKSHOP),
                    category(
                            "centrifuge",
                            "mhera:centrifuge",
                            List.of("mhera:centrifuge"),
                            SourceKind.WORKSHOP),
                    category(
                            "blast_furnace",
                            "mhera:blast_furnace",
                            List.of("mhera:blast_furnace"),
                            SourceKind.WORKSHOP),
                    category(
                            "alloy_furnace",
                            "mhera:alloy_furnace",
                            List.of("mhera:alloy_furnace"),
                            SourceKind.WORKSHOP),
                    category(
                            "block_cutter",
                            "mhera:block_cutter",
                            List.of("mhera:block_cutter"),
                            SourceKind.WORKSHOP),
                    category(
                            "canner_bottle",
                            "mhera:canner",
                            List.of("mhera:canner", "mhera:solid_canner", "mhera:classic_canner"),
                            SourceKind.WORKSHOP),
                    category(
                            "canner_enrich",
                            "mhera:canner",
                            List.of("mhera:canner"),
                            SourceKind.CANNER_ENRICH),
                    blockCategory(
                            "fluid_bottler",
                            "fluid_bottler",
                            List.of("mhera:fluid_bottler", "mhera:canner"),
                            SourceKind.FLUID_BOTTLER),
                    blockCategory(
                            "coke_kiln",
                            "coke_kiln",
                            List.of("mhera:coke_kiln"),
                            SourceKind.COKE_KILN),
                    blockCategory(
                            "recycler", "recycler", List.of("mhera:recycler"), SourceKind.RECYCLER),
                    blockCategory(
                            "fluid_recycler",
                            "fluid_recycler",
                            List.of("mhera:fluid_recycler"),
                            SourceKind.FLUID_RECYCLER),
                    blockCategory(
                            "electrolyzer",
                            "electrolyzer",
                            List.of("mhera:electrolyzer"),
                            SourceKind.ELECTROLYZER),
                    new CategorySpec(
                            "classic_electrolyzer",
                            "gui.mhera.jei.classic_electrolyzer",
                            true,
                            "mhera:classic_electrolyzer",
                            List.of("mhera:classic_electrolyzer"),
                            SourceKind.CLASSIC_ELECTROLYZER),
                    blockCategory(
                            "fermenter",
                            "fermenter",
                            List.of("mhera:fermenter"),
                            SourceKind.FERMENTER),
                    blockCategory(
                            "mass_fabricator",
                            "mass_fabricator",
                            List.of(
                                    "mhera:mass_fabricator",
                                    "mhera:classic_mass_fabricator",
                                    "mhera:matter_generator"),
                            SourceKind.MASS_FABRICATOR),
                    blockCategory(
                            "uu_assembly",
                            "uu_assembly_bench",
                            List.of("mhera:uu_assembly_bench"),
                            SourceKind.UU_ASSEMBLY),
                    blockCategory(
                            "replicator",
                            "replicator",
                            List.of(
                                    "mhera:replicator",
                                    "mhera:uu_scanner",
                                    "mhera:pattern_storage"),
                            SourceKind.REPLICATOR),
                    blockCategory(
                            "chemical_reaction_pool",
                            "chemical_reaction_pool",
                            List.of("mhera:chemical_reaction_pool"),
                            SourceKind.CHEMICAL_REACTION_POOL),
                    blockCategory(
                            "heated_chemical_reaction_pool",
                            "heated_chemical_reaction_pool",
                            List.of("mhera:heated_chemical_reaction_pool"),
                            SourceKind.HEATED_CHEMICAL_REACTION_POOL),
                    blockCategory(
                            "semifluid_generator",
                            "semifluid_generator",
                            List.of("mhera:semifluid_generator"),
                            SourceKind.SEMIFLUID_GENERATOR),
                    blockCategory(
                            "fluid_heat_generator",
                            "fluid_heat_generator",
                            List.of("mhera:fluid_heat_generator"),
                            SourceKind.FLUID_HEAT_GENERATOR),
                    category(
                            "chemical_spray",
                            "mhera:fluid_spreader",
                            List.of("mhera:fluid_spreader", "mhera:chemical_sprayer"),
                            SourceKind.CHEMICAL_SPRAY));

    private MheraRecipeCatalog() {}

    private static CategorySpec category(
            String id, String iconItemId, List<String> catalysts, SourceKind source) {
        return new CategorySpec(
                id, "jei.mhera.category." + id, false, iconItemId, catalysts, source);
    }

    private static CategorySpec blockCategory(
            String id, String blockPath, List<String> catalysts, SourceKind source) {
        return new CategorySpec(
                id, "block.mhera." + blockPath, true, "mhera:" + blockPath, catalysts, source);
    }

    static Map<CategorySpec, List<MachineRecipe>> buildAll() {
        var tagCache = new HashMap<String, List<Item>>();
        var all = new LinkedHashMap<CategorySpec, List<MachineRecipe>>();
        for (var spec : CATEGORIES) {
            all.put(spec, recipesFor(spec, tagCache));
        }
        return all;
    }

    static List<MachineRecipe> recipesFor(CategorySpec category) {
        return recipesFor(category, new HashMap<>());
    }

    private static List<MachineRecipe> recipesFor(
            CategorySpec category, Map<String, List<Item>> tagCache) {
        return switch (category.source()) {
            case PROCESSING -> processingRecipes(category.id(), tagCache);
            case WORKSHOP -> workshopRecipes(category.id(), tagCache);
            case CANNER_ENRICH -> cannerEnrichRecipes(tagCache);
            case FLUID_BOTTLER -> bottlingRecipes();
            case COKE_KILN -> cokeKilnRecipes(tagCache);
            case RECYCLER -> recyclerRecipes(tagCache);
            case FLUID_RECYCLER -> fluidRecyclerRecipes();
            case ELECTROLYZER -> electrolyzerRecipes();
            case CLASSIC_ELECTROLYZER -> classicElectrolyzerRecipes();
            case FERMENTER -> fermenterRecipes();
            case MASS_FABRICATOR -> massFabricatorRecipes();
            case UU_ASSEMBLY -> uuAssemblyRecipes();
            case REPLICATOR -> UuReplicationRecipes.forDisplay();
            case CHEMICAL_REACTION_POOL -> chemicalPoolRecipes(tagCache, false);
            case HEATED_CHEMICAL_REACTION_POOL -> chemicalPoolRecipes(tagCache, true);
            case SEMIFLUID_GENERATOR -> semifluidGeneratorRecipes();
            case FLUID_HEAT_GENERATOR -> fluidHeatGeneratorRecipes();
            case CHEMICAL_SPRAY -> chemicalSprayRecipes();
        };
    }

    private static List<MachineRecipe> processingRecipes(
            String categoryId, Map<String, List<Item>> tagCache) {
        var result = new ArrayList<MachineRecipe>();
        int idx = 0;
        for (var recipe : ProcessingMachine.allRecipes(categoryId)) {
            var input = resolveInput(recipe.input(), recipe.inputCount(), tagCache);
            var output = WorkshopPlatform.itemStack(recipe.output(), recipe.outputCount());
            if (input != null && !output.isEmpty()) {
                String note =
                        recipe.weightedCounts().isEmpty()
                                ? ""
                                : recipe.outputCount() + "-" + recipe.maxOutputCount();
                result.add(
                        new MachineRecipe(
                                categoryId + "_" + (idx++),
                                List.of(input),
                                List.of(),
                                List.of(output),
                                List.of(),
                                note));
            }
        }
        return result;
    }

    private static List<MachineRecipe> workshopRecipes(
            String categoryId, Map<String, List<Item>> tagCache) {
        var result = new ArrayList<MachineRecipe>();
        int idx = 0;
        for (var recipe : WorkshopPlatform.workshopRecipes(categoryId)) {
            boolean blastWithGas =
                    categoryId.equals("blast_furnace") && recipe.inputs().size() >= 2;
            int itemStart = blastWithGas ? 1 : 0;
            var inputs = new ArrayList<ItemInput>();
            boolean valid = true;
            for (int i = itemStart; i < recipe.inputs().size(); i++) {
                var in = recipe.inputs().get(i);
                var resolved = resolveInput(in.id(), in.count(), tagCache);
                if (resolved == null) {
                    valid = false;
                    break;
                }
                inputs.add(resolved);
            }
            if (!valid || inputs.isEmpty()) continue;
            var outputs = new ArrayList<ItemStack>();
            for (var out : recipe.outputs()) {
                var stack = WorkshopPlatform.itemStack(out.id(), out.count());
                if (stack.isEmpty()) {
                    valid = false;
                    break;
                }
                outputs.add(stack);
            }
            if (!valid || outputs.isEmpty()) continue;
            var fluidInputs = new ArrayList<FluidAmount>();
            String note = "";
            if (categoryId.equals("alloy_furnace")) {
                note = recipe.requirements().getOrDefault("duration", 200) + "t";
            } else if (categoryId.equals("ore_washer")) {
                int water = recipe.requirements().getOrDefault("amount", 100);
                addFluidIfRegistered(fluidInputs, "minecraft:water", water);
            } else if (categoryId.equals("blast_furnace")) {
                int duration = recipe.requirements().getOrDefault("duration", 4000);
                int perTick = recipe.requirements().getOrDefault("fluid", 1);
                String gasId = blastWithGas ? recipe.inputs().get(0).id() : "mhera:air";
                int gasAmount =
                        blastWithGas
                                ? recipe.inputs().get(0).count()
                                : Math.max(1, duration * perTick);
                addFluidIfRegistered(fluidInputs, gasId, gasAmount);
                if (fluidInputs.isEmpty()) continue;
                note = duration + "t";
            }
            result.add(
                    new MachineRecipe(
                            categoryId + "_" + (idx++),
                            List.copyOf(inputs),
                            List.copyOf(fluidInputs),
                            List.copyOf(outputs),
                            List.of(),
                            note));
        }
        return result;
    }

    private static List<MachineRecipe> bottlingRecipes() {
        var recipes = new ArrayList<MachineRecipe>();
        for (var mapping : ContainerFillingProvider.mappings()) {
            var empty = WorkshopPlatform.itemStack(mapping.empty(), 1);
            var filled = WorkshopPlatform.itemStack(mapping.filled(), 1);
            if (empty.isEmpty()
                    || filled.isEmpty()
                    || WorkshopPlatform.fluid(mapping.fluid(), mapping.amountMb()).isEmpty())
                continue;
            var fluid = List.of(new FluidAmount(mapping.fluid(), mapping.amountMb()));
            var key = mapping.filled().replace(':', '/');
            recipes.add(
                    new MachineRecipe(
                            "fill/" + key,
                            List.of(new ItemInput(null, 1, List.of(empty))),
                            fluid,
                            List.of(filled),
                            List.of(),
                            ""));
            if (mapping.reversible()) {
                recipes.add(
                        new MachineRecipe(
                                "drain/" + key,
                                List.of(new ItemInput(null, 1, List.of(filled))),
                                List.of(),
                                List.of(empty),
                                fluid,
                                ""));
            }
        }
        return recipes;
    }

    private static List<MachineRecipe> cannerEnrichRecipes(Map<String, List<Item>> tagCache) {
        var result = new ArrayList<MachineRecipe>();
        int idx = 0;
        for (var recipe : WorkshopPlatform.workshopRecipes("canner_enrich")) {
            if (recipe.inputs().size() < 2 || recipe.outputs().isEmpty()) continue;
            var fluidInSpec = recipe.inputs().get(0);
            var fluidOutSpec = recipe.outputs().get(0);
            if (WorkshopPlatform.fluid(fluidInSpec.id(), fluidInSpec.count()).isEmpty()
                    || WorkshopPlatform.fluid(fluidOutSpec.id(), fluidOutSpec.count()).isEmpty()) {
                continue;
            }
            var itemInputs = new ArrayList<ItemInput>();
            boolean valid = true;
            for (int i = 1; i < recipe.inputs().size(); i++) {
                var in = recipe.inputs().get(i);
                var resolved = resolveInput(in.id(), in.count(), tagCache);
                if (resolved == null) {
                    valid = false;
                    break;
                }
                itemInputs.add(resolved);
            }
            if (!valid || itemInputs.isEmpty()) continue;
            result.add(
                    new MachineRecipe(
                            "canner_enrich_" + (idx++),
                            List.copyOf(itemInputs),
                            List.of(new FluidAmount(fluidInSpec.id(), fluidInSpec.count())),
                            List.of(),
                            List.of(new FluidAmount(fluidOutSpec.id(), fluidOutSpec.count())),
                            ""));
        }
        return result;
    }

    private static List<MachineRecipe> cokeKilnRecipes(Map<String, List<Item>> tagCache) {
        var result = new ArrayList<MachineRecipe>();
        int idx = 0;
        for (var entry : ThermalProcessRegistry.allCokeKilnRecipes()) {
            var input = resolveInput(entry.inputIdOrTag(), 1, tagCache);
            var output = WorkshopPlatform.itemStack(entry.outputItemId(), entry.outputCount());
            if (input == null || output.isEmpty()) continue;
            var fluidOutputs = new ArrayList<FluidAmount>();
            if (entry.byproductMb() > 0) {
                addFluidIfRegistered(fluidOutputs, entry.byproductFluid(), entry.byproductMb());
                if (fluidOutputs.isEmpty()) continue;
            }
            int duration = entry.durationTicks() > 0 ? entry.durationTicks() : 1200;
            result.add(
                    new MachineRecipe(
                            "coke_kiln_" + (idx++),
                            List.of(input),
                            List.of(),
                            List.of(output),
                            List.copyOf(fluidOutputs),
                            duration + "t"));
        }
        return result;
    }

    private static List<MachineRecipe> recyclerRecipes(Map<String, List<Item>> tagCache) {
        var result = new ArrayList<MachineRecipe>();
        var sample = resolveInput("#c:cobblestones", 1, tagCache);
        var scrap = WorkshopPlatform.itemStack("mhera:scrap", 1);
        if (sample != null && !scrap.isEmpty()) {
            result.add(
                    new MachineRecipe(
                            "recycler_scrap",
                            List.of(sample),
                            List.of(),
                            List.of(scrap),
                            List.of(),
                            "12.5%"));
        }
        var excluded = new LinkedHashSet<Item>();
        for (String id : RecyclerRules.DEFAULT_BLACKLIST) {
            var stack = WorkshopPlatform.itemStack(id, 1);
            if (!stack.isEmpty()) excluded.add(stack.getItem());
        }
        for (String entry : RecyclerRules.addonBlacklist()) {
            if (entry.startsWith("#")) {
                excluded.addAll(resolveTagItems(entry.substring(1), tagCache));
            } else if (entry.startsWith("Tag:")) {
                excluded.addAll(resolveTagItems(entry.substring(4), tagCache));
            } else {
                var stack = WorkshopPlatform.itemStack(entry, 1);
                if (!stack.isEmpty()) excluded.add(stack.getItem());
            }
        }
        for (String tag : List.of("mhera:recycler_blacklist", "c:glass_panes", "c:rods/wooden")) {
            excluded.addAll(resolveTagItems(tag, tagCache));
        }
        if (!excluded.isEmpty()) {
            var stacks = excluded.stream().map(item -> new ItemStack(item, 1)).toList();
            result.add(
                    new MachineRecipe(
                            "recycler_blacklist",
                            List.of(new ItemInput("mhera:recycler_blacklist", 1, stacks)),
                            List.of(),
                            List.of(),
                            List.of(),
                            "0%"));
        }
        return result;
    }

    private static List<MachineRecipe> fluidRecyclerRecipes() {
        var result = new ArrayList<MachineRecipe>();
        var scrap = WorkshopPlatform.itemStack(FluidRecyclerLogic.OUTPUT_ITEM_ID, 1);
        var fluidIn = new ArrayList<FluidAmount>();
        addFluidIfRegistered(fluidIn, "minecraft:water", FluidRecyclerLogic.FLUID_PER_SCRAP_MB);
        if (!scrap.isEmpty() && !fluidIn.isEmpty()) {
            result.add(
                    new MachineRecipe(
                            "fluid_recycler_scrap",
                            List.of(),
                            List.copyOf(fluidIn),
                            List.of(scrap),
                            List.of(),
                            "1,000 mB/t · 4 FE/t"));
        }
        return result;
    }

    private static List<MachineRecipe> electrolyzerRecipes() {
        var result = new ArrayList<MachineRecipe>();
        int idx = 0;
        for (var entry : ThermalProcessRegistry.allElectrolyzerRecipes()) {
            var fluidIn = new ArrayList<FluidAmount>();
            var fluidOut = new ArrayList<FluidAmount>();
            addFluidIfRegistered(fluidIn, entry.inputFluid(), entry.inputMb());
            addFluidIfRegistered(fluidOut, entry.primaryFluid(), entry.primaryMb());
            if (entry.hasSecondary()) {
                addFluidIfRegistered(fluidOut, entry.secondaryFluid(), entry.secondaryMb());
            }
            if (entry.hasTertiary()) {
                addFluidIfRegistered(fluidOut, entry.tertiaryFluid(), entry.tertiaryMb());
            }
            if (!fluidIn.isEmpty() && fluidOut.size() == entry.outputCount()) {
                int euPerTick = entry.energyPerTick() > 0 ? entry.energyPerTick() : 128;
                int duration = entry.durationTicks() > 0 ? entry.durationTicks() : 200;
                String note = euPerTick + " FE/t · " + duration + "t";
                result.add(
                        new MachineRecipe(
                                "electrolyzer_fluid_" + (idx++),
                                List.of(),
                                List.copyOf(fluidIn),
                                List.of(),
                                List.copyOf(fluidOut),
                                note));
            }
        }
        return result;
    }

    private static List<MachineRecipe> classicElectrolyzerRecipes() {
        var result = new ArrayList<MachineRecipe>();
        int cellIdx = 0;
        for (var entry : ThermalProcessRegistry.allClassicElectrolyzerRecipes()) {
            var inStack = WorkshopPlatform.itemStack(entry.inputItemId(), 1);
            var outStack = WorkshopPlatform.itemStack(entry.outputItemId(), 1);
            if (!inStack.isEmpty() && !outStack.isEmpty()) {
                int delta = entry.energyDeltaEu();
                String note =
                        (delta > 0 ? "+" : "")
                                + (Math.abs(delta) >= 1000
                                        ? (delta / 1000) + "k FE"
                                        : delta + " FE");
                result.add(
                        new MachineRecipe(
                                "classic_electrolyzer_" + (cellIdx++),
                                List.of(new ItemInput(null, 1, List.of(inStack))),
                                List.of(),
                                List.of(outStack),
                                List.of(),
                                note));
            }
        }
        return result;
    }

    private static List<MachineRecipe> fermenterRecipes() {
        var result = new ArrayList<MachineRecipe>();
        int idx = 0;
        for (var entry : ThermalProcessRegistry.allFermenterRecipes()) {
            var fluidIn = new ArrayList<FluidAmount>();
            var fluidOut = new ArrayList<FluidAmount>();
            addFluidIfRegistered(fluidIn, entry.inputFluid(), entry.inputMb());
            addFluidIfRegistered(fluidOut, entry.outputFluid(), entry.outputMb());
            if (fluidIn.isEmpty() || fluidOut.isEmpty()) continue;
            result.add(
                    new MachineRecipe(
                            "fermenter_" + (idx++),
                            List.of(),
                            List.copyOf(fluidIn),
                            List.of(),
                            List.copyOf(fluidOut),
                            entry.heatCost() + " hU"));
            if (!entry.byproductItemId().isEmpty()
                    && entry.byproductCount() > 0
                    && entry.byproductIntervalCycles() > 0) {
                var byproduct =
                        WorkshopPlatform.itemStack(entry.byproductItemId(), entry.byproductCount());
                if (!byproduct.isEmpty()) {
                    int cycles = entry.byproductIntervalCycles();
                    result.add(
                            new MachineRecipe(
                                    "fermenter_byproduct_" + (idx++),
                                    List.of(),
                                    List.of(
                                            new FluidAmount(
                                                    entry.inputFluid(), entry.inputMb() * cycles)),
                                    List.of(byproduct),
                                    List.of(
                                            new FluidAmount(
                                                    entry.outputFluid(),
                                                    entry.outputMb() * cycles)),
                                    cycles + "x"));
                }
            }
        }
        return result;
    }

    private static List<MachineRecipe> massFabricatorRecipes() {
        var result = new ArrayList<MachineRecipe>();
        var uuItem = WorkshopPlatform.itemStack("mhera:uu_matter", 1);
        boolean hasUuFluid = !WorkshopPlatform.fluid("mhera:uu_matter", 1).isEmpty();
        int idx = 0;
        for (var entry : ThermalProcessRegistry.allAmplifiers().entrySet()) {
            var catalyst = WorkshopPlatform.itemStack(entry.getKey(), 1);
            if (catalyst.isEmpty()) continue;
            String note = formatAmplifier(entry.getValue());
            if (!uuItem.isEmpty()) {
                result.add(
                        new MachineRecipe(
                                "mass_fab_amp_" + (idx++),
                                List.of(new ItemInput(null, 1, List.of(catalyst))),
                                List.of(),
                                List.of(uuItem.copy()),
                                List.of(),
                                note));
            }
            if (hasUuFluid) {
                result.add(
                        new MachineRecipe(
                                "matter_gen_amp_" + (idx++),
                                List.of(new ItemInput(null, 1, List.of(catalyst.copy()))),
                                List.of(),
                                List.of(),
                                List.of(new FluidAmount("mhera:uu_matter", 1)),
                                note));
            }
        }
        return result;
    }

    private static String formatAmplifier(int value) {
        if (value >= 1_000_000) {
            return (value % 1_000_000 == 0
                            ? String.valueOf(value / 1_000_000)
                            : String.format(java.util.Locale.ROOT, "%.2f", value / 1_000_000.0))
                    + "M amp";
        }
        if (value >= 1_000) {
            return (value / 1_000) + "k amp";
        }
        return value + " amp";
    }

    // Expand tags against this registry snapshot and ask the same resolver as the machine.
    private static List<String> registeredFuelCandidates() {
        return BuiltInRegistries.FLUID.keySet().stream().map(Object::toString).sorted().toList();
    }

    private static List<MachineRecipe> semifluidGeneratorRecipes() {
        var result = new ArrayList<MachineRecipe>();
        int idx = 0;
        for (var id : registeredFuelCandidates()) {
            var fuel =
                    FluidFuelRegistry.findSemifluid(
                            id, tag -> WorkshopPlatform.fluidTagged(id, tag));
            if (fuel == null) continue;
            var fluids = new ArrayList<FluidAmount>();
            addFluidIfRegistered(fluids, id, 1000);
            if (fluids.isEmpty()) continue;
            result.add(
                    new MachineRecipe(
                            "semifluid_fuel_" + (idx++),
                            List.of(),
                            List.copyOf(fluids),
                            List.of(),
                            List.of(),
                            fuel.euPerTick() + " FE/t (" + (fuel.euPerMb() * 1000L) + " FE/B)"));
        }
        return result;
    }

    private static List<MachineRecipe> fluidHeatGeneratorRecipes() {
        var result = new ArrayList<MachineRecipe>();
        int idx = 0;
        for (var id : registeredFuelCandidates()) {
            var fuel =
                    FluidFuelRegistry.findFluidHeat(
                            id, tag -> WorkshopPlatform.fluidTagged(id, tag));
            if (fuel == null) continue;
            var fluids = new ArrayList<FluidAmount>();
            addFluidIfRegistered(fluids, id, 1000);
            if (fluids.isEmpty()) continue;
            result.add(
                    new MachineRecipe(
                            "fluid_heat_fuel_" + (idx++),
                            List.of(),
                            List.copyOf(fluids),
                            List.of(),
                            List.of(),
                            fuel.huPerTick() + " hU/t"));
        }
        return result;
    }

    private static List<MachineRecipe> chemicalSprayRecipes() {
        var result = new ArrayList<MachineRecipe>();
        int idx = 0;
        for (var agent : PortableSprayRegistry.allChemicalAgents()) {
            if (agent.isTag()) continue;
            var fluids = new ArrayList<FluidAmount>();
            addFluidIfRegistered(fluids, agent.fluidIdOrTag(), 1000);
            if (fluids.isEmpty()) continue;
            boolean gas =
                    FluidSpreaderLogic.isGasAgent(
                            agent, () -> WorkshopPlatform.isGaseousFluid(agent.fluidIdOrTag()));
            String dmg;
            if (agent.physicalDamage() > 0.0f && agent.magicDamage() > 0.0f) {
                dmg =
                        ElectricalTooltipCatalog.formatDecimal(agent.physicalDamage())
                                + "+"
                                + ElectricalTooltipCatalog.formatDecimal(agent.magicDamage());
            } else {
                float total = agent.physicalDamage() + agent.magicDamage();
                dmg = ElectricalTooltipCatalog.formatDecimal(total);
            }
            int spreaderMb = FluidSpreaderLogic.fluidMbPerTick(agent);
            String note =
                    (gas ? "Gas" : "Liq")
                            + " · "
                            + dmg
                            + " · "
                            + spreaderMb
                            + "/"
                            + agent.mbPerTick()
                            + " mB/t";
            result.add(
                    new MachineRecipe(
                            "chemical_spray_" + (idx++),
                            List.of(),
                            List.copyOf(fluids),
                            List.of(),
                            List.of(),
                            note));
        }
        return result;
    }

    private static List<MachineRecipe> uuAssemblyRecipes() {
        var result = new ArrayList<MachineRecipe>();
        int idx = 0;
        for (var entry : UuValues.allAssemblyRecipes()) {
            var template = WorkshopPlatform.itemStack(entry.templateId(), 1);
            var uu = WorkshopPlatform.itemStack("mhera:uu_matter", entry.uuCost());
            var output = WorkshopPlatform.itemStack(entry.outputId(), entry.outputCount());
            if (!template.isEmpty() && !uu.isEmpty() && !output.isEmpty()) {
                result.add(
                        new MachineRecipe(
                                "uu_assembly_" + (idx++),
                                List.of(
                                        new ItemInput(null, 1, List.of(template)),
                                        new ItemInput(null, entry.uuCost(), List.of(uu))),
                                List.of(),
                                List.of(output),
                                List.of(),
                                ""));
            }
        }
        return result;
    }

    private static List<MachineRecipe> chemicalPoolRecipes(
            Map<String, List<Item>> tagCache, boolean heated) {
        var result = new ArrayList<MachineRecipe>();
        int idx = 0;
        String prefix = heated ? "heated_chemical_reaction_pool_" : "chemical_reaction_pool_";
        for (var recipe : ChemicalReactionRecipes.all(heated)) {
            var itemInputs = new ArrayList<ItemInput>();
            boolean valid = true;
            for (var in : recipe.itemInputs()) {
                var resolved = resolveInput(in.idOrTag(), in.count(), tagCache);
                if (resolved == null) {
                    valid = false;
                    break;
                }
                itemInputs.add(resolved);
            }
            if (!valid) continue;
            var fluidInputs = new ArrayList<FluidAmount>();
            for (var fl : recipe.fluidInputs()) {
                addFluidIfRegistered(fluidInputs, fl.fluidId(), fl.amountMb());
            }
            if (fluidInputs.size() != recipe.fluidInputs().size()) continue;
            var itemOutputs = new ArrayList<ItemStack>();
            for (var out : recipe.itemOutputs()) {
                var stack = WorkshopPlatform.itemStack(out.itemId(), out.count());
                if (!stack.isEmpty()) itemOutputs.add(stack);
            }
            if (itemOutputs.size() != recipe.itemOutputs().size()) continue;
            var fluidOutputs = new ArrayList<FluidAmount>();
            for (var fl : recipe.fluidOutputs()) {
                addFluidIfRegistered(fluidOutputs, fl.fluidId(), fl.amountMb());
            }
            if (fluidOutputs.size() != recipe.fluidOutputs().size()) continue;
            if ((itemInputs.isEmpty() && fluidInputs.isEmpty())
                    || (itemOutputs.isEmpty() && fluidOutputs.isEmpty())) {
                continue;
            }
            String note =
                    (heated
                                    ? "["
                                            + recipe.heatTier()
                                                    .id()
                                                    .toUpperCase(java.util.Locale.ROOT)
                                            + "] "
                                    : "")
                            + recipe.effectiveEnergyPerTick()
                            + " FE/t · "
                            + recipe.duration()
                            + "t";
            if (recipe.requiresFluidExpansion()) note += " [3L]";
            if (recipe.requiresItemTray()) note += " [6I]";
            result.add(
                    new MachineRecipe(
                            prefix + (idx++),
                            List.copyOf(itemInputs),
                            List.copyOf(fluidInputs),
                            List.copyOf(itemOutputs),
                            List.copyOf(fluidOutputs),
                            note));
        }
        return result;
    }

    private static void addFluidIfRegistered(
            List<FluidAmount> target, String fluidId, int amountMb) {
        if (amountMb > 0 && !WorkshopPlatform.fluid(fluidId, amountMb).isEmpty()) {
            target.add(new FluidAmount(fluidId, amountMb));
        }
    }

    static ItemStack icon(CategorySpec category) {
        return WorkshopPlatform.itemStack(category.iconItemId(), 1);
    }

    static List<ItemStack> catalysts(CategorySpec category) {
        var ids = new LinkedHashSet<String>(category.catalystItemIds());
        ids.addAll(MheraRecipeViewerApi.catalystsFor(category.id()));
        var list = new ArrayList<ItemStack>();
        for (String id : ids) {
            var stack = WorkshopPlatform.itemStack(id, 1);
            if (!stack.isEmpty()) list.add(stack);
        }
        return list;
    }

    static List<ItemStack> smeltingCatalysts() {
        var ids = new LinkedHashSet<String>();
        ids.add("mhera:iron_furnace");
        ids.add("mhera:electric_furnace");
        ids.add("mhera:induction_furnace");
        ids.addAll(MheraRecipeViewerApi.catalystsFor("smelting"));
        var list = new ArrayList<ItemStack>();
        for (String id : ids) {
            var stack = WorkshopPlatform.itemStack(id, 1);
            if (!stack.isEmpty()) list.add(stack);
        }
        return list;
    }

    private static ItemInput resolveInput(
            String spec, int count, Map<String, List<Item>> tagCache) {
        if (!spec.startsWith("#")) {
            var stack = WorkshopPlatform.itemStack(spec, count);
            return stack.isEmpty() ? null : new ItemInput(null, count, List.of(stack));
        }
        String rawTag = spec.substring(1);
        var items = resolveTagItems(rawTag, tagCache);
        if (items.isEmpty()) return null;
        var stacks = new ArrayList<ItemStack>(items.size());
        for (Item item : items) {
            stacks.add(new ItemStack(item, count));
        }
        return new ItemInput(displayTag(rawTag), count, List.copyOf(stacks));
    }

    private static List<Item> resolveTagItems(String tag, Map<String, List<Item>> tagCache) {
        return tagCache.computeIfAbsent(
                tag,
                key -> {
                    var items = new LinkedHashSet<Item>();
                    for (Item item : BuiltInRegistries.ITEM) {
                        if (item == Items.AIR) continue;
                        var probe = new ItemStack(item);
                        var id = BuiltInRegistries.ITEM.getKey(item).toString();
                        if (WorkshopPlatform.tagged(probe, key)
                                || WorkshopPlatform.knownTagMember(key, id)) {
                            items.add(item);
                        }
                    }
                    return List.copyOf(items);
                });
    }

    private static String displayTag(String tag) {
        if (!tag.startsWith("forge:")) return tag;
        String path = tag.substring(6);
        if (path.equals("raw_ores")) path = "raw_materials";
        else if (path.startsWith("raw_ores/")) path = "raw_materials/" + path.substring(9);
        else if (path.equals("blocks")) path = "storage_blocks";
        else if (path.startsWith("blocks/")) path = "storage_blocks/" + path.substring(7);
        else if (path.equals("sand")) path = "sands";
        else if (path.startsWith("sand/")) path = "sands/" + path.substring(5);
        else {
            path =
                    switch (path) {
                        case "obsidian" -> "obsidians";
                        case "glass" -> "glass_blocks";
                        case "stone" -> "stones";
                        case "cobblestone" -> "cobblestones";
                        case "gravel" -> "gravels";
                        case "netherrack" -> "netherracks";
                        case "sandstone" -> "sandstone/blocks";
                        case "bone" -> "bones";
                        case "gunpowder" -> "gunpowders";
                        case "shears" -> "tools/shear";
                        case "slimeball", "slimeballs" -> "slime_balls";
                        case "leather" -> "leathers";
                        case "string" -> "strings";
                        case "feather" -> "feathers";
                        case "wrenches", "tools/wrenches" -> "tools/wrench";
                        default -> path;
                    };
        }
        return "c:" + path;
    }
}
