package com.machinera.mhera.world;

import com.machinera.mhera.api.crop.CropGenome;
import com.machinera.mhera.crop.CropGenomeCodec;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The stable item carrier, shared by built-in, data-driven and temporarily unavailable crops. */
public final class CropSeed extends Item {
    CropSeed(Properties props) {
        super(props);
    }

    /** Decoded state of a bag. Identification is independent of the inherited values. */
    public record SeedData(String speciesId, CropGenome genes, int scan) {
        /** Returns whether this server can currently use the complete seed. */
        public boolean available() {
            return CropData.catalog().available(speciesId, genes);
        }
    }

    /** Creates a stack carrying the unmodified genetic record. */
    public static ItemStack forCrop(SeedData data) {
        var item = new ItemStack(WorldNative.item("mhera:crop_seed_bag"));
        write(item, data);
        return item;
    }

    static void write(ItemStack stack, SeedData data) {
        WorldNative.setGenome(
                stack,
                CropGenomeCodec.encode(
                        new CropGenomeCodec.Seed(data.speciesId(), data.genes(), data.scan())));
    }

    /** Read an existing bag, even if its crop is not currently installed. */
    public static SeedData read(ItemStack stack) {
        if (!(stack.getItem() instanceof CropSeed)) return null;
        var seed = CropGenomeCodec.decode(WorldNative.genome(stack));
        return seed == null ? null : new SeedData(seed.speciesId(), seed.genes(), seed.scan());
    }

    @Override
    public Component getName(ItemStack stack) {
        var seed = read(stack);
        if (seed == null || seed.scan() == 0 && CropDisplay.available(seed.speciesId())) {
            return Component.translatable("item.mhera.crop_seed_bag.unidentified");
        }
        return Component.translatable(
                "item.mhera.crop_seed_bag.identified", CropDisplay.name(seed.speciesId()));
    }
}
