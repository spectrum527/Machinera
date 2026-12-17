package com.machinera.mhera.content;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Immutable, tag-bound processing catalog. A reload builds the complete replacement before
 * publishing it. The twelve optional items stay registered even when they are hidden.
 */
public final class CompatMaterialVisibility {
    /** Optional metals. An external ingot is required for each chain. */
    public static final List<String> METALS = List.of("osmium", "nickel", "zinc");

    /** Machines which accept data-driven single-input processing recipes. */
    public static final List<String> MACHINES =
            List.of("macerator", "compressor", "ore_washer", "centrifuge", "extractor");

    private static final List<String> DEFAULT_ORDER =
            List.of("mhera", "mekanism", "thermal", "create");
    private static final Map<String, String> OWNERS = owners();
    private static final java.util.concurrent.CopyOnWriteArraySet<Runnable> LISTENERS =
            new java.util.concurrent.CopyOnWriteArraySet<>();

    /** All registered optional item identifiers, irrespective of the loaded tags. */
    public static Set<String> itemIds() {
        return OWNERS.keySet();
    }

    /** Registers a client listener during the lifetime of a recipe browser. */
    public static void listen(Runnable listener) {
        LISTENERS.add(listener);
    }

    /** Removes the listener on browser shutdown. */
    public static void unlisten(Runnable listener) {
        LISTENERS.remove(listener);
    }

    private static volatile Snapshot current = new Snapshot(Map.of(), Map.of(), Map.of());

    private CompatMaterialVisibility() {}

    private static Map<String, String> owners() {
        Map<String, String> owners = new LinkedHashMap<>();
        for (String metal : METALS) {
            for (String path :
                    List.of(
                            "crushed_" + metal,
                            "purified_" + metal,
                            metal + "_dust",
                            "small_" + metal + "_dust")) {
                owners.put("mhera:" + path, metal);
            }
        }
        return Map.copyOf(owners);
    }

    /** Registered item or tag reference, with the exact quantity for a single operation. */
    public record Stack(String id, int count) {
        public Stack {
            if (id == null
                    || !id.matches("#?[a-z0-9_.-]+:[a-z0-9_./-]+")
                    || count < 1
                    || count > 64) {
                throw new IllegalArgumentException(
                        "Invalid processing stack: " + id + " x " + count);
            }
        }
    }

    /** A raw rule. Each output contains either a concrete identifier or a tag prefixed by #. */
    public record Rule(
            String id,
            String machine,
            Stack input,
            List<Stack> outputs,
            Map<String, Integer> requirements,
            List<String> mods,
            List<String> priority,
            boolean remove) {
        public Rule {
            if (id == null || id.isBlank() || !MACHINES.contains(machine)) {
                throw new IllegalArgumentException("Invalid processing recipe " + id);
            }
            outputs = List.copyOf(outputs);
            requirements = Map.copyOf(requirements);
            mods = List.copyOf(mods);
            priority = priority.isEmpty() ? DEFAULT_ORDER : List.copyOf(priority);
            if (!remove
                    && (input == null
                            || outputs.isEmpty()
                            || outputs.size()
                                    > (machine.equals("ore_washer") || machine.equals("centrifuge")
                                            ? 3
                                            : 1))) {
                throw new IllegalArgumentException("Invalid input or output slots for " + id);
            }
        }
    }

    /** Fully resolved, concrete inventory operation. */
    public record Resolved(
            String id, Stack input, List<Stack> outputs, Map<String, Integer> requirements) {
        public Resolved {
            outputs = List.copyOf(outputs);
            requirements = Map.copyOf(requirements);
        }

        /** A basic processing machine has one result slot. */
        public ProcessingMachine.Recipe processing() {
            var output = outputs.get(0);
            return new ProcessingMachine.Recipe(
                    input.id(), input.count(), output.id(), output.count());
        }
    }

    /** Read-only catalog shared by execution, giant machines and recipe viewers. */
    public record Snapshot(
            Map<String, String> ingots,
            Map<String, String> smelting,
            Map<String, Map<String, Resolved>> recipes) {
        public Snapshot {
            ingots = Map.copyOf(ingots);
            smelting = Map.copyOf(smelting);
            var frozen = new LinkedHashMap<String, Map<String, Resolved>>();
            recipes.forEach(
                    (machine, map) ->
                            frozen.put(
                                    machine,
                                    Collections.unmodifiableMap(new LinkedHashMap<>(map))));
            recipes = Map.copyOf(frozen);
        }

        /** True for ordinary items and optional items with a usable external endpoint. */
        public boolean visible(String id) {
            String metal = OWNERS.get(id);
            return metal == null || ingots.containsKey(metal);
        }

        /** Concrete operations keyed by the actual registered input. */
        public Map<String, Resolved> forMachine(String machine) {
            return recipes.getOrDefault(machine, Map.of());
        }
    }

