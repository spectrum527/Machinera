package com.machinera.mhera.reactor;

/**
 * The Machinera electric reactor's component grid. Each cycle represents twenty loaded game ticks.
 *
 * <p>Component behaviors are resolved through {@link ReactorComponentRegistry}, allowing addons to
 * register custom fuel rods, reflectors, vents, coolant cells, exchangers, plating, and breeders.
 */
public final class ElectricReactor {
    /** Fixed save-file row width; chambers expose additional columns on each of six rows. */
    public static final int STRIDE = 9;

    public static final int ROWS = 6;
    public static final int SLOTS = STRIDE * ROWS;

    // In fluid mode the final two entries track fresh fission heat in the hull and at the vents.
    private static final int HULL = SLOTS;
    private static final int VENTED = HULL + 1;
    private static final int MB_PER_HEAT = 2;

    /**
     * Inventory methods operate on the native stacks so components keep their names and custom
     * data.
     */
    public interface Grid {
        /** Component path (bare {@code mhera} path or full {@code ns:path}), or empty string. */
        String part(int slot);

        /** Returns fuel use, reflector wear, or stored component heat. */
        int wear(int slot);

        /** Native component count, used by stackable heating cells. */
        default int count(int slot) {
            return 1;
        }

        /** Called once per powered cycle with the combined fuel-cell count. */
        default boolean spendFuel(int cells) {
            return true;
        }

        /** Updates only the machine-owned use field of the same stack. */
        void wear(int slot, int value);

        /**
         * Replaces one exhausted component with the result, or clears the slot for an empty path.
         */
        void replace(int slot, String result);
    }

    private int heat;
    private int vented;
    private double rate;
    private int maxHeat = 10_000;

    /** Effective number of columns provided by neighboring reactor chambers. */
    public static int width(int chambers) {
        return Math.max(3, Math.min(9, 3 + chambers));
    }

    /** Whether a fixed row-stride index is accessible with the given chamber count. */
    public static boolean exposed(int slot, int chambers) {
        return slot >= 0 && slot < SLOTS && slot % STRIDE < width(chambers);
    }

    /** Handles the energy, hull heat and installed cooling parts for one component cycle. */
    public void cycle(Grid grid, int chambers, boolean powered, double multiplier) {
        cycle(grid, chambers, powered, multiplier, null);
    }

    /**
     * Runs one fluid-mode cycle and returns the mB to move from cold to hot coolant. Each vented
     * heat point requires 2 mB for cooling. Only after all vents have been served can another 2 mB
     * be heated per point of fission heat produced and vented in this cycle. Missing base cooling
     * returns to the hull. Unused extra recovery expires.
     */
    public int fluidCycle(
            Grid grid,
            int chambers,
            boolean powered,
            double multiplier,
            int coldMb,
            int hotRoomMb) {
        int[] fresh = new int[VENTED + 1];
        cycle(grid, chambers, powered, multiplier, fresh);
        int pairs = Math.max(0, Math.min(coldMb, hotRoomMb)) / MB_PER_HEAT;
        int cooled = Math.min(vented, pairs);
        returnHeat(vented - cooled);
        int extra = Math.min(fresh[VENTED], pairs - cooled);
        return (cooled + extra) * MB_PER_HEAT;
    }

