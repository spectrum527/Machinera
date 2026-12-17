package com.machinera.mhera.reactor;

/** Moderator feed and separated product. Only active fission cycles can earn fuel wear credit. */
public final class ReactorModerator {
    /** Capacity of each independent reservoir in mB. */
    public static final int CAPACITY = 10000;

    private int kind;
    private int feed;
    private int product;
    private int fifths;

    /** A line remains dedicated to one isotope pair until both reservoirs are empty. */
    public boolean accepts(String id) {
        int next = kindOf(id);
        return next != 0 && (kind == 0 || kind == next);
    }

    private static int kindOf(String id) {
        return switch (id) {
            case "minecraft:water" -> 1;
            case "mhera:heavy_water" -> 2;
            default -> 0;
        };
    }

    /** Inserts compatible feed without mixing different products. */
    public int fill(String id, int amount, boolean simulate) {
        if (!accepts(id) || amount <= 0) return 0;
        int n = Math.min(amount, CAPACITY - feed);
        if (!simulate && n > 0) {
            kind = kindOf(id);
            feed += n;
        }
        return n;
    }

    /** Drains the selected reservoir, keeping transfer simulations read-only. */
    public int drain(boolean output, int amount, boolean simulate) {
        int n = Math.min(Math.max(0, amount), amount(output));
        if (!simulate) {
            if (output) product -= n;
            else feed -= n;
            if (product + feed == 0) kind = 0;
        }
        return n;
    }

    /** Converts one mB per four active cells (rounded up) and returns whether rods should wear. */
    public boolean spendFuel(int cells) {
        if (cells <= 0 || feed <= 0 || product == CAPACITY) return true;
        int n = Math.max(1, (cells - 1) / 4 + 1);
        int processed = Math.min(n, Math.min(feed, CAPACITY - product));
        feed -= processed;
        product += processed;
        // Finish a partial batch without granting a whole cycle's wear credit.
        if (processed < n) return true;
        fifths += kind;
        if (fifths < 5) return true;
        fifths -= 5;
        return false;
    }

    /** Feed or product identifier for a tank display. */
    public String fluid(boolean output) {
        if (output) return kind == 2 ? "mhera:superheavy_water" : "mhera:heavy_water";
        return kind == 2 ? "mhera:heavy_water" : "minecraft:water";
    }

    /** Stored mB. */
    public int amount(boolean output) {
        return output ? product : feed;
    }

    /** Water grade, or zero on an empty line. */
    public int kind() {
        return kind;
    }

    /** Fraction of the next wear skip, measured in fifths. */
    public int credit() {
        return fifths;
    }

    /** Restores clamped persistent state, including old saves without moderator fields. */
    public void restore(int grade, int cold, int hot, int credit) {
        fifths = Math.min(4, Math.max(0, credit));
        feed = Math.min(CAPACITY, Math.max(0, cold));
        product = Math.min(CAPACITY, Math.max(0, hot));
        if (grade < 1 || grade > 2 || feed + product == 0) {
            kind = feed = product = 0;
        } else kind = grade;
    }
}
