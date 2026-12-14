package orchard;

import com.machinera.mhera.api.MachineraExtensions;
import com.machinera.mhera.api.crop.PlotSnapshot;
import com.machinera.mhera.api.crop.minecraft.CropAccess;
import com.machinera.mhera.api.crop.minecraft.CropFrameAccess;
import com.machinera.mhera.api.crop.minecraft.CropSeedAccess;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Deterministic four-process integration scenario using only vanilla and public add-on APIs. */
public final class CropScenario {
    private static final String CHILD = "orchard:rain_grain";
    private static final BlockPos CENTER = new BlockPos(8, 110, 8);
    private static final RandomSource RANDOM = RandomSource.create(1009);

    private CropScenario() {}

    /** Exercise a new crop, reload the world, remove its definition, then restore the data pack. */
    public static void run(ServerLevel level, String phase) {
        check(
                MachineraExtensions.loadedIds().contains("orchard")
                        && CropExtension.registrations == 1,
                "SPI discovery");
        var catalog = CropSeedAccess.catalog();
        level.getChunkAt(CENTER);
        boolean absent = phase.equals("missing");
        check((catalog.species(CHILD) == null) == absent, "pack state " + phase);
        if (phase.equals("write")) {
            level.setRainLevel(1);
            check(level.isRainingAt(CENTER), "open sky with rain");
            support(level, CENTER, "orchard:trio", true);
            parent(level, CENTER.east(), "mhera:wheat");
            parent(level, CENTER.west(), "mhera:reed");
            tick(level, CENTER);
            check(
                    plot(level, CENTER).speciesId() == null && CropExtension.attempts == 1,
                    "two parents must not fall back");
            parent(level, CENTER.north(), "mhera:potato");
            tick(level, CENTER);
            check(
                    CropExtension.attempts == 2 && CHILD.equals(plot(level, CENTER).speciesId()),
                    "three parent offspring");
            for (int i = 0; i < 32 && plot(level, CENTER).age() < 9; i++) tick(level, CENTER);
            check(plot(level, CENTER).age() == 9, "dynamic stage");
            var harvest = CropAccess.planHarvest(level, CENTER).orElseThrow();
            check(harvest.outputs().size() == 2 && harvest.costFe() == 124, "multi-output harvest");
            check(harvest.commit() && !harvest.commit(), "single commit");
            var fertilizer = new ItemStack(Items.KELP);
            var care = CropAccess.planCare(level, CENTER, fertilizer).orElseThrow();
            check(
                    care.commit() && fertilizer.isEmpty() && plot(level, CENTER).nutrients() == 25,
                    "custom care");
            var bag =
                    CropSeedAccess.create(
                            new CropSeedAccess.Seed(CHILD, plot(level, CENTER).genome(), 2));
            check(CropSeedAccess.status(bag) == CropSeedAccess.Status.VALID, "encoded seed");
            support(level, CENTER.south(), "mhera:crop_stick", false);
            check(
                    CropAccess.planPlant(level, CENTER.south(), bag).orElseThrow().commit()
                            && bag.isEmpty(),
                    "replant");
        }
        var plant = plot(level, CENTER);
        check(
                CHILD.equals(plant.speciesId())
                        && "orchard:trio".equals(plant.frameId())
                        && plant.crossed(),
                "restored frame");
        check(
                plant.genome()
                        .values()
                        .keySet()
                        .equals(Set.of("orchard:drought", "orchard:flower")),
                "no implicit traits");
        check(
                plant.genome().integer("orchard:drought", -1) == 20
                        && "white".equals(plant.genome().values().get("orchard:flower")),
                "trait values");
        var second = plot(level, CENTER.south());
        check(
                second.scan() == 2 && second.genome().equals(plant.genome()),
                "replanted traits and identification");
        if (absent) {
            for (int i = 0; i < 40; i++) tick(level, CENTER);
            check(plant.equals(plot(level, CENTER)), "unresolved plant retained");
            check(
                    CropAccess.planHarvest(level, CENTER).isEmpty()
                            && CropAccess.planPlant(level, CENTER, new ItemStack(Items.POTATO))
                                    .isEmpty(),
                    "unresolved plant protected");
        }
        if (phase.equals("recovered")) {
            for (int i = 0; i < 32; i++) tick(level, CENTER);
            check(
                    plot(level, CENTER).age() == 9
                            && CropAccess.planHarvest(level, CENTER).isPresent(),
                    "resumed growth");
        }
    }

    private static void parent(ServerLevel level, BlockPos pos, String id) {
        support(level, pos, "mhera:crop_stick", false);
        check(
                CropAccess.planPlant(level, pos, CropSeedAccess.create(id)).orElseThrow().commit(),
                "plant " + id);
        int mature = CropSeedAccess.catalog().species(id).maxAge();
        for (int i = 0; i < 240 && plot(level, pos).age() < mature; i++) tick(level, pos);
        check(plot(level, pos).age() == mature, "mature " + id);
    }

    private static void support(ServerLevel level, BlockPos pos, String id, boolean crossed) {
        level.setBlockAndUpdate(pos.below(), Blocks.FARMLAND.defaultBlockState());
        check(CropFrameAccess.place(level, pos, id, crossed), "place " + id);
    }

    private static void tick(ServerLevel level, BlockPos pos) {
        level.getBlockState(pos).randomTick(level, pos, RANDOM);
    }

    private static PlotSnapshot plot(ServerLevel level, BlockPos pos) {
        return CropAccess.inspect(level, pos).orElseThrow();
    }

    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
    }
}
