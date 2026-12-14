package com.machinera.mhera.industrial;

import static com.machinera.mhera.industrial.LegacyAdapters.FE_PER_EU;

import com.machinera.mhera.energy.graph.PacketBudget;

/**
 * One EU balance for both ports. Quarter EU and fractional cable losses remain in the balance.
 * Incoming and outgoing traffic each share one packet per world tick across all callers, including
 * transfers initiated by adjacent blocks before our ticker runs.
 */
final class AdapterBuffer {
    final int rate;
    final int capacity;
    private boolean toEu;
    private State state = new State(0, Long.MIN_VALUE, 0, 0);

    record State(double eu, long tick, double received, double sent) {}

    AdapterBuffer(int tier) {
        rate = (int) PacketBudget.packetSize(tier);
        capacity = 8 * rate;
    }

    void load(double eu, int mode) {
        state =
                new State(
                        Double.isFinite(eu) ? Math.min(capacity, Math.max(0, eu)) : 0,
                        Long.MIN_VALUE,
                        0,
                        0);
        toEu = mode == 1;
    }

    State snapshot() {
        return state;
    }

    void restore(State snapshot) {
        state = snapshot;
    }

    boolean toEu() {
        return toEu;
    }

    void setToEu(boolean value) {
        toEu = value;
    }

    double storedEu() {
        return state.eu;
    }

    int storedFe() {
        return (int) (state.eu * FE_PER_EU);
    }

    boolean active(long now) {
        return state.tick >= now - 1;
    }

    private double available(boolean input, long now) {
        double used = now != state.tick ? 0 : input ? state.received : state.sent;
        return Math.max(0, Math.min(rate - used, input ? capacity - state.eu : state.eu));
    }

    private void commit(boolean input, double eu, long now) {
        double received = now == state.tick ? state.received : 0;
        double sent = now == state.tick ? state.sent : 0;
        state =
                input
                        ? new State(state.eu + eu, now, received + eu, sent)
                        : new State(state.eu - eu, now, received, sent + eu);
    }

    double offer(long now) {
        return toEu ? available(false, now) : 0;
    }

    double transferEu(boolean input, double requested, long now) {
        if (input == toEu || !Double.isFinite(requested) || requested <= 0) return 0;
        double eu = Math.min(requested, available(input, now));
        if (eu > 0) commit(input, eu, now);
        return eu;
    }

    int transferFe(boolean input, int requested, long now, boolean simulate) {
        if (input != toEu || requested <= 0) return 0;
        int fe = Math.min(requested, (int) (available(input, now) * FE_PER_EU));
        if (fe > 0 && !simulate) commit(input, (double) fe / FE_PER_EU, now);
        return fe;
    }
}
