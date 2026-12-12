package com.machinera.mhera.api.crop;

import static com.machinera.mhera.api.crop.CropData.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;

/** Compiles rule conditions and algorithm parameters once, never while choosing a parent. */
final class CropRules {
    private static final Set<String> STAGES =
            Set.of("growth", "breeding", "inheritance", "harvest");
    final Stage<CropRegistrar.Growth> growth;
    final Stage<CropRegistrar.Breeding> breeding;
    final Stage<CropRegistrar.Inheritance> inheritance;
    final Stage<CropRegistrar.Harvest> harvest;
    final Set<String> unavailableFrames;

    CropRules(CropCatalog catalog, CropRegistrar registry, String profile, List<String> missing) {
        for (var name : List.of("rules", "groups")) {
            catalog.data(name)
                    .forEach(
                            (key, data) -> {
                                if (!STAGES.contains(string(data, "stage", "")))
                                    throw bad(key + ".stage", STAGES.toString());
                            });
        }
        for (var entry : catalog.data("frames").entrySet()) {
            var frame = entry.getValue();
            if (!STAGES.containsAll(object(frame, "algorithms").keySet())
                    || !STAGES.containsAll(strings(frame, "allow_override")))
                throw bad(entry.getKey() + ".algorithms", STAGES.toString());
        }
        var profiles = catalog.data("profiles");
        for (var entry : profiles.entrySet()) {
            if (!STAGES.containsAll(object(entry.getValue(), "defaults").keySet()))
                throw bad(entry.getKey() + ".defaults", STAGES.toString());
        }
        var selected = profiles.get(profile);
        if (selected == null && !profile.equals("mhera:standard"))
            missing.add("profile " + profile);
        Map<String, Object> defaults = selected == null ? Map.of() : object(selected, "defaults");
        var compiler =
                new Compiler(
                        catalog,
                        registry,
                        defaults,
                        missing,
                        selected != null || profile.equals("mhera:standard"));
        growth = compiler.stage("growth", registry.growth);
        breeding = compiler.stage("breeding", registry.breeding);
        inheritance = compiler.stage("inheritance", registry.inheritance);
        harvest = compiler.stage("harvest", registry.harvest);
        // An explicitly bound frame needs its provider even if a rule could override it.
        // Otherwise a partially uninstalled addon could consume the saved plant or its inputs.
        var unavailable = new HashSet<String>();
        for (var stage : List.<Stage<?>>of(growth, breeding, inheritance, harvest)) {
            stage.frames.forEach(
                    (id, binding) -> {
                        if (binding.algorithm() == null) unavailable.add(id);
                    });
        }
        unavailableFrames = Set.copyOf(unavailable);
    }

    private record Binding<T>(T algorithm, boolean allowOverride) {}

    private record Rule<T>(String id, int priority, Predicate<CropContext> condition, T algorithm) {
        boolean applies(CropContext ctx) {
            return algorithm != null && condition != null && condition.test(ctx);
        }
    }

    private record Weighted<T>(Rule<T> rule, int weight) {}

    /** Each independent rule and each explicit group takes exactly one place in the order. */
    private record Choice<T>(String id, int priority, List<Weighted<T>> options) {
        T choose(CropContext context, CropRandom random) {
            if (options.size() == 1) {
                var rule = options.get(0).rule();
                return rule.applies(context) ? rule.algorithm() : null;
            }
            var matches = new ArrayList<Weighted<T>>();
            int total = 0;
            for (var option : options) {
                if (option.rule().applies(context)) {
                    matches.add(option);
                    total += option.weight();
                }
            }
            if (matches.isEmpty()) return null;
            if (matches.size() == 1) return matches.get(0).rule().algorithm();
            int pick = random.nextInt(total);
            for (var match : matches) {
                pick -= match.weight();
                if (pick < 0) return match.rule().algorithm();
            }
            throw new IllegalArgumentException("Random source returned an out-of-range value");
        }
    }

    static final class Stage<T> {
        private final Map<String, Binding<T>> frames = new TreeMap<>();
        private final Map<String, Binding<T>> species = new TreeMap<>();
        private final List<Choice<T>> choices = new ArrayList<>();
        private final T fallback;

        private Stage(T fallback) {
            this.fallback = fallback;
        }

        T select(CropContext ctx, String speciesId, CropRandom random) {
            if (ctx.catalog().rules.unavailableFrames.contains(ctx.plot().frameId())) return null;
            var pinned = frames.get(ctx.plot().frameId());
            if (pinned != null && !pinned.allowOverride()) return pinned.algorithm();
            for (var choice : choices) {
                var algorithm = choice.choose(ctx, random);
                if (algorithm != null) return algorithm;
            }
            if (pinned != null) return pinned.algorithm();
            var plant = speciesId == null ? null : species.get(speciesId);
            return plant != null ? plant.algorithm() : fallback;
        }
    }