    /** Returns one consistent view, initially empty before tags are bound. */
    public static Snapshot current() {
        return current;
    }

    /** Resolves a replacement without changing active machine recipes. */
    public static Snapshot resolve(
            RecipePresenceFilter registry, List<Rule> overrides, Consumer<String> diagnostics) {
        var resolver = new Resolver(registry, diagnostics);
        return resolver.resolve(overrides);
    }

    /** Publishes one previously resolved view at the end of a resource reload. */
    public static void publish(Snapshot snapshot) {
        Snapshot previous = current;
        current = java.util.Objects.requireNonNull(snapshot);
        if (!previous.equals(snapshot)) LISTENERS.forEach(Runnable::run);
    }

    private static final class Resolver {
        private final RecipePresenceFilter registry;
        private final Consumer<String> diagnostics;
        private final Map<String, List<String>> tagMembers = new LinkedHashMap<>();
        private final Map<String, String> ingots = new LinkedHashMap<>();
        private final Map<String, String> smelting = new LinkedHashMap<>();
        private final Map<String, Map<String, Resolved>> resolved = new LinkedHashMap<>();
        private final Set<String> processed = new LinkedHashSet<>();

        Resolver(RecipePresenceFilter registry, Consumer<String> diagnostics) {
            this.registry = registry;
            this.diagnostics = diagnostics;
        }

        private boolean valid(String id) {
            if (id == null || "minecraft:air".equals(id) || !registry.itemExists(id)) return false;
            var metal = OWNERS.get(id);
            return metal == null || ingots.containsKey(metal);
        }

        private List<String> members(String id) {
            if (!id.startsWith("#")) return valid(id) ? List.of(id) : List.of();
            return tagMembers.computeIfAbsent(
                    id,
                    key -> {
                        var result = new LinkedHashSet<String>();
                        String tag = key.substring(1);
                        if (tag.startsWith("forge:") || tag.startsWith("c:")) {
                            tag =
                                    registry.preferredItemTagNamespace()
                                            + tag.substring(tag.indexOf(':'));
                        }
                        for (String alias : ProcessingRecipes.tagAliasCandidates(tag)) {
                            registry.itemTagMembers(alias).stream()
                                    .filter(this::valid)
                                    .sorted()
                                    .forEach(result::add);
                        }
                        return List.copyOf(result);
                    });
        }

        private static Comparator<String> comparator(List<String> priority) {
            return Comparator.<String>comparingInt(
                            id -> {
                                int rank = priority.indexOf(id.substring(0, id.indexOf(':')));
                                return rank < 0 ? priority.size() : rank;
                            })
                    .thenComparing(Comparator.naturalOrder());
        }

        Snapshot resolve(List<Rule> overrides) {
            var definitions = new LinkedHashMap<String, Rule>();
            for (String metal : METALS) {
                var candidates =
                        members("#c:ingots/" + metal).stream()
                                .filter(item -> !item.startsWith("mhera:"))
                                .sorted(comparator(DEFAULT_ORDER))
                                .toList();
                if (candidates.isEmpty()) continue;
                String ingot = candidates.get(0);
                ingots.put(metal, ingot);
                for (String path :
                        List.of("crushed_" + metal, "purified_" + metal, metal + "_dust")) {
                    smelting.put("mhera:" + path, ingot);
                }
                processed.addAll(candidates);
                processed.addAll(members("#c:crushed_raw_materials/" + metal));
                processed.addAll(members("#c:purified_ores/" + metal));
            }
            for (Rule rule : builtin()) definitions.put(rule.id(), rule);
            for (Rule rule : overrides) {
                definitions.remove(rule.id());
                if (!rule.remove() && registry.allModsLoaded(rule.mods()))
                    definitions.put(rule.id(), rule);
            }
            // Exact inputs precede tags. Already processed material can never qualify for doubling.
            definitions.values().stream()
                    .sorted(
                            Comparator.<Rule>comparingInt(
                                            rule -> rule.input().id().startsWith("#") ? 1 : 0)
                                    .thenComparing(Rule::id))
                    .forEach(this::bind);
            for (String ore : List.of("fluorite", "apatite", "cinnabar", "niter", "sulfur")) {
                var candidates = new LinkedHashSet<String>();
                if (ore.equals("sulfur")) candidates.add("mhera:sulfur_dust");
                else {
                    for (String family : List.of("gems", "crystals", "dusts")) {
                        candidates.addAll(members("#c:" + family + "/" + ore));
                    }
                }
                String product =
                        candidates.stream()
                                .filter(this::valid)
                                .min(comparator(DEFAULT_ORDER))
                                .orElse(null);
                if (product == null) continue;
                var id = "mhera:mhera_recipes/macerator/compat_" + ore;
                if (overrides.stream().anyMatch(rule -> id.equals(rule.id()))) continue;
                bind(
                        new Rule(
                                id,
                                "macerator",
                                new Stack("#c:ores/" + ore, 1),
                                List.of(new Stack(product, 2)),
                                Map.of(),
                                List.of(),
                                DEFAULT_ORDER,
                                false));
            }
            return new Snapshot(ingots, smelting, resolved);
        }

