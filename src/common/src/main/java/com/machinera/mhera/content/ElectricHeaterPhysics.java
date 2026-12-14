package com.machinera.mhera.content;

/**
 * Joule-heating model ({@code Q = I^2 * R * t}) for the Electric Heater.
 *
 * <p>Each installed {@code mhera:coil} contributes {@value #COIL_RESISTANCE_OHMS} ohms of series
 * heating resistance {@code R = 2 * coils} alongside a fixed {@value #INTERNAL_RESISTANCE_OHMS}-ohm
 * internal circuit resistance {@code r}. Rated thermal output per tick is {@code Q = I^2 * R} HU/t,
 * and electrical energy draw follows energy conservation at Machinera's base equivalence ({@value
 * #HU_PER_EU_IDEAL} HU = 1 EU), giving thermal efficiency {@code R / (R + r)} strictly below 100%.
 */
public final class ElectricHeaterPhysics {
    /** Maximum number of series coil bays installed in an Electric Heater. */
    public static final int MAX_COILS = 10;

    /** Series heating resistance added by each installed coil, in ohms. */
    public static final int COIL_RESISTANCE_OHMS = 2;

    /** Fixed internal lead and shunt resistance causing parasitic Joule loss, in ohms. */
    public static final int INTERNAL_RESISTANCE_OHMS = 1;

    /** Ideal Machinera thermal-to-electrical unit equivalence (2 HU = 1 EU). */
    public static final int HU_PER_EU_IDEAL = 2;

    /** Number of selectable constant-current gears persisted via machine mode. */
    public static final int MODE_COUNT = 4;

    private static final int[] MODE_CURRENTS = {2, 3, 4, 1};

    private ElectricHeaterPhysics() {}

    /**
     * Outcome of one Electric Heater heat-pull settlement within a single tick.
     *
     * @param heatUnits integer HU delivered to the consumer
     * @param euSpent electrical energy debited from the heater's EU buffer
     * @param remainingEu non-negative EU remaining after debit
     */
    public record Transfer(int heatUnits, double euSpent, double remainingEu) {}

    /** Normalizes any persisted or cycled mode index into {@code [0, MODE_COUNT - 1]}. */
    public static int normalizeMode(int mode) {
        return Math.floorMod(mode, MODE_COUNT);
    }

    /** Clamps an installed coil count into {@code [0, MAX_COILS]}. */
    public static int clampCoils(int coils) {
        return Math.max(0, Math.min(MAX_COILS, coils));
    }

    /** Returns the operating current {@code I} in amperes for the given mode index. */
    public static int currentAmps(int mode) {
        return MODE_CURRENTS[normalizeMode(mode)];
    }

    /** Returns the series heating element resistance {@code R} in ohms for {@code coils}. */
    public static int resistanceOhms(int coils) {
        return clampCoils(coils) * COIL_RESISTANCE_OHMS;
    }

    /** Returns total circuit resistance {@code R + r} in ohms, or zero when open-circuit. */
    public static int totalResistanceOhms(int coils) {
        int resistance = resistanceOhms(coils);
        return resistance == 0 ? 0 : resistance + INTERNAL_RESISTANCE_OHMS;
    }

    /**
     * Returns the rated single-tick thermal output {@code Q = I^2 * R} in HU/t.
     *
     * @param coils installed coil count
     * @param mode operating current gear index
     * @return rated HU/t, or zero when no coils are installed
     */
    public static int ratedHeatPerTick(int coils, int mode) {
        int resistance = resistanceOhms(coils);
        if (resistance == 0) {
            return 0;
        }
        int current = currentAmps(mode);
        return current * current * resistance;
    }

    /**
     * Returns the useful thermal efficiency {@code R / (R + r)} in {@code [0, 1)}.
     *
     * @param coils installed coil count
     * @return thermal efficiency fraction, or zero when no coils are installed
     */
    public static double efficiency(int coils) {
        int resistance = resistanceOhms(coils);
        if (resistance == 0) {
            return 0.0;
        }
        return (double) resistance / (double) (resistance + INTERNAL_RESISTANCE_OHMS);
    }