    private record Compiler(
            CropCatalog catalog,
            CropRegistrar registry,
            Map<String, Object> defaults,
            List<String> missing,
            boolean profilePresent) {
        <T> Stage<T> stage(String name, Map<String, CropRegistrar.Factory<T>> factories) {
            var fallback = defaults.getOrDefault(name, "mhera:default_" + name);
            var stage =
                    new Stage<>(
                            profilePresent ? bind(factories, fallback, "default " + name) : null);
            catalog.frames()
                    .forEach(
                            (id, frame) -> {
                                var ref = object(frame.data(), "algorithms").get(name);
                                if (ref != null)
                                    stage.frames.put(
                                            id,
                                            new Binding<>(
                                                    bind(factories, ref, id),
                                                    strings(frame.data(), "allow_override")
                                                            .contains(name)));
                            });
            catalog.species()
                    .forEach(
                            (id, crop) -> {
                                var ref = object(crop.data(), name);
                                if (ref.containsKey("algorithm"))
                                    stage.species.put(
                                            id, new Binding<>(bind(factories, ref, id), false));
                            });
            var rules = new TreeMap<String, Rule<T>>();
            catalog.data("rules")
                    .forEach(
                            (id, rule) -> {
                                if (!name.equals(rule.get("stage"))) return;
                                try {
                                    var when = condition(object(rule, "when"));
                                    T algorithm = bind(factories, rule, id);
                                    rules.put(id, new Rule<>(id, priority(rule), when, algorithm));
                                } catch (RuntimeException e) {
                                    throw CropCatalog.invalid("rules/" + id, e);
                                }
                            });
            var grouped = new HashSet<String>();
            catalog.data("groups")
                    .forEach(
                            (id, group) -> {
                                if (!name.equals(group.get("stage"))) return;
                                try {
                                    if (catalog.data("rules").containsKey(id))
                                        throw bad("group id", "distinct from rule ids");
                                    int priority = priority(group);
                                    int total = 0;
                                    var options = new ArrayList<Weighted<T>>();
                                    var members = array(group, "members");
                                    if (members.isEmpty()) throw bad("members", "a nonempty list");
                                    for (var item : members) {
                                        var member = object(item, "members");
                                        String key = id(string(member, "rule", null));
                                        if (!grouped.add(key)
                                                || catalog.data("groups").containsKey(key))
                                            throw bad(key, "a unique non-group rule");
                                        int weight =
                                                integer(member, "weight", 1, 1, Integer.MAX_VALUE);
                                        total = Math.addExact(total, weight);
                                        var rule = rules.get(key);
                                        if (rule == null
                                                && !catalog.data("rules").containsKey(key)) {
                                            missing.add(id + " requires rule " + key);
                                            continue;
                                        }
                                        if (rule == null || rule.priority() != priority)
                                            throw bad(
                                                    key,
                                                    "in the same stage and priority as its group");
                                        options.add(new Weighted<>(rule, weight));
                                    }
                                    options.sort(
                                            Comparator.comparing(option -> option.rule().id()));
                                    stage.choices.add(new Choice<>(id, priority, options));
                                } catch (RuntimeException e) {
                                    throw CropCatalog.invalid("groups/" + id, e);
                                }
                            });
            rules.forEach(
                    (id, rule) -> {
                        if (!grouped.contains(id))
                            stage.choices.add(
                                    new Choice<>(
                                            id, rule.priority(), List.of(new Weighted<>(rule, 1))));
                    });
            stage.choices.sort(
                    Comparator.<Choice<T>>comparingInt(Choice::priority)
                            .reversed()
                            .thenComparing(Choice::id));
            return stage;
        }

        private static int priority(Map<String, Object> data) {
            return integer(data, "priority", 0, Integer.MIN_VALUE, Integer.MAX_VALUE);
        }

        private <T> T bind(
                Map<String, CropRegistrar.Factory<T>> factories, Object raw, String source) {
            var spec =
                    raw instanceof String name
                            ? Map.<String, Object>of("algorithm", name)
                            : object(raw, "algorithm");
            String key = id(string(spec, "algorithm", null));
            var params = object(spec, "params");
            var factory = factories.get(key);
            if (factory == null) {
                missing.add(source + " requires algorithm " + key);
                return null;
            }
            try {
                T algorithm =
                        Objects.requireNonNull(
                                factory.create(params), key + " returned a null algorithm");
                if (key.equals("mhera:fixed_cross")
                        && (!hasSpecies(source, string(params, "offspring", null))
                                || !strings(params, "parents").stream()
                                        .allMatch(parent -> hasSpecies(source, parent))))
                    return null;
                return algorithm;
            } catch (RuntimeException e) {
                throw CropCatalog.invalid(source + "/" + key, e);
            }
        }

        private boolean hasSpecies(String source, String key) {
            var species = catalog.species(key);
            if (species != null && species.available()) return true;
            missing.add(source + " requires species " + key);
            return false;
        }

        private Predicate<CropContext> condition(Map<String, Object> data) {
            if (data.isEmpty()) return context -> true;
            String type = id(string(data, "type", null));
            if (type.equals("mhera:all") || type.equals("mhera:any") || type.equals("mhera:not")) {
                var children = new ArrayList<Predicate<CropContext>>();
                for (var raw : array(data, "conditions")) {
                    var child = condition(object(raw, "conditions"));
                    if (child == null) return null;
                    children.add(child);
                }
                if (children.isEmpty() || type.equals("mhera:not") && children.size() != 1)
                    throw bad(type + ".conditions", "nonempty, with exactly one child for not");
                return switch (type) {
                    case "mhera:not" -> children.get(0).negate();
                    case "mhera:all" -> ctx -> children.stream().allMatch(p -> p.test(ctx));
                    default -> ctx -> children.stream().anyMatch(p -> p.test(ctx));
                };
            }
            var factory = registry.conditions.get(type);
            if (factory == null) {
                missing.add("condition " + type);
                return null;
            }
            var predicate =
                    Objects.requireNonNull(factory.create(data), "Missing predicate " + type);
            if (type.equals("mhera:parents")
                    && !strings(data, "parents").stream()
                            .allMatch(parent -> hasSpecies(type, parent))) return null;
            if (type.equals("mhera:species") && !hasSpecies(type, string(data, "id", null)))
                return null;
            if (type.equals("mhera:frame") && catalog.frame(string(data, "id", null)) == null) {
                missing.add("condition requires frame " + data.get("id"));
                return null;
            }
            return predicate;
        }
    }
}
