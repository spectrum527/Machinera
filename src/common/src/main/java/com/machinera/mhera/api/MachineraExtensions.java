package com.machinera.mhera.api;

import com.machinera.mhera.api.crop.CropRegistrar;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;

/** Discovers and invokes {@link MachineraExtensionProvider} implementations once during startup. */
public final class MachineraExtensions {
    private static final AtomicBoolean LOADED = new AtomicBoolean(false);
    private static volatile List<String> DISCOVERED_IDS = List.of();

    private MachineraExtensions() {}

    /**
     * Loads and executes all {@link MachineraExtensionProvider} services on the default class
     * loader at most once per JVM lifecycle.
     *
     * @param onError optional error sink invoked as {@code (providerName, throwable)} if a provider
     *     fails to instantiate or register
     * @return immutable list of provider IDs that completed registration
     */
    public static List<String> loadOnce(BiConsumer<String, Throwable> onError) {
        if (!LOADED.compareAndSet(false, true)) {
            return DISCOVERED_IDS;
        }
        List<String> loaded = loadFrom(MachineraExtensionProvider.class.getClassLoader(), onError);
        DISCOVERED_IDS = loaded;
        return loaded;
    }

    /**
     * Loads and executes all {@link MachineraExtensionProvider} services visible to {@code
     * classLoader}. Primarily useful for tests and isolated classloader harnesses.
     */
    public static synchronized List<String> loadFrom(
            ClassLoader classLoader, BiConsumer<String, Throwable> onError) {
        List<String> ids = new ArrayList<>();
        var loader = ServiceLoader.load(MachineraExtensionProvider.class, classLoader);
        var iterator = loader.iterator();
        while (true) {
            MachineraExtensionProvider provider;
            try {
                if (!iterator.hasNext()) {
                    break;
                }
                provider = iterator.next();
            } catch (Throwable error) {
                if (onError != null) {
                    onError.accept("<service-loader>", error);
                }
                continue;
            }
            String id = "<unknown>";
            try {
                id = provider.id();
                if (id == null || id.isBlank()) {
                    id = provider.getClass().getName();
                }
                String owner = id;
                ExtensionRegistration.run(
                        () -> {
                            provider.register();
                            CropRegistrar.register(owner, provider::registerCrops);
                        });
                ids.add(id);
            } catch (Throwable error) {
                if (onError != null) {
                    onError.accept(id, error);
                }
            }
        }
        return List.copyOf(ids);
    }

    /** Immutable list of provider IDs registered during {@link #loadOnce(BiConsumer)}. */
    public static List<String> loadedIds() {
        return DISCOVERED_IDS;
    }

    /** Resets one-shot startup state; intended strictly for isolated unit tests. */
    public static void resetForTest() {
        LOADED.set(false);
        DISCOVERED_IDS = List.of();
        CropRegistrar.resetForTest();
    }
}
