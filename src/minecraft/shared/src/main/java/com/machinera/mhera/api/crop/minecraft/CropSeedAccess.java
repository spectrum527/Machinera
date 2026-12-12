package com.machinera.mhera.api.crop.minecraft;

import com.machinera.mhera.api.crop.CropCatalog;
import com.machinera.mhera.api.crop.CropGenome;
import com.machinera.mhera.world.CropData;
import com.machinera.mhera.world.CropSeed;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;

/** Stable Minecraft entry points for seed providers, machines and recipe viewers. */
public final class CropSeedAccess {
    private CropSeedAccess() {}

    /** Snapshot for the active logical server. Get a fresh snapshot after data reload. */
    public static CropCatalog catalog() {
        return CropData.catalog();
    }

    /** Classifies a stack on the logical server without consuming it. */
    public enum Status {
        NOT_A_SEED,
        CORRUPT,
        MISSING,
        VALID
    }

    /** Preserves unavailable values so they can be inspected without rewriting them. */
    public record Seed(String speciesId, CropGenome genome, int scan) {}

    /** Returns decoded values including those of unavailable species. */
    public static Optional<Seed> read(ItemStack stack) {
        return Optional.ofNullable(CropSeed.read(stack))
                .map(data -> new Seed(data.speciesId(), data.genes(), data.scan()));
    }

    /** Distinguishes damaged records from missing data-pack or addon definitions. */
    public static Status status(ItemStack stack) {
        if (!(stack.getItem() instanceof CropSeed)) return Status.NOT_A_SEED;
        var data = CropSeed.read(stack);
        return data == null ? Status.CORRUPT : data.available() ? Status.VALID : Status.MISSING;
    }

    /** Creates an unscanned seed bag using the current species defaults. */
    public static ItemStack create(String speciesId) {
        var catalog = catalog();
        if (catalog.species(speciesId) == null)
            throw new IllegalArgumentException("Unknown crop " + speciesId);
        return create(new Seed(speciesId, catalog.defaultGenome(speciesId), 0));
    }

    /** Creates a bag, preserving any temporarily unavailable traits of the supplied record. */
    public static ItemStack create(Seed seed) {
        return CropSeed.forCrop(
                new CropSeed.SeedData(seed.speciesId(), seed.genome(), seed.scan()));
    }
}
