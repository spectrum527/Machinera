package com.machinera.mhera.content;

import java.util.List;

/** Electrical limits of portable items shared by the native inventory adapters. */
public enum PortableEquipment {
    RE_BATTERY("re_battery", 40000, 400, 1, Kind.BATTERY),
    SINGLE_USE_BATTERY("single_use_battery", 4800, 4800, 1, Kind.DISPOSABLE),
    ADVANCED_RE_BATTERY("advanced_re_battery", 400000, 1024, 2, Kind.BATTERY),
    ENERGY_CRYSTAL("energy_crystal", 4000000, 8192, 3, Kind.BATTERY),
    LAPOTRON_CRYSTAL("lapotron_crystal", 40000000, 32368, 4, Kind.BATTERY),
    LEAD_ACID_BATTERY(
            "lead_acid_battery", 8_000_000, ENERGY_CRYSTAL.rate, ENERGY_CRYSTAL.tier, Kind.BATTERY),
    LITHIUM_IRON_PHOSPHATE_BATTERY(
            "lithium_iron_phosphate_battery",
            80_000_000,
            LAPOTRON_CRYSTAL.rate,
            LAPOTRON_CRYSTAL.tier,
            Kind.BATTERY),
    TERNARY_LITHIUM_BATTERY(
            "ternary_lithium_battery", 160_000_000, 131_072, LAPOTRON_CRYSTAL.tier, Kind.BATTERY),
    CHARGING_RE_BATTERY("charging_re_battery", 160000, 512, 1, Kind.CHARGER),
    ADVANCED_CHARGING_RE_BATTERY("advanced_charging_re_battery", 1600000, 4096, 2, Kind.CHARGER),
    CHARGING_ENERGY_CRYSTAL("charging_energy_crystal", 16000000, 32768, 3, Kind.CHARGER),
    CHARGING_LAPOTRON_CRYSTAL("charging_lapotron_crystal", 160000000, 131072, 4, Kind.CHARGER),
    BATPACK("batpack", 240000, 400, 1, Kind.PACK),
    ADVANCED_BATPACK("advanced_batpack", 2400000, 4000, 2, Kind.PACK),
    ENERGY_PACK("energy_pack", 8000000, 4000, 3, Kind.PACK),
    ELECTRIC_JETPACK("electric_jetpack", 400_000, 240, 1, Kind.FLIGHT),
    HIGH_VOLTAGE_ELECTRIC_JETPACK(
            "high_voltage_electric_jetpack", 4_000_000, ENERGY_CRYSTAL.rate, 3, Kind.FLIGHT),
    NIGHT_VISION_GOGGLES("night_vision_goggles", 800000, 800, 1, Kind.ARMOR),
    NANO_HELMET("nano_helmet", 4000000, 6400, 3, Kind.ARMOR),
    NANO_CHESTPLATE("nano_chestplate", 4000000, 6400, 3, Kind.ARMOR),
    NANO_LEGGINGS("nano_leggings", 4000000, 6400, 3, Kind.ARMOR),
    NANO_BOOTS("nano_boots", 4000000, 6400, 3, Kind.ARMOR),
    QUANTUM_HELMET("quantum_helmet", 40000000, 48000, 4, Kind.ARMOR),
    QUANTUM_CHESTPLATE("quantum_chestplate", 48_000_000, 48000, 4, Kind.ARMOR),
    QUANTUM_LEGGINGS("quantum_leggings", 40000000, 48000, 4, Kind.ARMOR),
    QUANTUM_BOOTS("quantum_boots", 40000000, 48000, 4, Kind.ARMOR),
    MINING_LASER("mining_laser", 1200000, 2048, 3, Kind.LASER),
    NANO_SABER("nano_saber", 640000, 2000, 3, Kind.TOOL),
    QUANTUM_SABER(
            "quantum_saber", NANO_SABER.capacity, NANO_SABER.rate, NANO_SABER.tier, Kind.TOOL),
    ELECTRIC_TREETAP("electric_treetap", 40000, 400, 1, Kind.TOOL, 1, 200),
    ELECTRIC_WRENCH("electric_wrench", 48000, 1000, 1, Kind.TOOL, 1, 400),
    WIND_METER("wind_meter", 40000, 400, 1, Kind.TOOL, 1, 200),
    CROP_ANALYZER("cropnalyzer", 400000, 512, 2, Kind.SCANNER),
    OD_SCANNER("scanner", 400000, 512, 1, Kind.SCANNER),
    OV_SCANNER("advanced_scanner", 4000000, 2048, 2, Kind.SCANNER),
    OBSCURATOR("obscurator", 400000, 1000, 2, Kind.SCANNER),
    DRILL("drill", 120000, 400, 1, Kind.DRILL, 8, 200),
    DIAMOND_DRILL("diamond_drill", 120000, 400, 1, Kind.DRILL, 16, 320),
    IRIDIUM_DRILL("iridium_drill", 1200000, 4000, 3, Kind.DRILL, 24, 3200),
    CHAINSAW("chainsaw", 120000, 400, 1, Kind.SAW, 12, 400);

