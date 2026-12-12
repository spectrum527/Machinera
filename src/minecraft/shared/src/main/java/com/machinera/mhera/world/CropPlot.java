package com.machinera.mhera.world;

import com.machinera.mhera.api.crop.CropContext;
import com.machinera.mhera.api.crop.CropDefinition;
import com.machinera.mhera.api.crop.CropEngine;
import com.machinera.mhera.api.crop.CropEnvironment;
import com.machinera.mhera.api.crop.CropGenome;
import com.machinera.mhera.api.crop.CropRandom;
import com.machinera.mhera.api.crop.FrameDefinition;
import com.machinera.mhera.api.crop.PlotSnapshot;
import com.machinera.mhera.crop.CropGenomeCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Server-authoritative plot. The physical block is only a compatibility/visual representation. */
final class CropPlot extends WorldSaveBase {
    CropGenome genes = CropGenome.EMPTY;
    int scan;
    int growthPoints;
    int hydration;
    int nutrients;
    int protection;
    int harvestSerial;
    private long revision;
    private long validatedRevision = -1;
    private boolean valid;
    private String frame = CropLegacy.FRAME;
    private String species;
    private int stage;
    private String unreadable = "";
    private String material = CropLegacy.FRAME;
    private String second = CropLegacy.FRAME;

    CropPlot(BlockPos pos, BlockState state) {
        super(WorldPlatform.plotType(), pos, state);
        CropBlock block = (CropBlock) state.getBlock();
        species = block.legacySpecies();
        if (!species.isEmpty()) genes = CropGenomeCodec.original(1, 1, 1);
    }

    @Override
    public void setChanged() {
        revision++;
        super.setChanged();
        syncCropVisual();
    }

    long revision() {
        return revision;
    }

    boolean usesCarrier() {
        return ((CropBlock) getBlockState().getBlock()).carrier();
    }

    String visualSpeciesId() {
        return species;
    }

    String visualFrameId() {
        return frame;
    }

    int visualStage() {
        return age();
    }

    String speciesId() {
        return species;
    }

    String frameId() {
        return frame;
    }

    int age() {
        return usesCarrier() ? stage : getBlockState().getValue(CropBlock.AGE);
    }

    boolean crossed() {
        return getBlockState().getValue(CropBlock.CROSSED);
    }

    CropDefinition species() {
        return species.isEmpty() ? null : CropData.catalog().species(species);
    }

    boolean available() {
        // Identity and genetics change only on planting or load. A catalog swap invalidates
        // this cache without holding references to any old catalog or its registered behaviors.
        long current = CropData.revision();
        if (validatedRevision != current) {
            valid =
                    unreadable.isEmpty()
                            && CropData.frameAvailable(frame)
                            && (species.isEmpty() || CropData.catalog().available(species, genes));
            validatedRevision = current;
        }
        return valid && (species.isEmpty() || age() <= species().maxAge());
    }

    String unavailableId() {
        return species.isEmpty() || !CropData.frameAvailable(frame) ? frame : species;
    }

    void initializeFrame(FrameDefinition definition) {
        frame = definition.id();
        validatedRevision = -1;
        material = definition.material();
        second = definition.second();
        setChanged();
    }

    void crossedWith(String item) {
        second = item;
        setChanged();
    }

    PlotSnapshot snapshot() {
        return new PlotSnapshot(
                species.isEmpty() ? null : species,
                frame,
                crossed(),
                age(),
                growthPoints,
                hydration,
                nutrients,
                protection,
                scan,
                genes);
    }

    boolean ripe() {
        return available() && !species.isEmpty() && CropEngine.ripe(CropData.catalog(), snapshot());
    }

    private CropPlot nearby(ServerLevel level, int dx, int dy, int dz) {
        if (dx == 0 && dy == 0 && dz == 0) return null;
        var pos = worldPosition.offset(dx, dy, dz);
        if (!level.hasChunkAt(pos)
                || !(level.getBlockEntity(pos) instanceof CropPlot other)
                || !other.available()
                || other.isRemoved()) return null;
        return other;
    }

    CropContext context(ServerLevel level) {
        return CropContext.lazy(
                CropData.catalog(),
                snapshot(),
                () -> environment(level),
                (x, y, z) -> {
                    var other = nearby(level, x, y, z);
                    return other == null ? null : other.snapshot();
                });
    }

