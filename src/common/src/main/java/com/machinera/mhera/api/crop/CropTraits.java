package com.machinera.mhera.api.crop;

import static com.machinera.mhera.api.crop.CropData.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** A compiled trait with its validated value domain and inheritance policy. */
final class CropTraits {
    private static final Set<String> INHERIT =
            Set.of(
                    "mhera:pick_parent",
                    "mhera:first",
                    "mhera:default",
                    "mhera:mean",
                    "mhera:mean_round",
                    "mhera:min",
                    "mhera:max");
    private final CropRegistrar.TraitCodec codec;
    private final List<String> values;
    private final String type;
    private final String inherit;
    private final boolean integral;
    private final boolean numeric;
    private final double min;
    private final double max;
    private final double chance;
    private final double deltaMin;
    private final double deltaMax;
    final TraitDefinition definition;
    final boolean available;

    CropTraits(String key, Map<String, Object> data, CropRegistrar registry) {
        type = id(string(data, "type", null));
        integral = "mhera:int".equals(type);
        numeric = integral || "mhera:decimal".equals(type) || "mhera:float".equals(type);
        codec = registry.types.get(type);
        boolean enumeration = type.equals("mhera:enum");
        available = numeric || enumeration || boolType() || codec != null;
        values = enumeration ? strings(data, "values") : List.of();
        if (enumeration && (values.isEmpty() || Set.copyOf(values).size() != values.size())) {
            throw bad("values", "a nonempty array of distinct strings");
        }
        var bounds = range(data, "range", Integer.MIN_VALUE, Integer.MAX_VALUE);
        min = bounds[0];
        max = bounds[1];
        var mutation = object(data, "mutation");
        chance = decimal(mutation.getOrDefault("chance", 0), "mutation.chance");
        if (chance < 0 || chance > 1) throw bad("mutation.chance", "a probability in [0,1]");
        var delta = range(mutation, "delta", 0, 0);
        deltaMin = delta[0];
        deltaMax = delta[1];
        if (integral && deltaMax - deltaMin >= Integer.MAX_VALUE)
            throw bad("mutation.delta", "a bounded integer interval");
        inherit =
                string(
                        data,
                        "inherit",
                        integral
                                ? "mhera:mean_round"
                                : numeric ? "mhera:mean" : "mhera:pick_parent");
        if (!INHERIT.contains(inherit)
                || !numeric
                        && !inherit.equals("mhera:pick_parent")
                        && !inherit.equals("mhera:first")
                        && !inherit.equals("mhera:default"))
            throw bad("inherit", "a supported policy for " + type);
        var value = data.get("default");
        if (!(value instanceof String || value instanceof Number || value instanceof Boolean))
            throw bad("default", "a scalar value of type " + type);
        String defaultValue = canonical(data, value.toString());
        definition =
                new TraitDefinition(
                        key,
                        data,
                        type,
                        defaultValue,
                        string(data, "name_key", "trait." + key.replace(':', '.')),
                        integer(data, "visible_at", 1, 0, 255));
    }

    private boolean boolType() {
        return type.equals("mhera:bool") || type.equals("mhera:boolean");
    }

    private double[] range(
            Map<String, Object> data, String key, double fallbackMin, double fallbackMax) {
        if (!data.containsKey(key) || !numeric && !boolType() && !type.equals("mhera:enum"))
            return new double[] {fallbackMin, fallbackMax};
        var list = array(data, key);
        if (list.size() != 2 || !numeric) throw bad(key, "an interval for a number");
        double lo = decimal(list.get(0), key);
        double hi = decimal(list.get(1), key);
        if (lo > hi) throw bad(key, "an ordered interval");
        return new double[] {lo, hi};
    }

    private double decimal(Object value, String key) {
        if (!(value instanceof Number n)
                || !Double.isFinite(n.doubleValue())
                || (integral && !"mutation.chance".equals(key) && n.doubleValue() != n.intValue()))
            throw bad(key, "a valid number");
        return n.doubleValue();
    }

    String canonical(String value) {
        return canonical(definition.data(), value);
    }

    // Plot availability is checked on ticks and by automation. Avoid reformatting known
    // number types or allocating decimal strings in that hot path.
    boolean accepts(String value) {
        if (numeric) {
            double n = integral ? Integer.parseInt(value) : Double.parseDouble(value);
            return n >= min && n <= max;
        }
        canonical(value);
        return true;
    }

    private String canonical(Map<String, Object> data, String value) {
        if (numeric) {
            double number = Double.parseDouble(value);
            if (!Double.isFinite(number)
                    || number < min
                    || number > max
                    || (integral && number != (int) number))
                throw bad("trait value", "within the declared domain of " + type);
            return format(number);
        }
        if (boolType() && !value.equals("true") && !value.equals("false"))
            throw bad("trait value", "true or false");
        if (type.equals("mhera:enum") && !values.contains(value))
            throw bad("trait value", "a declared enum member");
        if (codec != null)
            return Objects.requireNonNull(
                    codec.canonical(data, value), "Missing canonical trait value");
        return value;
    }

    private String format(double value) {
        double clamped = Math.max(min, Math.min(max, value));
        if (integral) return Integer.toString((int) Math.round(clamped));
        return BigDecimal.valueOf(clamped).stripTrailingZeros().toPlainString();
    }

    String mix(CropCatalog catalog, List<PlotSnapshot> parents, CropRandom random) {
        var source = new ArrayList<String>();
        for (var parent : parents) {
            var species = catalog.species(parent.speciesId());
            if (species != null && species.traits().contains(definition.id())) {
                source.add(
                        parent.genome()
                                .values()
                                .getOrDefault(definition.id(), definition.defaultValue()));
            }
        }
        String inherited = definition.defaultValue();
        if (!source.isEmpty()) {
            inherited =
                    switch (inherit) {
                        case "mhera:pick_parent" ->
                                source.get(source.size() == 1 ? 0 : random.nextInt(source.size()));
                        case "mhera:first" -> source.get(0);
                        case "mhera:default" -> inherited;
                        case "mhera:min" ->
                                format(
                                        source.stream()
                                                .mapToDouble(Double::parseDouble)
                                                .min()
                                                .orElseThrow());
                        case "mhera:max" ->
                                format(
                                        source.stream()
                                                .mapToDouble(Double::parseDouble)
                                                .max()
                                                .orElseThrow());
                        default -> {
                            double mean =
                                    source.stream()
                                            .mapToDouble(Double::parseDouble)
                                            .average()
                                            .orElseThrow();
                            yield format(
                                    inherit.equals("mhera:mean_round") ? Math.round(mean) : mean);
                        }
                    };
        }
        // Do not consume a probability roll for guaranteed mutations. The built-in three
        // traits each used exactly one nextInt(3), directly after the species draw.
        if (chance <= 0 || (chance < 1 && random.nextDouble() >= chance)) return inherited;
        if (numeric) {
            double delta =
                    integral
                            ? deltaMin + random.nextInt((int) (deltaMax - deltaMin) + 1)
                            : deltaMin + random.nextDouble() * (deltaMax - deltaMin);
            return format(Double.parseDouble(inherited) + delta);
        }
        if (boolType()) return Boolean.toString(!Boolean.parseBoolean(inherited));
        if (type.equals("mhera:enum") && values.size() > 1) {
            int pick = random.nextInt(values.size() - 1);
            return values.get(pick >= values.indexOf(inherited) ? pick + 1 : pick);
        }
        return inherited;
    }
}
