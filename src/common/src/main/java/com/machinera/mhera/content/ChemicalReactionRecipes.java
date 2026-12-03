package com.machinera.mhera.content;

import com.machinera.mhera.content.ChemicalReactionRecipe.FluidAmount;
import com.machinera.mhera.content.ChemicalReactionRecipe.ItemIngredient;
import com.machinera.mhera.content.ChemicalReactionRecipe.ItemOutput;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Authoritative registry of Chemical Reaction Pool recipes, initialized from the packaged {@code
 * chemical-reaction-recipes.tsv} specification and overlayable at runtime by server datapacks.
 */
public final class ChemicalReactionRecipes {
    private static final String RESOURCE =
            "/com/machinera/mhera/content/chemical-reaction-recipes.tsv";
    private static final List<ChemicalReactionRecipe> BUILTIN = loadBuiltin();
    private static final Map<String, ChemicalReactionRecipe> ADDONS = new LinkedHashMap<>();
    private static List<ChemicalReactionRecipe> datapackOverlay = List.of();
    private static volatile List<ChemicalReactionRecipe> active = BUILTIN;
    private static volatile Map<String, ChemicalReactionRecipe> byId = index(BUILTIN);

    private static final Pattern FLUID_ARRAY =
            Pattern.compile("\"(fluid_inputs|fluid_outputs)\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL);
    private static final Pattern ITEM_IN_ARRAY =
            Pattern.compile("\"item_inputs\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL);
    private static final Pattern ITEM_OUT_ARRAY =
            Pattern.compile("\"item_outputs\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL);
    private static final Pattern OBJECT_PATTERN = Pattern.compile("\\{([^}]*)\\}");
    private static final Pattern STRING_FIELD =
            Pattern.compile("\"([a-zA-Z0-9_]+)\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern INT_FIELD = Pattern.compile("\"([a-zA-Z0-9_]+)\"\\s*:\\s*(\\d+)");

    private ChemicalReactionRecipes() {}

    /** Built-in packaged recipes in deterministic declaration order. */
    public static List<ChemicalReactionRecipe> builtin() {
        return BUILTIN;
    }

    /** Active recipe catalog (datapack-merged when loaded on a server, built-in otherwise). */
    public static List<ChemicalReactionRecipe> all() {
        return active;
    }

    /** Looks up an active recipe by qualified recipe ID, or returns {@code null}. */
    public static ChemicalReactionRecipe byId(String id) {
        return id == null || id.isEmpty() ? null : byId.get(id);
    }

    /** Returns the zero-based index of {@code id} in {@link #all()}, or {@code -1} if absent. */
    public static int indexOf(String id) {
        if (id == null || id.isEmpty()) return -1;
        var list = active;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id().equals(id)) return i;
        }
        return -1;
    }

    /** Returns the recipe at {@code index}, or {@code null} if out of range. */
    public static ChemicalReactionRecipe at(int index) {
        var list = active;
        return index >= 0 && index < list.size() ? list.get(index) : null;
    }

    /**
     * Registers default recipes contributed by an ecosystem addon (such as Ecolera) so they are
     * visible on both server and client (including JEI/EMI and multiplayer clients) while remaining
     * overridable by server datapacks under {@code data/<namespace>/chemical_reaction/*.json}.
     */
    public static synchronized void registerAddon(List<ChemicalReactionRecipe> recipes) {
        if (recipes == null || recipes.isEmpty()) return;
        for (var recipe : recipes) {
            if (recipe != null) {
                ADDONS.put(recipe.id(), recipe);
            }
        }
        rebuildActive();
    }

    /** Registers a single default addon recipe (see {@link #registerAddon(List)}). */
    public static synchronized void registerAddon(ChemicalReactionRecipe recipe) {
        if (recipe == null) return;
        ADDONS.put(recipe.id(), recipe);
        rebuildActive();
    }

    /** Removes all addon-registered recipes (intended for isolated unit tests). */
    static synchronized void clearAddons() {
        ADDONS.clear();
        rebuildActive();
    }

    /**
     * Replaces the active catalog with datapack-loaded recipes merged over built-in and addon
     * defaults. If {@code loaded} is empty, defaults remain active so gameplay never degrades.
     */
    public static synchronized void applyDatapack(List<ChemicalReactionRecipe> loaded) {
        datapackOverlay = loaded == null || loaded.isEmpty() ? List.of() : List.copyOf(loaded);
        rebuildActive();
    }

    /**
     * Restores the active recipe catalog to built-in plus addon defaults without datapack overlay.
     */
    public static synchronized void resetToBuiltin() {
        datapackOverlay = List.of();
        rebuildActive();
    }

    private static void rebuildActive() {
        var merged = new LinkedHashMap<String, ChemicalReactionRecipe>();
        for (var recipe : BUILTIN) {
            merged.put(recipe.id(), recipe);
        }
        merged.putAll(ADDONS);
        for (var recipe : datapackOverlay) {
            merged.put(recipe.id(), recipe);
        }
        var copy = List.copyOf(merged.values());
        active = copy;
        byId = index(copy);
    }

    /**
     * Parses a single datapack JSON definition into a {@link ChemicalReactionRecipe}. Throws {@link
     * IllegalArgumentException} on malformed or out-of-bounds definitions.
     */
    public static ChemicalReactionRecipe parseJson(String id, String json) {
        if (id == null || id.isBlank() || json == null || json.isBlank()) {
            throw new IllegalArgumentException("Empty chemical reaction recipe JSON");
        }
        List<FluidAmount> fluidIn = List.of();
        List<FluidAmount> fluidOut = List.of();
        Matcher fm = FLUID_ARRAY.matcher(json);
        while (fm.find()) {
            String key = fm.group(1);
            var parsed = parseFluidsJson(fm.group(2));
            if (key.equals("fluid_inputs")) fluidIn = parsed;
            else fluidOut = parsed;
        }
        List<ItemIngredient> itemIn = List.of();
        Matcher im = ITEM_IN_ARRAY.matcher(json);
        if (im.find()) {
            itemIn = parseItemInputsJson(im.group(1));
        }
        List<ItemOutput> itemOut = List.of();
        Matcher om = ITEM_OUT_ARRAY.matcher(json);
        if (om.find()) {
            itemOut = parseItemOutputsJson(om.group(1));
        }
        String top = stripArrays(json);
        int duration = intField(top, "duration", 100);
        int energyPerTick =
                intField(top, "energy_per_tick", ChemicalPoolLogic.BASE_ENERGY_PER_TICK);
        return new ChemicalReactionRecipe(
                id, fluidIn, itemIn, fluidOut, itemOut, duration, energyPerTick);
    }

    private static String stripArrays(String json) {
        StringBuilder out = new StringBuilder(json.length());
        int depth = 0;
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '[') depth++;
            else if (c == ']') depth = Math.max(0, depth - 1);
            else if (depth == 0) out.append(c);
        }
        return out.toString();
    }

    private static List<FluidAmount> parseFluidsJson(String body) {
        var result = new ArrayList<FluidAmount>();
        Matcher obj = OBJECT_PATTERN.matcher(body);
        while (obj.find()) {
            String fields = obj.group(1);
            String fluid = stringField(fields, "fluid");
            if (fluid.isEmpty()) fluid = stringField(fields, "id");
            int amount = intField(fields, "amount", 0);
            result.add(new FluidAmount(fluid, amount));
        }
        return result;
    }

    private static List<ItemIngredient> parseItemInputsJson(String body) {
        var result = new ArrayList<ItemIngredient>();
        Matcher obj = OBJECT_PATTERN.matcher(body);
        while (obj.find()) {
            String fields = obj.group(1);
            String tag = stringField(fields, "tag");
            String item = stringField(fields, "item");
            if (item.isEmpty()) item = stringField(fields, "id");
            String ref = !tag.isEmpty() ? (tag.startsWith("#") ? tag : "#" + tag) : item;
            int count = intField(fields, "count", 1);
            result.add(new ItemIngredient(ref, count));
        }
        return result;
    }

    private static List<ItemOutput> parseItemOutputsJson(String body) {
        var result = new ArrayList<ItemOutput>();
        Matcher obj = OBJECT_PATTERN.matcher(body);
        while (obj.find()) {
            String fields = obj.group(1);
            String item = stringField(fields, "item");
            if (item.isEmpty()) item = stringField(fields, "id");
            int count = intField(fields, "count", 1);
            result.add(new ItemOutput(item, count));
        }
        return result;
    }

    private static String stringField(String text, String name) {
        Matcher matcher = STRING_FIELD.matcher(text);
        while (matcher.find()) {
            if (matcher.group(1).equals(name)) return matcher.group(2);
        }
        return "";
    }

    private static int intField(String text, String name, int fallback) {
        Matcher matcher = INT_FIELD.matcher(text);
        while (matcher.find()) {
            if (matcher.group(1).equals(name)) return Integer.parseInt(matcher.group(2));
        }
        return fallback;
    }

    private static List<ChemicalReactionRecipe> loadBuiltin() {
        var stream = ChemicalReactionRecipes.class.getResourceAsStream(RESOURCE);
        if (stream == null) {
            throw new IllegalStateException("Missing packaged resource " + RESOURCE);
        }
        var recipes = new ArrayList<ChemicalReactionRecipe>();
        try (var reader =
                new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            reader.readLine();
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank()) continue;
                var cols = line.split("\t", -1);
                if (cols.length < 7) {
                    throw new IllegalStateException("Malformed chemical reaction row: " + line);
                }
                recipes.add(
                        new ChemicalReactionRecipe(
                                cols[0].trim(),
                                parseFluidList(cols[1]),
                                parseItemInputs(cols[2]),
                                parseFluidList(cols[3]),
                                parseItemOutputs(cols[4]),
                                Integer.parseInt(cols[5].trim()),
                                Integer.parseInt(cols[6].trim())));
            }
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot read " + RESOURCE, failure);
        }
        return List.copyOf(recipes);
    }

    private static List<FluidAmount> parseFluidList(String cell) {
        if (cell == null || cell.isBlank()) return List.of();
        var list = new ArrayList<FluidAmount>();
        for (String token : cell.split(",")) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) continue;
            int split = trimmed.lastIndexOf('@');
            list.add(
                    new FluidAmount(
                            trimmed.substring(0, split).trim(),
                            Integer.parseInt(trimmed.substring(split + 1).trim())));
        }
        return List.copyOf(list);
    }

    private static List<ItemIngredient> parseItemInputs(String cell) {
        if (cell == null || cell.isBlank()) return List.of();
        var list = new ArrayList<ItemIngredient>();
        for (String token : cell.split(",")) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) continue;
            int split = trimmed.lastIndexOf('@');
            list.add(
                    new ItemIngredient(
                            trimmed.substring(0, split).trim(),
                            Integer.parseInt(trimmed.substring(split + 1).trim())));
        }
        return List.copyOf(list);
    }

    private static List<ItemOutput> parseItemOutputs(String cell) {
        if (cell == null || cell.isBlank()) return List.of();
        var list = new ArrayList<ItemOutput>();
        for (String token : cell.split(",")) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) continue;
            int split = trimmed.lastIndexOf('@');
            list.add(
                    new ItemOutput(
                            trimmed.substring(0, split).trim(),
                            Integer.parseInt(trimmed.substring(split + 1).trim())));
        }
        return List.copyOf(list);
    }

    private static Map<String, ChemicalReactionRecipe> index(List<ChemicalReactionRecipe> list) {
        var map = new LinkedHashMap<String, ChemicalReactionRecipe>(list.size());
        for (var recipe : list) {
            map.put(recipe.id(), recipe);
        }
        return Map.copyOf(map);
    }
}
