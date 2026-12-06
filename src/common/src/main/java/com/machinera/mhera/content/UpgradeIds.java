package com.machinera.mhera.content;

import java.util.Set;

/** Verified canonical item IDs for Machinera's built-in machine upgrades. */
public final class UpgradeIds {
    public static final String OVERCLOCKER = "mhera:overclocker_upgrade";
    public static final String TRANSFORMER = "mhera:transformer_upgrade";
    public static final String ENERGY_STORAGE = "mhera:energy_storage_upgrade";
    public static final String EJECTOR = "mhera:ejector_upgrade";
    public static final String ADVANCED_EJECTOR = "mhera:advanced_ejector_upgrade";
    public static final String PULLING = "mhera:pulling_upgrade";
    public static final String ADVANCED_PULLING = "mhera:advanced_pulling_upgrade";
    public static final String FLUID_EJECTOR = "mhera:fluid_ejector_upgrade";
    public static final String FLUID_PULLING = "mhera:fluid_pulling_upgrade";
    public static final String REDSTONE_INVERTER = "mhera:redstone_inverter_upgrade";
    public static final String REMOTE_INTERFACE = "mhera:remote_interface_upgrade";

    /** Dedicated Chemical Reaction Pool upgrade IDs. */
    public static final String FLUID_TANK_EXPANSION =
            ChemicalPoolLogic.FLUID_TANK_EXPANSION_UPGRADE;

    public static final String ITEM_TRAY = ChemicalPoolLogic.ITEM_TRAY_UPGRADE;
    public static final String RAPID_REACTION = ChemicalPoolLogic.RAPID_REACTION_UPGRADE;
    public static final String MAGNETIC_STIRRING = ChemicalPoolLogic.MAGNETIC_STIRRING_UPGRADE;

    /** Standard processing and automation upgrade IDs. */
    public static final Set<String> STANDARD_IDS =
            Set.of(
                    OVERCLOCKER,
                    TRANSFORMER,
                    ENERGY_STORAGE,
                    EJECTOR,
                    ADVANCED_EJECTOR,
                    PULLING,
                    ADVANCED_PULLING,
                    FLUID_EJECTOR,
                    FLUID_PULLING,
                    REDSTONE_INVERTER,
                    REMOTE_INTERFACE);

    /** All built-in Machinera upgrade IDs (standard + Chemical Reaction Pool). */
    public static final Set<String> ALL_BUILTIN_IDS =
            Set.of(
                    OVERCLOCKER,
                    TRANSFORMER,
                    ENERGY_STORAGE,
                    EJECTOR,
                    ADVANCED_EJECTOR,
                    PULLING,
                    ADVANCED_PULLING,
                    FLUID_EJECTOR,
                    FLUID_PULLING,
                    REDSTONE_INVERTER,
                    REMOTE_INTERFACE,
                    FLUID_TANK_EXPANSION,
                    ITEM_TRAY,
                    RAPID_REACTION,
                    MAGNETIC_STIRRING);

    private UpgradeIds() {}
}
