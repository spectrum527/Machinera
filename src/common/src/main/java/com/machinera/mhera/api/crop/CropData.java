package com.machinera.mhera.api.crop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Strict, bounded access to JSON trees supplied by the platform. No loader classes here. */
final class CropData {
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    static final List<String> CATEGORIES =
            List.of("traits", "species", "frames", "rules", "groups", "care", "profiles");

    private CropData() {}

    static String id(String value) {
        if (value == null
                || value.length() > 256
                || !ID.matcher(value).matches()
                || value.contains("..")
                || value.contains("//")
                || value.contains(":/")
                || value.endsWith("/")) {
            throw new IllegalArgumentException("Expected a namespaced crop ID, got " + value);
        }
        return value;
    }

    static String text(Object raw, String key) {
        if (!(raw instanceof String s) || s.isBlank()) throw bad(key, "nonempty string");
        return s;
    }

    static String string(Map<String, Object> data, String key, String fallback) {
        return data.containsKey(key) ? text(data.get(key), key) : fallback;
    }

    static int integer(Map<String, Object> data, String key, int fallback, int min, int max) {
        return number(data.getOrDefault(key, fallback), key, min, max);
    }

    static int number(Object value, String key, int min, int max) {
        if (!(value instanceof Number n)
                || n.intValue() != n.doubleValue()
                || n.intValue() < min
                || n.intValue() > max) throw bad(key, "integer in [" + min + ", " + max + "]");
        return n.intValue();
    }

    static boolean bool(Map<String, Object> data, String key, boolean fallback) {
        if (!(data.getOrDefault(key, fallback) instanceof Boolean flag)) throw bad(key, "boolean");
        return flag;
    }

    static List<?> array(Map<String, Object> data, String key) {
        if (!(data.getOrDefault(key, List.of()) instanceof List<?> list)) throw bad(key, "array");
        return list;
    }

    static List<String> strings(Map<String, Object> data, String key) {
        return array(data, key).stream().map(value -> text(value, key)).toList();
    }

    static Map<String, Object> object(Map<String, Object> data, String key) {
        return object(data.getOrDefault(key, Map.of()), key);
    }

    @SuppressWarnings(
            "unchecked") // All keys and nested values were checked once at the JSON boundary.
    static Map<String, Object> object(Object raw, String key) {
        if (!(raw instanceof Map<?, ?>)) throw bad(key, "object");
        return (Map<String, Object>) raw;
    }

    static IllegalArgumentException bad(String key, String expected) {
        return new IllegalArgumentException(key + " must be " + expected);
    }

    static Map<String, Object> freeze(Map<String, Object> data) {
        return object(freezeValue(data, 0), "root");
    }

    private static Object freezeValue(Object raw, int depth) {
        if (depth > 32)
            throw new IllegalArgumentException("Crop definition exceeds 32 nesting levels");
        if (raw instanceof List<?> list) {
            var result = new ArrayList<>(list.size());
            for (var next : list) result.add(freezeValue(next, depth + 1));
            return List.copyOf(result);
        }
        if (raw instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach(
                    (key, value) -> result.put(text(key, "member"), freezeValue(value, depth + 1)));
            return Collections.unmodifiableMap(result);
        }
        if (raw instanceof String || raw instanceof Boolean) return raw;
        if (raw instanceof Number n && Double.isFinite(n.doubleValue())) {
            if (n instanceof Byte
                    || n instanceof Short
                    || n instanceof Integer
                    || n instanceof Long
                    || n instanceof Float
                    || n instanceof Double
                    || n instanceof java.math.BigDecimal
                    || n instanceof java.math.BigInteger) return raw;
            return new java.math.BigDecimal(n.toString());
        }
        throw new IllegalArgumentException("Expected finite, non-null JSON values");
    }
}