    /**
     * Returns the electrical energy in EU required to produce {@code heatUnits} HU at the given
     * series coil resistance.
     *
     * @param coils installed coil count
     * @param heatUnits non-negative heat units to generate
     * @return EU cost including internal {@code I^2 * r * t} loss, or zero if inactive
     */
    public static double euCost(int coils, int heatUnits) {
        int resistance = resistanceOhms(coils);
        if (resistance == 0 || heatUnits <= 0) {
            return 0.0;
        }
        int totalResistance = resistance + INTERNAL_RESISTANCE_OHMS;
        return (heatUnits * (double) totalResistance * 2) / resistance;
    }

    /**
     * Returns the full-load electrical power draw in EU/t when delivering {@link
     * #ratedHeatPerTick(int, int)}.
     */
    public static double ratedEuPerTick(int coils, int mode) {
        int resistance = resistanceOhms(coils);
        if (resistance == 0) {
            return 0.0;
        }
        int current = currentAmps(mode);
        int totalResistance = resistance + INTERNAL_RESISTANCE_OHMS;
        return current * current * (double) totalResistance * 2;
    }

    /** Every permitted coil count divides this denominator. */
    public static final int DENOMINATOR = 2520;

    /** Committed heat and prepaid fractional FE to carry across pulls and restarts. */
    public record Supply(int heatUnits, long feSpent, int credit) {}

    /** Quotes a partial pull with the exact resistance cost, using whole FE only. */
    public static Supply supply(
            int coils, int mode, long available, int delivered, int requested, int credit) {
        if (credit < 0 || credit >= DENOMINATOR || available < 0)
            throw new IllegalArgumentException("Invalid heater ledger");
        int n = clampCoils(coils);
        int remaining = Math.min(requested, ratedHeatPerTick(n, mode) - Math.max(0, delivered));
        if (n == 0 || remaining <= 0) return new Supply(0, 0, credit);
        int price = 2 * DENOMINATOR + DENOMINATOR / n;
        long funds = Math.min(available, 3L * remaining) * DENOMINATOR + credit;
        int units = (int) Math.min(remaining, funds / price);
        int due = units * price - credit;
        long paid = due <= 0 ? 0 : 1 + (due - 1) / DENOMINATOR;
        return new Supply(units, paid, (int) (paid * DENOMINATOR - due));
    }

    /**
     * Settles one consumer heat pull against the heater's remaining tick cap and EU buffer.
     *
     * @param coils installed coil count
     * @param mode operating current gear index
     * @param availableEu buffered EU currently held by the heater
     * @param alreadyDelivered HU already supplied earlier in the same game tick
     * @param requestedHeat HU requested by the adjacent consumer
     * @return exact integer HU delivered, EU spent, and clamped non-negative remaining EU
     */
    public static Transfer calculateTransfer(
            int coils, int mode, double availableEu, int alreadyDelivered, int requestedHeat) {
        double safeEu = Double.isFinite(availableEu) ? Math.max(0.0, availableEu) : 0.0;
        int clampedCoils = clampCoils(coils);
        if (clampedCoils == 0 || safeEu <= 0.0 || requestedHeat <= 0) {
            return new Transfer(0, 0.0, safeEu);
        }
        int rated = ratedHeatPerTick(clampedCoils, mode);
        int remainingCap = rated - Math.max(0, alreadyDelivered);
        if (remainingCap <= 0) {
            return new Transfer(0, 0.0, safeEu);
        }
        int target = Math.min(requestedHeat, remainingCap);
        int resistance = resistanceOhms(clampedCoils);
        int totalResistance = resistance + INTERNAL_RESISTANCE_OHMS;
        int units;
        double targetCost = euCost(clampedCoils, target);
        if (safeEu >= targetCost) {
            units = target;
        } else {
            units = (int) Math.floor((safeEu * (0.5 * resistance)) / (double) totalResistance);
            if (units > target) {
                units = target;
            }
            while (units > 0 && euCost(clampedCoils, units) > safeEu) {
                units--;
            }
        }
        if (units <= 0) {
            return new Transfer(0, 0.0, safeEu);
        }
        double spent = Math.min(safeEu, euCost(clampedCoils, units));
        double remaining = Math.max(0.0, safeEu - spent);
        return new Transfer(units, spent, remaining);
    }
}