    private void cycle(Grid grid, int chambers, boolean powered, double multiplier, int[] fresh) {
        int width = width(chambers);
        int activeCells = 0;
        vented = 0;
        int[] radiation = new int[SLOTS];
        maxHeat = 10_000;
        for (int s = 0; s < SLOTS; s++) {
            if (s % STRIDE >= width) continue;
            var spec = ReactorComponentRegistry.get(grid.part(s));
            if (spec == null) continue;
            maxHeat += spec.hullHeatBonus();
            if (!powered || multiplier <= 0 || !spec.isFuelRod()) continue;
            int cells = spec.fuelCells();
            activeCells += cells;
            int pulses = spec.basePulses();
            for (int n : adjacent(s, width)) {
                var neighbor = ReactorComponentRegistry.get(grid.part(n));
                if (neighbor == null) continue;
                if (neighbor.reflectsHeatPulse()) pulses++;
                if (neighbor.isReflector() || neighbor.isBreeder()) radiation[n] += cells;
            }
            int generated = (int) Math.round(spec.heatMultiplier() * cells * pulses * (pulses + 1));
            int toHull = distributeHeat(grid, s, width, generated, fresh);
            heat += toHull;
            if (fresh != null) fresh[HULL] += toHull;
        }
        for (int s = 0; s < SLOTS; s++) {
            if (radiation[s] == 0) continue;
            var spec = ReactorComponentRegistry.get(grid.part(s));
            if (spec == null) continue;
            if (spec.isBreeder()) {
                int limit = spec.maxDurability();
                if (spec.capsBreederProgressWithoutReplace()) {
                    if (grid.wear(s) < limit) {
                        grid.wear(s, Math.min(limit, grid.wear(s) + radiation[s] * (heat / 3000)));
                    }
                } else {
                    int progress = grid.wear(s) + radiation[s] * (1 + heat / 3000);
                    if (progress >= limit) grid.replace(s, spec.depletedResultId());
                    else grid.wear(s, progress);
                }
                continue;
            }
            if (!spec.isReflector()) continue;
            int limit = spec.maxDurability();
            if (limit <= 0) continue;
            int wear = grid.wear(s) + radiation[s];
            if (wear >= limit) grid.replace(s, spec.depletedResultId());
            else grid.wear(s, wear);
        }
        boolean spend = activeCells > 0 && grid.spendFuel(activeCells);
        rate = 0;
        String[] spentResult = new String[SLOTS];
        for (int s = 0; s < SLOTS; s++) {
            if (s % STRIDE >= width) continue;
            var spec = ReactorComponentRegistry.get(grid.part(s));
            if (spec != null && powered && multiplier > 0 && spec.isFuelRod()) {
                int cells = spec.fuelCells();
                int pulses = spec.basePulses();
                for (int n : adjacent(s, width)) {
                    var neighbor = ReactorComponentRegistry.get(grid.part(n));
                    if (neighbor != null && neighbor.reflectsOutputPulse()) pulses++;
                }
                double moxScale =
                        spec.moxHeatScale() > 0 ? 1.0 + spec.moxHeatScale() * heat / maxHeat : 1.0;
                rate += spec.euPerPulse() * cells * pulses * multiplier * moxScale;
                int limit = spec.maxDurability();
                if (spend && limit > 0) {
                    int wear = grid.wear(s) + 1;
                    if (wear >= limit) spentResult[s] = spec.depletedResultId();
                    else grid.wear(s, wear);
                }
            }
            if (spec != null) {
                cool(grid, s, width, powered, spec, fresh);
            }
        }
        for (int s = 0; s < SLOTS; s++) {
            if (spentResult[s] != null) grid.replace(s, spentResult[s]);
        }
    }

    /** A component path or full item ID is suitable for the reactor's slots. */
    public static boolean accepts(String id) {
        return ReactorComponentRegistry.isRegistered(id);
    }

    /** Identifies parts whose use value stores heat. */
    public static boolean heatStore(String id) {
        return heatCapacity(id) > 0;
    }

    /** Heat removed by installed vents in the last twenty-tick cycle. */
    public int ventedHeat() {
        return vented;
    }

    /** Returns heat that the fluid cooling system could not remove to the hull. */
    public void returnHeat(int amount) {
        heat += Math.max(0, amount);
    }

    private static int[] adjacent(int s, int width) {
        int count = 0;
        int[] adjacent = new int[4];
        if (s % STRIDE > 0) adjacent[count++] = s - 1;
        if (s % STRIDE + 1 < width) adjacent[count++] = s + 1;
        if (s >= STRIDE) adjacent[count++] = s - STRIDE;
        if (s + STRIDE < SLOTS) adjacent[count++] = s + STRIDE;
        return java.util.Arrays.copyOf(adjacent, count);
    }

    private static int heatCapacity(String id) {
        var spec = ReactorComponentRegistry.get(id);
        return spec == null ? 0 : spec.maxHeat();
    }

    private static int distributeHeat(Grid grid, int slot, int width, int added, int[] fresh) {
        int[] neighbors = adjacent(slot, width);
        int count = 0;
        for (int n : neighbors) if (heatCapacity(grid.part(n)) > 0) count++;
        for (int n : neighbors) {
            int capacity = heatCapacity(grid.part(n));
            if (capacity == 0) continue;
            int accepted = (added + count - 1) / count;
            int charged = grid.wear(n) + accepted;
            if (charged > capacity) {
                grid.replace(n, "");
                if (fresh != null) fresh[n] = 0;
            } else {
                grid.wear(n, charged);
                if (fresh != null) fresh[n] += accepted;
            }
            added -= accepted;
            count--;
        }
        return added;
    }

    private static int balance(int stored, int capacity, int other, int otherCapacity, int limit) {
        if (limit == 0 || capacity <= 0 || otherCapacity <= 0) return 0;
        double exact =
                ((double) otherCapacity * stored - (double) capacity * other)
                        / ((double) capacity + otherCapacity);
        long rounded = Math.round(exact);
        if (rounded == 0) return 0;
        int amount = (int) Math.min(limit, Math.abs(rounded));
        return rounded > 0
                ? Math.min(stored, Math.min(otherCapacity - other, amount))
                : -Math.min(other, Math.min(capacity - stored, amount));
    }

