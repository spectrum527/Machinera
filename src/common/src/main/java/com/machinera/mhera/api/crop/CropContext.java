package com.machinera.mhera.api.crop;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/** Read-only view of one server operation. Callbacks must not retain the world query handles. */
public final class CropContext {
    private final CropCatalog catalog;
    private final PlotSnapshot plot;
    private final Nearby nearby;
    private Supplier<CropEnvironment> source;
    private CropEnvironment environment;

    /** Creates a context with precomputed observations, useful for simulations. */
    public CropContext(
            CropCatalog catalog, PlotSnapshot plot, CropEnvironment environment, Nearby nearby) {
        this(catalog, plot, nearby);
        this.environment = Objects.requireNonNull(environment);
    }

    private CropContext(CropCatalog catalog, PlotSnapshot plot, Nearby nearby) {
        this.catalog = Objects.requireNonNull(catalog);
        this.plot = Objects.requireNonNull(plot);
        this.nearby = Objects.requireNonNull(nearby);
    }

    /** Delay world queries until a rule or algorithm actually requests the environment. */
    public static CropContext lazy(
            CropCatalog catalog,
            PlotSnapshot plot,
            Supplier<CropEnvironment> source,
            Nearby nearby) {
        var context = new CropContext(catalog, plot, nearby);
        context.source = Objects.requireNonNull(source);
        return context;
    }

    /** Definitions pinned for this operation. */
    public CropCatalog catalog() {
        return catalog;
    }

    /** Original plot state, before any result is committed. */
    public PlotSnapshot plot() {
        return plot;
    }

    /** Lookup of already loaded neighbor plots. */
    public Nearby nearby() {
        return nearby;
    }

    /** Observe conditions at most once on the owning server thread. */
    public CropEnvironment environment() {
        if (environment == null) {
            environment = Objects.requireNonNull(source.get());
            source = null;
        }
        return environment;
    }

    /** Relative lookup limited to already loaded plots. */
    @FunctionalInterface
    public interface Nearby {
        /** Returns a snapshot or null outside the loaded area or where no plot exists. */
        PlotSnapshot get(int dx, int dy, int dz);
    }

    /** All existing cardinal plots in north, east, south, west order, without parent filters. */
    public List<PlotSnapshot> neighbors() {
        var result = new ArrayList<PlotSnapshot>(4);
        for (int i = 0; i < 4; i++) {
            var neighbor = cardinal(i);
            if (neighbor != null) result.add(neighbor);
        }
        return List.copyOf(result);
    }

    PlotSnapshot cardinal(int index) {
        return nearby.get(dx(index), 0, dz(index));
    }

    static int dx(int index) {
        return index == 1 ? 1 : index == 3 ? -1 : 0;
    }

    static int dz(int index) {
        return index == 0 ? -1 : index == 2 ? 1 : 0;
    }
}