    private CropEnvironment environment(ServerLevel level) {
        var soil = level.getBlockState(worldPosition.below());
        var substrate = level.getBlockState(worldPosition.below(2));
        int moisture =
                soil.hasProperty(BlockStateProperties.MOISTURE)
                        ? soil.getValue(BlockStateProperties.MOISTURE)
                        : 0;
        int light =
                Math.max(
                        level.getBrightness(LightLayer.BLOCK, worldPosition),
                        level.getBrightness(LightLayer.SKY, worldPosition) - level.getSkyDarken());
        return new CropEnvironment(
                light,
                moisture,
                WorldNative.blockId(soil.getBlock()),
                WorldNative.blockId(substrate.getBlock()),
                WorldNative.biomeId(level, worldPosition),
                WorldNative.dimensionId(level),
                level.isRainingAt(worldPosition),
                tag -> WorldNative.blockTagged(soil, tag),
                tag -> WorldNative.blockTagged(substrate, tag));
    }

    private static CropRandom random(RandomSource source) {
        return new CropRandom() {
            public int nextInt(int bound) {
                return source.nextInt(bound);
            }

            public boolean nextBoolean() {
                return source.nextBoolean();
            }

            public double nextDouble() {
                return source.nextDouble();
            }
        };
    }

    void grow(ServerLevel level, RandomSource source) {
        if (!available()) return;
        if (!species.isEmpty() && !usesCarrier() && requiresCarrier(species())) {
            // A pack may extend an already planted legacy crop beyond AGE_7. Upgrade that one
            // plot lazily, preserving its exact state and the current harvest roll.
            int savedPoints = growthPoints, savedSerial = harvestSerial;
            if (replace(level, species, genes, scan, age())
                    && level.getBlockEntity(worldPosition) instanceof CropPlot moved) {
                moved.growthPoints = savedPoints;
                moved.harvestSerial = savedSerial;
                moved.setChanged();
                if (moved.usesCarrier()) moved.grow(level, source);
            }
            return;
        }
        var random = random(source);
        if (species.isEmpty()) {
            if (protection > 0) {
                protection--;
                setChanged();
            }
            var context = context(level);
            var result = CropEngine.breed(context, random);
            if (result.produced()
                    && establish(level, result.speciesId(), result.genome(), 0, result.age())) {
                CropEngine.committed(context, "breed");
            }
            return;
        }
        var context = context(level);
        var result = CropEngine.grow(context, random);
        if (result.growthPoints() < 0
                || result.nutrients() < 0
                || result.hydration() < 0
                || result.protection() < 0
                || !setStage(level, result.age())) return;
        boolean changed =
                growthPoints != result.growthPoints()
                        || hydration != result.hydration()
                        || nutrients != result.nutrients()
                        || protection != result.protection()
                        || context.plot().age() != result.age();
        growthPoints = result.growthPoints();
        hydration = result.hydration();
        nutrients = result.nutrients();
        protection = result.protection();
        var spread = result.propagation();
        if (spread != null) {
            var target = nearby(level, spread.dx(), spread.dy(), spread.dz());
            if (target != null
                    && target.establish(level, spread.speciesId(), spread.genome(), 0, 0)) {
                CropEngine.committed(context, "propagate");
            }
        }
        if (changed) {
            setChanged();
            CropEngine.committed(context, "grow");
        }
    }

    boolean setStage(ServerLevel level, int next) {
        var def = species();
        if (def == null || next < 0 || next > def.maxAge()) return false;
        if (next == age()) return true;
        if (usesCarrier()) {
            stage = next;
        } else if (next <= 7) {
            if (!level.setBlock(
                    worldPosition,
                    getBlockState().setValue(CropBlock.AGE, next),
                    Block.UPDATE_CLIENTS)) return false;
        } else return false;
        setChanged();
        return true;
    }

    boolean plant(ServerLevel level, CropDefinition definition, CropGenome genome, int scanLevel) {
        return species.isEmpty()
                && definition != null
                && establish(level, definition.id(), genome, scanLevel, 0);
    }

    private boolean establish(
            ServerLevel level, String id, CropGenome genome, int scanLevel, int age) {
        var catalog = CropData.catalog();
        if (!available()
                || !catalog.available(id, genome)
                || age < 0
                || age > catalog.species(id).maxAge()) return false;
        try {
            CropGenomeCodec.encode(
                    new CropGenomeCodec.Seed(
                            id, genome, Math.max(scanLevel, catalog.species(id).scanLevels())));
        } catch (IllegalArgumentException invalid) {
            // A provider must not create live state that could not subsequently be saved.
            return false;
        }
        return replace(level, id, genome, scanLevel, age);
    }

    boolean clearWeed(ServerLevel level) {
        return available()
                && species() != null
                && species().weed()
                && replace(level, "", CropGenome.EMPTY, 0, 0);
    }

    private static boolean requiresCarrier(CropDefinition def) {
        return def.maxAge() > 7
                || !def.id().equals(def.appearance().get("reuse"))
                || def.appearance().containsKey("textures");
    }