    /** Item roles used by charge slots, player packs, and mining tools. */
    public enum Kind {
        BATTERY,
        DISPOSABLE,
        CHARGER,
        PACK,
        FLIGHT,
        ARMOR,
        LASER,
        SCANNER,
        TOOL,
        DRILL,
        SAW
    }

    /** Registry path without the Machinera namespace. */
    public final String path;

    /** Maximum charge, in FE. */
    public final int capacity;

    /** Maximum ordinary charge transfer per tick, in FE. */
    public final int rate;

    /** Minimum electrical tier of an item charger. */
    public final int tier;

    /** Native item role. */
    public final Kind kind;

    /** Charged mining speed on the item's supported blocks. */
    public final float speed;

    /** FE required for one powered mining operation. */
    public final int cost;

    PortableEquipment(String path, int capacity, int rate, int tier, Kind kind) {
        this(path, capacity, rate, tier, kind, 1, 0);
    }

    PortableEquipment(
            String path, int capacity, int rate, int tier, Kind kind, float speed, int cost) {
        this.path = path;
        this.capacity = capacity;
        this.rate = rate;
        this.tier = tier;
        this.kind = kind;
        this.speed = speed;
        this.cost = cost;
    }

    /** Item registrations in stable order. */
    public static final List<PortableEquipment> CATALOG = List.of(values());

    /** Whether the normal machine discharge slot may draw power from this item. */
    public boolean canProvide() {
        return kind == Kind.BATTERY
                || kind == Kind.DISPOSABLE
                || kind == Kind.CHARGER
                || kind == Kind.PACK;
    }

    /** Whether this item can be worn in the chest equipment slot. */
    public boolean wearable() {
        return kind == Kind.PACK || kind == Kind.FLIGHT;
    }

    /** Full-strength melee damage including the ordinary player’s base point, when powered. */
    public int poweredMeleeDamage() {
        return switch (this) {
            case DRILL -> 6;
            case DIAMOND_DRILL -> 7;
            case IRIDIUM_DRILL -> 8;
            case CHAINSAW -> 10;
            default -> 0;
        };
    }

    /** Base stack limit while the item has no stored charge. */
    public int emptyStackSize() {
        if (this == RE_BATTERY || kind == Kind.DISPOSABLE) return 64;
        return kind == Kind.BATTERY || kind == Kind.CHARGER ? 16 : 1;
    }

    /** Removes non-finite, negative, or over-capacity charge read from an item. */
    public double stored(double energy) {
        return Double.isFinite(energy) ? Math.min(capacity, Math.max(0, energy)) : 0;
    }

    /** Amount this item can accept at the supplied charger tier, in FE. */
    public double chargeAmount(double offered, double stored, int chargerTier) {
        return kind != Kind.DISPOSABLE && Double.isFinite(offered) && offered > 0
                ? Math.min(Math.min(rate, offered), capacity - stored(stored))
                : 0;
    }

    /** Energy retained when a machine with the given capacity consumes one single-use battery. */
    public double disposableCharge(double room, double bufferCapacity, int machineTier) {
        if (kind != Kind.DISPOSABLE
                || !Double.isFinite(room)
                || !Double.isFinite(bufferCapacity)
                || room <= 0
                || bufferCapacity <= 0) return 0;
        if (bufferCapacity >= capacity && room < capacity) return 0;
        return Math.min(capacity, Math.min(room, bufferCapacity));
    }

    /** Amount a compatible machine can receive from this item during one discharge. */
    public double dischargeAmount(double requested, double stored, int machineTier) {
        return canProvide() && Double.isFinite(requested) && requested > 0
                ? Math.min(Math.min(rate, requested), stored(stored))
                : 0;
    }
}
