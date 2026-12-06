package com.machinera.mhera.api;

/**
 * {@link java.util.ServiceLoader} SPI discovered once during Machinera initialization.
 *
 * <p>Addon mods may declare implementations in {@code
 * META-INF/services/com.machinera.mhera.api.MachineraExtensionProvider} to register named fluid
 * cells, machine recipes, fuels, reactor components, rotors, upgrades, sound loops, and recipe
 * viewer catalysts in a loader-independent way before capability registration fires.
 */
public interface MachineraExtensionProvider {
    /** Unique provider identifier (typically the addon mod ID, e.g. {@code "avera"}). */
    String id();

    /** Registers this addon's extensions into Machinera's public registries. */
    void register();
}