    private boolean replace(
            ServerLevel level, String id, CropGenome genome, int scanLevel, int age) {
        boolean ordinary = CropLegacy.FRAME.equals(frame);
        String blockId = CropLegacy.CARRIER;
        if (ordinary && id.isEmpty()) blockId = CropLegacy.FRAME;
        if (ordinary && CropLegacy.IDS.contains(id)) {
            var def = CropData.catalog().species(id);
            if (!requiresCarrier(def)) blockId = id + "_crop";
        }
        var state =
                WorldNative.block(blockId)
                        .defaultBlockState()
                        .setValue(CropBlock.CROSSED, crossed())
                        .setValue(CropBlock.AGE, CropLegacy.CARRIER.equals(blockId) ? 0 : age);
        if (state != getBlockState() && !level.setBlockAndUpdate(worldPosition, state))
            return false;
        if (!(level.getBlockEntity(worldPosition) instanceof CropPlot placed)) return false;
        placed.frame = frame;
        placed.validatedRevision = -1;
        placed.material = material;
        placed.second = second;
        placed.species = id;
        placed.stage = age;
        placed.growthPoints = 0;
        placed.genes = genome;
        placed.scan = scanLevel;
        placed.harvestSerial = harvestSerial + 1;
        placed.hydration = hydration;
        placed.nutrients = nutrients;
        placed.protection = protection;
        placed.setChanged();
        return true;
    }

    static List<ItemStack> broken(BlockState state, CropPlot plot) {
        if (!(state.getBlock() instanceof CropBlock)) return List.of();
        var drops = new ArrayList<ItemStack>();
        String primary = plot == null ? CropLegacy.FRAME : plot.material;
        String other = plot == null ? CropLegacy.FRAME : plot.second;
        boolean two = state.getValue(CropBlock.CROSSED);
        drops.add(CropFrames.refund(primary, two && primary.equals(other) ? 2 : 1));
        if (two && !primary.equals(other)) drops.add(CropFrames.refund(other, 1));
        if (plot != null) {
            if (plot.unreadable.isEmpty()) drops.addAll(CropActions.broken(plot));
            else {
                var bag = new ItemStack(WorldNative.item("mhera:crop_seed_bag"));
                WorldNative.setGenome(bag, plot.unreadable);
                drops.add(bag);
            }
        }
        return drops;
    }

    @Override
    void writeFields(BiConsumer<String, Double> out) {
        number(out, "statGrowth", genes.integer("mhera:growth", 0));
        number(out, "statGain", genes.integer("mhera:gain", 0));
        number(out, "statResistance", genes.integer("mhera:resistance", 0));
        number(out, "scanLevel", scan);
        number(out, "growthPoints", growthPoints);
        number(out, "storageWater", hydration);
        number(out, "storageNutrients", nutrients);
        number(out, "storageWeedEX", protection);
        number(out, "cropStage", age());
        number(out, "harvestSerial", harvestSerial);
    }

    @Override
    void readFields(ToDoubleFunction<String> in) {
        validatedRevision = -1;
        if (!species.isEmpty())
            genes =
                    CropGenomeCodec.original(
                            integer(in, "statGrowth"),
                            integer(in, "statGain"),
                            integer(in, "statResistance"));
        scan = Math.min(4, integer(in, "scanLevel"));
        growthPoints = integer(in, "growthPoints");
        hydration = integer(in, "storageWater");
        nutrients = integer(in, "storageNutrients");
        protection = integer(in, "storageWeedEX");
        stage = integer(in, "cropStage");
        harvestSerial = integer(in, "harvestSerial");
    }

    @Override
    void writeStrings(BiConsumer<String, String> out) {
        out.accept("cropFrame", frame);
        out.accept("cropPrimary", material);
        out.accept("cropSecondary", second);
        if (!unreadable.isEmpty()) out.accept("cropSeed", unreadable);
        else if (!species.isEmpty())
            out.accept(
                    "cropSeed",
                    CropGenomeCodec.encode(new CropGenomeCodec.Seed(species, genes, scan)));
    }

    @Override
    void readStrings(Function<String, String> in) {
        validatedRevision = -1;
        String savedFrame = in.apply("cropFrame");
        if (CropGenomeCodec.validId(savedFrame)) frame = savedFrame;
        String primary = in.apply("cropPrimary");
        if (CropGenomeCodec.validId(primary)) material = primary;
        String secondary = in.apply("cropSecondary");
        if (CropGenomeCodec.validId(secondary)) second = secondary;
        String raw = in.apply("cropSeed");
        if (raw.isEmpty()) return;
        var record = CropGenomeCodec.decode(raw);
        if (record == null) {
            unreadable = raw;
            return;
        }
        species = record.speciesId();
        genes = record.genes();
        scan = record.scan();
    }
}
