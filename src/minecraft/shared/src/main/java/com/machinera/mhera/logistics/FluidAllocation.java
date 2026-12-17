package com.machinera.mhera.logistics;

/** Integer water filling. A branch has one share for each accepting outlet below it. */
final class FluidAllocation {
    private FluidAllocation() {}

    static int[] split(int budget, int[] limits, int[] weights, long tick) {
        int[] shares = new int[limits.length];
        long count = 0;
        for (int i = 0; i < limits.length; i++) if (limits[i] > 0) count += weights[i];
        while (budget > 0 && count > 0) {
            boolean saturated = false;
            for (int i = 0; i < limits.length; i++) {
                if (limits[i] <= 0 || shares[i] > 0) continue;
                if ((long) limits[i] * count <= (long) budget * weights[i]) {
                    shares[i] = limits[i];
                    budget -= limits[i];
                    count -= weights[i];
                    saturated = true;
                }
            }
            if (saturated) continue;
            // Rotate the indivisible mB through the virtual outlets, including weighted branches.
            long offset = Math.floorMod(tick, count);
            for (int i = 0; i < limits.length; i++) {
                if (limits[i] <= 0 || shares[i] > 0) continue;
                long part = (long) budget * weights[i] + offset;
                shares[i] = (int) (part / count);
                offset = part % count;
            }
            break;
        }
        return shares;
    }
}
