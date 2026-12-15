package com.machinera.mhera.api;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Internal undo log for synchronous Machinera registry writes by one startup provider.
 * Registrations remain readable by that provider. Ordinary runtime writes are unaffected.
 */
public final class ExtensionRegistration {
    private static final ThreadLocal<ExtensionRegistration> CURRENT = new ThreadLocal<>();
    private final ArrayDeque<Runnable> undo = new ArrayDeque<>();
    private final Map<Map<?, ?>, Set<Object>> savedKeys = new IdentityHashMap<>();

    private ExtensionRegistration() {}

    static void run(Runnable register) {
        if (CURRENT.get() != null) throw new IllegalStateException("Nested extension discovery");
        var batch = new ExtensionRegistration();
        CURRENT.set(batch);
        try {
            register.run();
        } catch (Throwable failure) {
            CURRENT.remove();
            while (!batch.undo.isEmpty()) {
                try {
                    batch.undo.pop().run();
                } catch (Throwable rollbackFailure) {
                    if (failure != rollbackFailure) failure.addSuppressed(rollbackFailure);
                }
            }
            throw failure;
        } finally {
            CURRENT.remove();
        }
    }

    /** Whether the current thread is executing an extension registration. */
    public static boolean active() {
        return CURRENT.get() != null;
    }

    /** Reverses registry changes in last-in-first-out order on registration failure. */
    public static void onFailure(Runnable undo) {
        var log = CURRENT.get();
        if (log != null) log.undo.push(undo);
    }

    /**
     * Saves a mutable registry bucket once per provider. Call with the registry lock held. An
     * optional cache invalidation runs under the same lock on rollback.
     */
    public static <K, V> void beforeChange(
            Object lock, Map<K, V> buckets, K key, UnaryOperator<V> copy, Runnable invalidate) {
        var batch = CURRENT.get();
        if (batch == null
                || !batch.savedKeys.computeIfAbsent(buckets, k -> new HashSet<>()).add(key)) return;
        V current = buckets.get(key);
        V previous = current == null ? null : copy.apply(current);
        onFailure(
                () -> {
                    synchronized (lock) {
                        if (previous == null) buckets.remove(key);
                        else buckets.put(key, previous);
                        if (invalidate != null) invalidate.run();
                    }
                });
    }

    /** Retains the previous binding, including a value supplied by another provider. */
    public static <K, V> void put(Map<K, V> entries, K key, V value) {
        V previous = entries.put(key, value);
        if (active())
            onFailure(
                    () ->
                            entries.computeIfPresent(
                                    key, (k, current) -> current == value ? previous : current));
    }

    /** Removes only the appended occurrence, even when another entry compares equal. */
    public static <T> void append(List<T> entries, T value) {
        entries.add(value);
        if (active())
            onFailure(
                    () -> {
                        for (int i = entries.size() - 1; i >= 0; i--) {
                            if (entries.get(i) == value) {
                                entries.remove(i);
                                break;
                            }
                        }
                    });
    }
}