        private void bind(Rule rule) {
            var inputs = members(rule.input().id());
            if (inputs.isEmpty()) return;
            var outputs = new ArrayList<Stack>();
            for (var output : rule.outputs()) {
                String item =
                        members(output.id()).stream().min(comparator(rule.priority())).orElse(null);
                if (item == null) {
                    diagnostics.accept(rule.id() + " inactive: unresolved result " + output.id());
                    return;
                }
                outputs.add(new Stack(item, output.count()));
            }
            var table = resolved.computeIfAbsent(rule.machine(), ignored -> new LinkedHashMap<>());
            for (String input : inputs) {
                if (rule.machine().equals("macerator")
                        && outputs.get(0).count() > 1
                        && (processed.contains(input) || OWNERS.containsKey(input))) {
                    diagnostics.accept(rule.id() + " cannot double processed item " + input);
                    continue;
                }
                var match =
                        new Resolved(
                                rule.id(),
                                new Stack(input, rule.input().count()),
                                outputs,
                                rule.requirements());
                var prior = table.putIfAbsent(input, match);
                if (prior != null && !prior.outputs().equals(match.outputs())) {
                    diagnostics.accept(
                            input
                                    + " matches "
                                    + prior.id()
                                    + " and "
                                    + rule.id()
                                    + ", using "
                                    + prior.id());
                }
            }
        }
    }

    private static Stack stack(String token) {
        int at = token.lastIndexOf('@');
        return new Stack(token.substring(0, at), Integer.parseInt(token.substring(at + 1)));
    }

    private static List<Rule> builtin() {
        var result = new ArrayList<Rule>();
        for (String row : IndustrialMaterials.rows("processing-recipes.tsv")) {
            String[] fields = row.split("\t");
            if (!fields[1].startsWith(fields[0] + "/compat_")) continue;
            result.add(
                    new Rule(
                            "mhera:mhera_recipes/" + fields[1],
                            fields[0],
                            new Stack(fields[2], Integer.parseInt(fields[3])),
                            List.of(new Stack(fields[4], Integer.parseInt(fields[5]))),
                            Map.of(),
                            List.of(),
                            DEFAULT_ORDER,
                            false));
        }
        for (String row : IndustrialMaterials.rows("workshop-recipes.tsv")) {
            String[] fields = row.split("\t");
            // Only the single-input ore processors carry water/heat requirements here.
            if (!MACHINES.contains(fields[0]) || !fields[1].startsWith(fields[0] + "/compat_"))
                continue;
            var outputs =
                    java.util.Arrays.stream(fields[3].split(","))
                            .map(CompatMaterialVisibility::stack)
                            .toList();
            String key = fields[0].equals("ore_washer") ? "amount" : "minHeat";
            int value =
                    Integer.parseInt(
                            fields[4].substring(
                                    fields[4].indexOf(':') + 1, fields[4].length() - 1));
            result.add(
                    new Rule(
                            "mhera:mhera_recipes/" + fields[1],
                            fields[0],
                            stack(fields[2]),
                            outputs,
                            Map.of(key, value),
                            List.of(),
                            DEFAULT_ORDER,
                            false));
        }
        return result;
    }
}
