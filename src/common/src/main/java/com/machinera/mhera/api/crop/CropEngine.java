package com.machinera.mhera.api.crop;

import static com.machinera.mhera.api.crop.CropData.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Platform-neutral crop operations. All decisions are previews. Only the world adapter may apply a
 * result and then notify {@link #committed}. Unselected algorithms are never invoked.
 */
public final class CropEngine {
    private CropEngine() {}

    static void install(CropRegistrar r) {
        r.growth("mhera:default_growth", params -> CropEngine::defaultGrowth);
        r.growth("mhera:fixed_points", params -> (ctx, random) -> growth(ctx, random, true));
        r.breeding("mhera:default_breeding", params -> CropEngine::defaultBreeding);
        r.breeding("mhera:fixed_cross", CropEngine::fixedCross);
        r.inheritance("mhera:default_inheritance", params -> CropEngine::defaultInheritance);
        r.harvest("mhera:default_harvest", params -> CropEngine::defaultHarvest);
        r.condition("mhera:raining", params -> ctx -> ctx.environment().raining());
        r.condition("mhera:crossed", params -> ctx -> ctx.plot().crossed());
        r.condition(
                "mhera:light",
                params -> {
                    int min = integer(params, "min", 0, 0, 15);
                    int max = integer(params, "max", 15, min, 15);
                    return ctx ->
                            ctx.environment().light() >= min && ctx.environment().light() <= max;
                });
        r.condition(
                "mhera:biome",
                params -> {
                    String biome = id(string(params, "id", null));
                    return ctx -> biome.equals(ctx.environment().biome());
                });
        r.condition(
                "mhera:dimension",
                params -> {
                    String dimension = id(string(params, "id", null));
                    return ctx -> dimension.equals(ctx.environment().dimension());
                });
        r.condition(
                "mhera:species",
                params -> {
                    String species = id(string(params, "id", null));
                    return ctx -> species.equals(ctx.plot().speciesId());
                });
        r.condition(
                "mhera:frame",
                params -> {
                    String frame = id(string(params, "id", null));
                    return ctx -> frame.equals(ctx.plot().frameId());
                });
        r.condition(
                "mhera:parents",
                params -> {
                    var parents = requiredParents(params);
                    return ctx -> !match(ctx, parents).isEmpty();
                });
        r.condition(
                "mhera:substrate",
                params -> {
                    String block = id(string(params, "block", null));
                    return ctx -> block.equals(ctx.environment().substrate());
                });
    }

    /** Checks readiness, applying registered maturity modifiers in stable order. */
    public static boolean ripe(CropCatalog catalog, PlotSnapshot plot) {
        var crop = catalog.species(plot.speciesId());
        if (crop == null || !crop.available()) return false;
        boolean ripe = plot.age() >= crop.maxAge();
        for (var modifier : catalog.modifiers) ripe = modifier.ripe(plot, crop, ripe);
        return ripe;
    }

    /** Selects and evaluates a single growth algorithm. */
    public static GrowthResult grow(CropContext ctx, CropRandom random) {
        var plot = ctx.plot();
        var catalog = ctx.catalog();
        if (!catalog.available(plot.speciesId(), plot.genome()))
            return GrowthResult.unchanged(plot);
        var behavior = catalog.rules.growth.select(ctx, plot.speciesId(), random);
        if (behavior == null) return GrowthResult.unchanged(plot);
        var result = behavior.evaluate(ctx, random);
        for (var modifier : catalog.modifiers) result = modifier.growth(ctx, result);
        if (result.age() < 0
                || result.age() > catalog.species(plot.speciesId()).maxAge()
                || result.growthPoints() < 0
                || result.hydration() < 0
                || result.nutrients() < 0
                || result.protection() < 0)
            throw new IllegalArgumentException("Invalid growth result");
        return result;
    }

    /** Built-in growth without dispatch, available for explicit delegation by an addon. */
    public static GrowthResult defaultGrowth(CropContext ctx, CropRandom random) {
        return growth(ctx, random, false);
    }

    private static GrowthResult growth(CropContext ctx, CropRandom random, boolean fixed) {
        var plot = ctx.plot();
        var catalog = ctx.catalog();
        var crop = catalog.species(plot.speciesId());
        var plant = catalog.plants.get(plot.speciesId());
        int age = plot.age(), points = plot.growthPoints();
        int protection = Math.max(0, plot.protection() - 1);
        // This path is inside the selected built-in algorithm. Frame overrides, rules,
        // observers and add-on callbacks still see their complete operation context.
        if (age == crop.maxAge() && !crop.weed() && catalog.modifiers.isEmpty()) {
            return new GrowthResult(
                    age,
                    points,
                    Math.max(0, plot.hydration() - 1),
                    Math.max(0, plot.nutrients() - 1),
                    protection,
                    null);
        }
        var env = ctx.environment();
        boolean support =
                plant.support == null && plant.supportTag == null
                        || age < crop.maxAge() - 1
                        || plant.support != null && plant.support.equals(env.substrate())
                        || plant.supportTag != null && env.substrateTag().test(plant.supportTag);
        boolean eligible =
                env.light() >= plant.minLight && env.light() <= plant.maxLight && support;
        for (var modifier : catalog.modifiers) eligible = modifier.canGrow(ctx, eligible);
        GrowthResult.Propagation spread = null;
        if (age < crop.maxAge() && !ripe(catalog, plot) && eligible) {
            int suitability =
                    2
                            + env.moisture() / 2
                            + (plot.nutrients() > 0 ? 4 : 0)
                            + (plot.hydration() > 0 ? 4 : 0);
            int increase = suitability + attribute(crop, plot, "mhera:growth") + random.nextInt(5);
            int requirement = fixed ? plant.points : 12 + crop.tier() * 4 + age * 2;
            points = (int) Math.min(Integer.MAX_VALUE, (long) points + increase);
            if (points >= requirement) {
                points -= requirement;
                age++;
            }
        } else if (crop.weed() && protection == 0 && random.nextInt(5) == 0) {
            int i = random.nextInt(4);
            var neighbor = ctx.cardinal(i);
            if (neighbor != null && neighbor.protection() == 0) {
                var next = catalog.species(neighbor.speciesId());
                if (empty(neighbor)
                        || (next != null
                                && !next.weed()
                                && catalog.available(next.id(), neighbor.genome())
                                && random.nextInt(32)
                                        >= attribute(next, neighbor, "mhera:resistance"))) {
                    spread =
                            new GrowthResult.Propagation(
                                    CropContext.dx(i),
                                    0,
                                    CropContext.dz(i),
                                    crop.id(),
                                    catalog.defaultGenome(crop.id()));
                }
            }
        }
        return new GrowthResult(
                age,
                points,
                Math.max(0, plot.hydration() - 1),
                Math.max(0, plot.nutrients() - 1),
                protection,
                spread);
    }

    private static boolean empty(PlotSnapshot plot) {
        return plot.speciesId() == null || plot.speciesId().isEmpty();
    }

    private static int attribute(CropDefinition definition, PlotSnapshot plot, String trait) {
        if (!definition.traits().contains(trait)) return 0;
        return Math.min(31, Math.max(0, plot.genome().integer(trait, 1)));
    }

    /** Resolves a breeding attempt before applying any built-in eligibility or chance checks. */
    public static BreedingResult breed(CropContext ctx, CropRandom random) {
        if (!empty(ctx.plot())) return BreedingResult.NONE;
        var behavior = ctx.catalog().rules.breeding.select(ctx, null, random);
        if (behavior == null) return BreedingResult.NONE;
        var result = Objects.requireNonNull(behavior.evaluate(ctx, random));
        for (var modifier : ctx.catalog().modifiers) result = modifier.breeding(ctx, result);
        if (!result.produced()) return BreedingResult.NONE;
        var target = ctx.catalog().species(result.speciesId());
        if (target == null
                || !target.available()
                || result.genome() == null
                || result.age() < 0
                || result.age() > target.maxAge()) return BreedingResult.NONE;
        try {
            return new BreedingResult(
                    target.id(), ctx.catalog().offspring(target, result.genome()), result.age());
        } catch (IllegalArgumentException invalidTrait) {
            return BreedingResult.NONE;
        }
    }

    /** Built-in pair selection, tier pool and weed chance, without recursively dispatching. */
    public static BreedingResult defaultBreeding(CropContext ctx, CropRandom random) {
        if (ctx.plot().crossed()) {
            List<PlotSnapshot> eligible =
                    ctx.neighbors().stream().filter(plot -> eligible(ctx.catalog(), plot)).toList();
            for (var modifier : ctx.catalog().modifiers)
                eligible = List.copyOf(modifier.parents(ctx, eligible));
            if (eligible.size() >= 2) {
                boolean triggered = random.nextInt(3) == 0;
                for (var modifier : ctx.catalog().modifiers)
                    triggered = modifier.trigger(ctx, triggered);
                if (triggered) {
                    var remaining = new ArrayList<>(eligible);
                    var parents =
                            List.of(
                                    remaining.remove(random.nextInt(remaining.size())),
                                    remaining.get(random.nextInt(remaining.size())));
                    var target = draw(ctx, parents, random);
                    if (target == null) return BreedingResult.NONE;
                    return offspring(ctx, parents, target, random);
                }
            }
        }
        var weed = ctx.catalog().species("mhera:weed");
        if (ctx.plot().protection() == 0
                && weed != null
                && weed.available()
                && random.nextInt(120) == 0)
            return BreedingResult.offspring(weed.id(), ctx.catalog().defaultGenome(weed.id()));
        return BreedingResult.NONE;
    }

    private static boolean eligible(CropCatalog catalog, PlotSnapshot plot) {
        if (empty(plot) || !catalog.available(plot.speciesId(), plot.genome())) return false;
        return !catalog.species(plot.speciesId()).weed() && ripe(catalog, plot);
    }

    private static String draw(CropContext ctx, List<PlotSnapshot> parents, CropRandom random) {
        var catalog = ctx.catalog();
        var a = catalog.species(parents.get(0).speciesId());
        var b = catalog.species(parents.get(1).speciesId());
        if (a == null || b == null) return null;
        if (random.nextInt(5) < 2) return random.nextBoolean() ? a.id() : b.id();
        if ((a.id().equals("mhera:reed") && b.id().equals("mhera:wheat")
                        || a.id().equals("mhera:wheat") && b.id().equals("mhera:reed"))
                && catalog.species("mhera:sticky_reed") != null
                && random.nextBoolean()) return "mhera:sticky_reed";
        int target = (a.tier() + b.tier() + 1) / 2 + 1;
        var pool = catalog.candidates(target);
        for (var modifier : catalog.modifiers)
            pool = List.copyOf(modifier.candidates(ctx, parents, pool));
        return pool.isEmpty() ? null : pool.get(random.nextInt(pool.size()));
    }

    private static List<String> requiredParents(Map<String, Object> params) {
        var parents = strings(params, "parents");
        if (parents.isEmpty() || parents.size() > 4)
            throw bad("parents", "1 to 4 cardinal species");
        parents.forEach(CropData::id);
        return parents;
    }

    private static List<PlotSnapshot> match(CropContext ctx, List<String> parents) {
        var remaining = new ArrayList<>(ctx.neighbors());
        var selected = new ArrayList<PlotSnapshot>();
        for (String id : parents) {
            var parent =
                    remaining.stream()
                            .filter(p -> id.equals(p.speciesId()) && eligible(ctx.catalog(), p))
                            .findFirst();
            if (parent.isEmpty()) return List.of();
            selected.add(parent.get());
            remaining.remove(parent.get());
        }
        return List.copyOf(selected);
    }

    private static CropRegistrar.Breeding fixedCross(Map<String, Object> params) {
        var parents = requiredParents(params);
        String child = id(string(params, "offspring", null));
        var probability = params.getOrDefault("chance", 1);
        if (!(probability instanceof Number n) || n.doubleValue() < 0 || n.doubleValue() > 1)
            throw bad("chance", "a probability in [0,1]");
        double chance = n.doubleValue();
        return (ctx, random) -> {
            if (!ctx.plot().crossed()) return BreedingResult.NONE;
            var selected = match(ctx, parents);
            if (selected.isEmpty() || chance == 0 || (chance < 1 && random.nextDouble() >= chance))
                return BreedingResult.NONE;
            return offspring(ctx, selected, child, random);
        };
    }

    private static BreedingResult offspring(
            CropContext ctx, List<PlotSnapshot> parents, String target, CropRandom random) {
        var definition = ctx.catalog().species(target);
        if (definition == null || !definition.available()) return BreedingResult.NONE;
        var genome = inherit(ctx, parents, target, random);
        return genome == null ? BreedingResult.NONE : BreedingResult.offspring(target, genome);
    }

    /**
     * Delegates to the selected inheritance behavior. Returns null for an unresolved target or
     * algorithm.
     */
    public static CropGenome inherit(
            CropContext ctx, List<PlotSnapshot> parents, String target, CropRandom random) {
        var child = ctx.catalog().species(target);
        if (child == null || !child.available()) return null;
        var behavior = ctx.catalog().rules.inheritance.select(ctx, target, random);
        if (behavior == null) return null;
        var ordered = List.copyOf(parents);
        var genome = behavior.inherit(ctx, ordered, target, random);
        for (var modifier : ctx.catalog().modifiers)
            genome = modifier.inheritance(ctx, ordered, target, genome);
        return genome;
    }

    /** Mixes only the child's declared traits, in declaration order. */
    public static CropGenome defaultInheritance(
            CropContext ctx, List<PlotSnapshot> parents, String target, CropRandom random) {
        var result = new TreeMap<String, String>();
        for (String key : ctx.catalog().species(target).traits()) {
            result.put(key, ctx.catalog().codec(key).mix(ctx.catalog(), parents, random));
        }
        return new CropGenome(result);
    }

    /** Computes a single all-or-nothing drop batch, without mutating the plot. */
    public static HarvestResult harvest(CropContext ctx, boolean broken, CropRandom random) {
        var plot = ctx.plot();
        if (!ctx.catalog().available(plot.speciesId(), plot.genome())) return HarvestResult.NONE;
        var behavior = ctx.catalog().rules.harvest.select(ctx, plot.speciesId(), random);
        if (behavior == null)
            return broken ? new HarvestResult(List.of(), 0, true) : HarvestResult.NONE;
        var result = behavior.evaluate(ctx, broken, random);
        for (var modifier : ctx.catalog().modifiers) result = modifier.harvest(ctx, broken, result);
        return result;
    }

    /** Built-in half-grown seed return, yield and regrowth. */
    public static HarvestResult defaultHarvest(CropContext ctx, boolean broken, CropRandom random) {
        var plot = ctx.plot();
        var crop = ctx.catalog().species(plot.speciesId());
        var plant = ctx.catalog().plants.get(plot.speciesId());
        boolean seed = broken && !crop.weed() && plot.age() >= Math.max(1, crop.maxAge() / 2);
        if ((!broken && crop.weed()) || !ripe(ctx.catalog(), plot))
            return new HarvestResult(List.of(), plant.regrow, seed);
        var outputs = plant.outputs;
        if (plant.scaleGain) {
            int count = Math.min(16, 1 + attribute(crop, plot, "mhera:gain") / 2);
            outputs =
                    outputs.stream()
                            .map(
                                    o ->
                                            new HarvestResult.Output(
                                                    o.item(), Math.min(4096, count * o.count())))
                            .toList();
        }
        return new HarvestResult(outputs, plant.regrow, seed);
    }

    /** Offers an action preview to each modifier, stopping on the first veto. */
    public static ActionResult action(
            CropContext ctx, String action, String input, Map<String, Integer> values) {
        var result = new ActionResult(true, values);
        for (var modifier : ctx.catalog().modifiers) {
            result = modifier.action(ctx, action, input, result);
            if (!result.allowed()) break;
        }
        return result;
    }

    /** Notify observers after the host has committed an operation. */
    public static void committed(CropContext ctx, String action) {
        for (var observer : ctx.catalog().observers) observer.accept(ctx, action);
    }
}
