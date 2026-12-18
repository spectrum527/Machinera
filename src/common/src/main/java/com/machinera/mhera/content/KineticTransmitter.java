package com.machinera.mhera.content;

import java.util.Arrays;
import java.util.function.IntUnaryOperator;

/**
 * Lossless 1-to-5 kinetic distribution state machine for the Kinetic Transmitter.
 *
 * <p>On the first output pull of a server tick, this state machine estimates the active demand of
 * all five output faces, pulls once from the upstream kinetic source on the input face, and splits
 * the available Kinetic Units (KU) evenly across requesting faces via max-min fair water-filling so
 * no face exceeds its receiver's limit and zero KU are lost.
 */
public final class KineticTransmitter {
    /** Number of block faces indexed by {@code 0..5}. */
    public static final int FACE_COUNT = 6;

    private final int[] prevRequested = new int[FACE_COUNT];
    private final int[] curRequested = new int[FACE_COUNT];
    private final int[] preparedCap = new int[FACE_COUNT];
    private final int[] quota = new int[FACE_COUNT];
    private int lastInputFace = -1;
    private int cursor;
    private long carryover;
    private long rolledTick = Long.MIN_VALUE;
    private long preparedTick = Long.MIN_VALUE;
    private boolean upstreamExhausted;
    private int deliveredThisTick;
    private int previousDelivered;
    private long previousDeliveredTick = Long.MIN_VALUE;

    /** Creates an idle kinetic transmitter with no buffered carryover or demand history. */
    public KineticTransmitter() {}

    /**
     * Advances per-tick bookkeeping during the block entity's own server tick and reports whether
     * kinetic work flowed on this or the preceding tick.
     *
     * @param tick current server game time
     * @param inputFace face index ({@code 0..5}) connected to the upstream kinetic source
     * @return {@code true} if the block should display its active state
     */
    public boolean onServerTick(long tick, int inputFace) {
        syncInputFace(inputFace);
        rolloverIfNeeded(tick);
        return isActive(tick);
    }

    /**
     * Reports whether kinetic energy was delivered on {@code tick} or the immediately preceding
     * tick.
     *
     * @param tick current server game time
     * @return {@code true} when active
     */
    public boolean isActive(long tick) {
        return recentOutput(tick) > 0;
    }

    /**
     * Returns live kinetic throughput in KU/t delivered on {@code tick} (or the immediately
     * preceding tick before consumers have pulled on {@code tick}).
     *
     * @param tick current server game time
     * @return non-negative live output in KU/t
     */
    public int recentOutput(long tick) {
        if (rolledTick == tick) {
            if (deliveredThisTick > 0) {
                return deliveredThisTick;
            }
            return previousDeliveredTick == tick - 1 ? previousDelivered : 0;
        }
        if (rolledTick == tick - 1) {
            return deliveredThisTick;
        }
        return 0;
    }

    /**
     * Returns the demand observed on {@code face} during the immediately preceding tick, used to
     * predict external consumers that do not expose their remaining room before pulling.
     *
     * @param face face index ({@code 0..5})
     * @return previous tick's demand in KU, or {@code 0} if idle
     */
    public int previousDemand(int face) {
        return face >= 0 && face < FACE_COUNT ? prevRequested[face] : 0;
    }

    /**
     * Returns any unspent KU carried over from a previous tick whose pre-allocated consumer did not
     * draw its full quota.
     *
     * @return non-negative buffered carryover KU
     */
    public long carryover() {
        return carryover;
    }

    /**
     * Estimates how many additional KU this transmitter expects to pull from its upstream source on
     * {@code tick}, accounting for any unspent {@link #carryover()}.
     *
     * @param tick current server game time
     * @param inputFace face index ({@code 0..5}) connected to the upstream kinetic source
     * @param faceDemandLookup returns the expected KU demand of an output face ({@code 0..5})
     * @return estimated upstream KU demand in {@code [0, Integer.MAX_VALUE]}
     */
    public int estimateDemand(long tick, int inputFace, IntUnaryOperator faceDemandLookup) {
        syncInputFace(inputFace);
        rolloverIfNeeded(tick);
        if (preparedTick == tick) {
            return 0;
        }
        long total = 0;
        for (int face = 0; face < FACE_COUNT; face++) {
            if (face == inputFace) {
                continue;
            }
            total += Math.max(0, faceDemandLookup.applyAsInt(face));
        }
        return clampInt(Math.max(0L, total - carryover));
    }

