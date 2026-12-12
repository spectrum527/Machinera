package com.machinera.mhera.api.crop;

import com.machinera.mhera.api.crop.HarvestResult.Output;
import com.machinera.mhera.content.CropMatronLogic;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Validated, immutable crop-care catalog. Each input is an alternative source of a full dose. Fluid
 * amounts are in millibuckets, item amounts in units. A remainder applies only to items.
 */
public final class CropCareRecipes {

    private final List<Recipe> items;
    private final Map<String, Recipe> fluids;

    private CropCareRecipes(List<Recipe> items, Map<String, Recipe> fluids) {
        this.items = List.copyOf(items);
        this.fluids = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(fluids));
    }

    /** An immutable care dose and its optional container returns, in declaration order. */
    public record Recipe(
            String id,
            int priority,
            String input,
            boolean tag,
            int quantity,
            int cost,
            int nutrients,
            int hydration,
            int protection,
            List<Output> remainders) {
        /** Freezes the remainder list. */
        public Recipe {
            remainders = List.copyOf(remainders);
        }
    }

    /** Matches the highest-priority recipe independently of stack size or registration order. */
    public Recipe item(String id, Predicate<String> tagged) {
        for (var recipe : items) {
            if (recipe.tag ? tagged.test(recipe.input) : recipe.input.equals(id)) return recipe;
        }
        return null;
    }

    /** Returns the first recipe for each exact fluid ID in deterministic pull order. */
    public Map<String, Recipe> fluids() {
        return fluids;
    }

    /** Parses one candidate reload, rejecting invalid amounts and unsupported effects up front. */
    static CropCareRecipes parse(Map<String, Map<String, Object>> definitions) {
        var items = new ArrayList<Recipe>();
        var liquid = new ArrayList<Recipe>();
        definitions.forEach(
                (key, spec) -> {
                    try {
                        parse(key, spec, items, liquid);
                    } catch (IllegalArgumentException e) {
                        throw new IllegalArgumentException(
                                "care/" + key + ": " + e.getMessage(), e);
                    }
                });
        var order = Comparator.comparingInt(Recipe::priority).reversed().thenComparing(Recipe::id);
        items.sort(order);
        liquid.sort(order);
        var fluids = new LinkedHashMap<String, Recipe>();
        for (var recipe : liquid) fluids.putIfAbsent(recipe.input(), recipe);
        return new CropCareRecipes(items, fluids);
    }

    private static void parse(
            String key, Map<String, Object> spec, List<Recipe> items, List<Recipe> fluids) {
        int priority = CropData.integer(spec, "priority", 0, Integer.MIN_VALUE, Integer.MAX_VALUE);
        var costs = CropData.object(spec, "cost");
        int eu = CropData.integer(costs, "machine_eu", CropMatronLogic.ACTION_ENERGY_EU, 0, 10_000);
        int nutrients = 0, water = 0, protection = 0;
        for (var effect : entries(spec, "effects", true)) {
            int amount = CropData.integer(effect, "amount", 0, 1, 200);
            switch (id(effect, "type")) {
                case "mhera:nutrients" -> nutrients += amount;
                case "mhera:hydration" -> water += amount;
                case "mhera:protection" -> protection += amount;
                default ->
                        throw new IllegalArgumentException(
                                "unsupported care effect " + effect.get("type"));
            }
        }
        if (nutrients > 200 || water > 200 || protection > 200)
            throw new IllegalArgumentException("combined effect exceeds 200");
        var remainders = new ArrayList<Output>();
        for (var output : entries(spec, "remainder", false))
            remainders.add(
                    new Output(id(output, "item"), CropData.integer(output, "count", 1, 1, 64)));
        for (var input : entries(spec, "inputs", true)) {
            boolean tag = input.containsKey("tag"), fluid = input.containsKey("fluid");
            if ((tag ? 1 : 0) + (fluid ? 1 : 0) + (input.containsKey("item") ? 1 : 0) != 1)
                throw new IllegalArgumentException(
                        "each input needs exactly one item, tag or fluid");
            String material = id(input, fluid ? "fluid" : tag ? "tag" : "item");
            int quantity =
                    fluid
                            ? CropData.integer(
                                    input, "amount", 0, 1, CropMatronLogic.TANK_CAPACITY_MB)
                            : CropData.integer(input, "count", 1, 1, 64);
            (fluid ? fluids : items)
                    .add(
                            new Recipe(
                                    key,
                                    priority,
                                    material,
                                    tag,
                                    quantity,
                                    eu,
                                    nutrients,
                                    water,
                                    protection,
                                    fluid ? List.of() : remainders));
        }
    }

    private static List<Map<String, Object>> entries(
            Map<String, Object> data, String field, boolean required) {
        var list = CropData.array(data, field);
        if (required && list.isEmpty() || list.size() > 64)
            throw new IllegalArgumentException("invalid " + field + " list");
        return list.stream().map(entry -> CropData.object(entry, field)).toList();
    }

    private static String id(Map<String, Object> entry, String field) {
        return CropData.id(CropData.text(entry.get(field), field));
    }
}