    // Follow the same signed transfers as the physical heat. Remove fresh heat first so a
    // component holding residual heat can still recover its current fuel input. Heatpacks and
    // stored component wear never create fresh heat, even beside an active rod.
    private static void moveFresh(int[] fresh, int from, int to, int amount) {
        if (fresh == null || amount == 0) return;
        int source = amount > 0 ? from : to;
        int target = amount > 0 ? to : from;
        int moved = Math.min(fresh[source], Math.abs(amount));
        fresh[source] -= moved;
        fresh[target] += moved;
    }

    private void exchange(Grid grid, int slot, int width, ReactorComponent spec, int[] fresh) {
        int cap = spec.maxHeat();
        int own = grid.wear(slot);
        int sideLimit = spec.sideExchangeLimit();
        if (sideLimit > 0) {
            for (int other : adjacent(slot, width)) {
                var neighbor = ReactorComponentRegistry.get(grid.part(other));
                if (neighbor == null || !neighbor.acceptsAdjacentThermalTransfer()) continue;
                int capacity = neighbor.maxHeat();
                int previous = grid.wear(other);
                int sent = balance(own, cap, previous, capacity, sideLimit);
                if (sent != 0) {
                    moveFresh(fresh, slot, other, sent);
                    grid.wear(other, previous + sent);
                    own -= sent;
                }
            }
        }
        int hullLimit = spec.hullExchangeLimit();
        if (hullLimit > 0) {
            int toHull = balance(own, cap, heat, maxHeat, hullLimit);
            moveFresh(fresh, slot, HULL, toHull);
            heat += toHull;
            own -= toHull;
        }
        grid.wear(slot, own);
    }

    private void cool(
            Grid grid, int s, int width, boolean powered, ReactorComponent spec, int[] fresh) {
        if (spec.sideExchangeLimit() > 0 || spec.hullExchangeLimit() > 0) {
            exchange(grid, s, width, spec, fresh);
            return;
        }
        if (powered && spec.isHeatpack()) {
            int count = grid.count(s);
            for (int n : adjacent(s, width)) {
                var neighbor = ReactorComponentRegistry.get(grid.part(n));
                if (neighbor != null && neighbor.acceptsAdjacentThermalTransfer()) {
                    int cap = neighbor.maxHeat();
                    if (grid.wear(n) < Math.min(cap, count * 1000)) {
                        grid.wear(n, Math.min(cap, grid.wear(n) + count));
                    }
                }
            }
            return;
        }
        if (spec.adjacentVent() > 0) {
            int amount = spec.adjacentVent();
            for (int n : adjacent(s, width)) {
                var neighbor = ReactorComponentRegistry.get(grid.part(n));
                if (neighbor != null && neighbor.acceptsAdjacentThermalTransfer()) {
                    int removed = Math.min(amount, grid.wear(n));
                    moveFresh(fresh, n, VENTED, removed);
                    vented += removed;
                    grid.wear(n, grid.wear(n) - removed);
                }
            }
            return;
        }
        int cooling = spec.selfVent();
        if (cooling <= 0) return;
        int suction = spec.hullDraw();
        int moved = Math.min(heat, suction);
        moveFresh(fresh, HULL, s, moved);
        heat -= moved;
        int hot = grid.wear(s) + moved;
        if (hot > spec.maxHeat()) {
            grid.replace(s, "");
            if (fresh != null) fresh[s] = 0;
        } else {
            int removed = Math.min(hot, cooling);
            moveFresh(fresh, s, VENTED, removed);
            vented += removed;
            grid.wear(s, hot - removed);
        }
    }

    /** In-game meltdown radius before the server-configured cap. */
    public static float meltdownPower(Grid grid, int chambers) {
        float fuelContribution = 10;
        float attenuation = 1;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!exposed(slot, chambers)) continue;
            var spec = ReactorComponentRegistry.get(grid.part(slot));
            if (spec == null) continue;
            if (spec.isFuelRod()) fuelContribution += 2 * spec.fuelCells();
            attenuation *= spec.explosionAttenuation();
        }
        return fuelContribution * attenuation;
    }

    /** Accumulated hull heat. */
    public int heat() {
        return heat;
    }

    /** Current continuous electrical generation in FE/t before fluid-mode suppression. */
    public double output() {
        return rate;
    }

    /** Maximum hull heat, including installed plating. */
    public int limit() {
        return maxHeat;
    }

    /** Restores measured hull conditions between server sessions. */
    public void restore(int storedHeat, double lastOutput) {
        if (storedHeat < 0 || !Double.isFinite(lastOutput) || lastOutput < 0)
            throw new IllegalArgumentException("Invalid reactor save");
        heat = storedHeat;
        rate = lastOutput;
    }
}