    /**
     * Draws up to {@code maxKu} Kinetic Units from output face {@code side} on server tick {@code
     * tick}, evenly sharing upstream supply across all active output faces without exceeding any
     * face's upper limit.
     *
     * @param tick current server game time
     * @param inputFace face index ({@code 0..5}) receiving kinetic input
     * @param side output face index ({@code 0..5}) queried by the downstream consumer
     * @param maxKu maximum KU accepted by the consumer on this call
     * @param faceDemandLookup supplies expected KU demand for other output faces ({@code f !=
     *     inputFace && f != side})
     * @param upstreamPull pulls up to the requested KU from the upstream source on {@code
     *     inputFace}
     * @return actual KU delivered to {@code side}, between {@code 0} and {@code maxKu}
     */
    public int draw(
            long tick,
            int inputFace,
            int side,
            int maxKu,
            IntUnaryOperator faceDemandLookup,
            IntUnaryOperator upstreamPull) {
        if (side < 0 || side >= FACE_COUNT || side == inputFace || maxKu <= 0) {
            return 0;
        }
        syncInputFace(inputFace);
        rolloverIfNeeded(tick);
        curRequested[side] = saturatedAdd(curRequested[side], maxKu);

        if (preparedTick != tick) {
            prepare(tick, inputFace, side, maxKu, faceDemandLookup, upstreamPull);
        }

        int fromQuota = Math.min(maxKu, quota[side]);
        quota[side] -= fromQuota;
        int given = fromQuota;
        int remaining = maxKu - given;

        int unplanned = Math.max(0, curRequested[side] - preparedCap[side]);
        int extraDemand = Math.min(remaining, unplanned);
        if (extraDemand > 0) {
            preparedCap[side] = saturatedAdd(preparedCap[side], extraDemand);
            if (carryover > 0) {
                int fromCarry = (int) Math.min(extraDemand, carryover);
                carryover -= fromCarry;
                given += fromCarry;
                extraDemand -= fromCarry;
            }
            if (extraDemand > 0 && !upstreamExhausted) {
                int pulled = Math.max(0, upstreamPull.applyAsInt(extraDemand));
                int take = Math.min(extraDemand, pulled);
                given += take;
                carryover += (pulled - take);
                if (pulled < extraDemand) {
                    upstreamExhausted = true;
                }
            }
        }

        if (given > 0) {
            deliveredThisTick = saturatedAdd(deliveredThisTick, given);
        }
        return given;
    }

    /**
     * Distributes {@code available} KU across up to six faces using max-min fair water-filling so
     * every face receives at most {@code caps[f]}, uncapped faces share equally (within 1 KU), and
     * remainder units rotate starting from {@code startCursor}.
     *
     * @param available total KU available to distribute (non-negative)
     * @param caps per-face upper bounds (length {@value #FACE_COUNT}, non-negative entries)
     * @param outQuotas destination array (length {@value #FACE_COUNT}) receiving allocated quotas
     * @param startCursor starting face index ({@code 0..5}) for remainder tie-breaking
     * @return next remainder cursor in {@code [0, 5]}
     */
    public static int distribute(long available, int[] caps, int[] outQuotas, int startCursor) {
        Arrays.fill(outQuotas, 0);
        int nextCursor = Math.floorMod(startCursor, FACE_COUNT);
        if (available <= 0) {
            return nextCursor;
        }
        long totalCap = 0;
        int activeMask = 0;
        int activeCount = 0;
        for (int face = 0; face < FACE_COUNT; face++) {
            int cap = Math.max(0, caps[face]);
            if (cap > 0) {
                totalCap += cap;
                activeMask |= 1 << face;
                activeCount++;
            }
        }
        long remaining = Math.min(available, totalCap);
        while (remaining > 0 && activeCount > 0) {
            long base = remaining / activeCount;
            if (base == 0) {
                for (int step = 0; step < FACE_COUNT && remaining > 0; step++) {
                    int face = (nextCursor + step) % FACE_COUNT;
                    if ((activeMask & (1 << face)) == 0) {
                        continue;
                    }
                    outQuotas[face]++;
                    remaining--;
                    if (outQuotas[face] >= caps[face]) {
                        activeMask &= ~(1 << face);
                        activeCount--;
                    }
                    if (remaining == 0) {
                        nextCursor = (face + 1) % FACE_COUNT;
                    }
                }
                break;
            }
            boolean cappedAny = false;
            for (int face = 0; face < FACE_COUNT; face++) {
                if ((activeMask & (1 << face)) == 0) {
                    continue;
                }
                int room = caps[face] - outQuotas[face];
                if (room <= base) {
                    outQuotas[face] = caps[face];
                    remaining -= room;
                    activeMask &= ~(1 << face);
                    activeCount--;
                    cappedAny = true;
                }
            }
            if (!cappedAny) {
                for (int face = 0; face < FACE_COUNT; face++) {
                    if ((activeMask & (1 << face)) != 0) {
                        outQuotas[face] += (int) base;
                        remaining -= base;
                    }
                }
            }
        }
        return nextCursor;
    }

    private void prepare(
            long tick,
            int inputFace,
            int callerSide,
            int callerMaxKu,
            IntUnaryOperator faceDemandLookup,
            IntUnaryOperator upstreamPull) {
        preparedTick = tick;
        long totalDemand = 0;
        for (int face = 0; face < FACE_COUNT; face++) {
            int cap;
            if (face == inputFace) {
                cap = 0;
            } else if (face == callerSide) {
                cap = callerMaxKu;
            } else {
                cap = Math.max(0, faceDemandLookup.applyAsInt(face));
            }
            preparedCap[face] = cap;
            totalDemand += cap;
        }
        long need = Math.max(0L, totalDemand - carryover);
        int pulled = 0;
        if (need > 0) {
            int request = clampInt(need);
            pulled = Math.max(0, upstreamPull.applyAsInt(request));
            upstreamExhausted = pulled < need;
        } else {
            upstreamExhausted = false;
        }
        long pool = carryover + pulled;
        long allocatable = Math.min(pool, totalDemand);
        cursor = distribute(allocatable, preparedCap, quota, cursor);
        carryover = pool - allocatable;
    }

    private void rolloverIfNeeded(long tick) {
        if (rolledTick == tick) {
            return;
        }
        for (int face = 0; face < FACE_COUNT; face++) {
            if (quota[face] > 0) {
                carryover += quota[face];
                quota[face] = 0;
            }
        }
        Arrays.fill(preparedCap, 0);
        if (rolledTick == tick - 1) {
            System.arraycopy(curRequested, 0, prevRequested, 0, FACE_COUNT);
            previousDelivered = deliveredThisTick;
            previousDeliveredTick = rolledTick;
        } else {
            Arrays.fill(prevRequested, 0);
            previousDelivered = 0;
            previousDeliveredTick = Long.MIN_VALUE;
        }
        Arrays.fill(curRequested, 0);
        deliveredThisTick = 0;
        upstreamExhausted = false;
        rolledTick = tick;
    }

    private void syncInputFace(int inputFace) {
        if (lastInputFace == inputFace) {
            return;
        }
        Arrays.fill(prevRequested, 0);
        Arrays.fill(curRequested, 0);
        Arrays.fill(preparedCap, 0);
        Arrays.fill(quota, 0);
        carryover = 0;
        rolledTick = Long.MIN_VALUE;
        preparedTick = Long.MIN_VALUE;
        upstreamExhausted = false;
        deliveredThisTick = 0;
        previousDelivered = 0;
        previousDeliveredTick = Long.MIN_VALUE;
        lastInputFace = inputFace;
    }

    private static int clampInt(long value) {
        return value >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) Math.max(0L, value);
    }

    private static int saturatedAdd(int a, int b) {
        long sum = (long) a + b;
        return sum >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) sum;
    }
}
