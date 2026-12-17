package com.machinera.mhera.modernsmoke;

import com.machinera.mhera.equipment.MeterSampling;
import com.machinera.mhera.machine.FuelGenerator;
import com.machinera.mhera.machine.FuelGeneratorBlockEntity;
import com.machinera.mhera.power.CableSides;
import com.machinera.mhera.power.FeNetwork;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.payload.RecipeContentPayload;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Isolated 26.x server fixture; all machine behavior under test is production code. */
@Mod("mhera_modern_smoke")
public final class ModernServerSmoke {
    private static final BlockPos POS = new BlockPos(16, 90, 16);
    private static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks("mhera_modern_smoke");
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "mhera_modern_smoke");
    private static final Supplier<GeneratorBlock> BLOCK =
            BLOCKS.registerBlock("generator", GeneratorBlock::new);
    private static final Supplier<BlockEntityType<Generator>> TYPE =
            ENTITIES.register(
                    "generator", () -> new BlockEntityType<>(Generator::new, BLOCK.get()));

    private int stage;
    private int ticks;
    private boolean roundTrip;
    private String minecraft;
    private String neoforge;
    private String machineraVersion;

    /** Installs only the development fixture and its server tick listener. */
    public ModernServerSmoke(IEventBus bus) {
        BLOCKS.register(bus);
        ENTITIES.register(bus);
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, this::tick);
    }

    private void tick(ServerTickEvent.Post event) {
        if (stage == 3) {
            return;
        }
        var server = event.getServer();
        try {
            require(++ticks < 1000, "Generator smoke timed out");
            var world = server.overworld();
            if (stage == 0) {
                minecraft = SharedConstants.getCurrentVersion().name();
                neoforge = version("neoforge");
                machineraVersion = version("mhera");
                require(
                        minecraft.equals(System.getProperty("mhera.smoke.minecraft")),
                        "Minecraft version");
                require(
                        neoforge.equals(System.getProperty("mhera.smoke.neoforge")),
                        "NeoForge version");
                require(ModList.get().isLoaded("mhera"), "Machinera loaded");
                checkRecipeSync(world);
                world.setChunkForced(POS.getX() >> 4, POS.getZ() >> 4, true);
                require(
                        world.setBlockAndUpdate(POS, BLOCK.get().defaultBlockState()),
                        "Block placed");
                testNativeFe(world);
                machine(world).insert(new ItemStack(Items.LAVA_BUCKET));
                stage = 1;
                return;
            }
            var machine = machine(world);
            if (stage == 1) {
                if (machine.hostTicks == 0) {
                    return;
                }
                require(
                        machine.savedState().equals(new FuelGenerator.Snapshot(0, 0)),
                        "Lava rejected");
                require(machine.fuel.is(Items.LAVA_BUCKET), "Lava not consumed");
                machine.insert(new ItemStack(Items.COAL));
                stage = 2;
                return;
            }
            var snapshot = machine.savedState();
            if (!roundTrip && snapshot.storedEnergy() >= 1480) {
                require(snapshot.equals(new FuelGenerator.Snapshot(363, 1480)), "Coal at 37 ticks");
                var tag = machine.saveWithFullMetadata(world.registryAccess());
                var restored =
                        BlockEntity.loadStatic(
                                POS, machine.getBlockState(), tag, world.registryAccess());
                require(restored instanceof Generator, "Native block entity load");
                require(
                        ((Generator) restored).savedState().equals(snapshot),
                        "Generator codec round trip");
                roundTrip = true;
            }
            if (snapshot.fuelTicks() == 0 && snapshot.storedEnergy() == 16000) {
                require(roundTrip && machine.workTicks == 400, "One coal produced 16000 FE");
                require(machine.fuel.isEmpty(), "One coal consumed");
                require(machine.drawRatedEnergy(256) == 128, "128 FE output limit");
                require(machine.savedState().storedEnergy() == 15872, "FE debited");
                require(server.saveEverything(false, true, true), "World save");
                writeSuccess();
                stage = 3;
                server.halt(false);
            }
        } catch (IOException | RuntimeException | AssertionError failure) {
            stage = 3;
            var trace = new StringWriter();
            failure.printStackTrace(new PrintWriter(trace));
            try {
                Files.writeString(Path.of("failure.txt"), trace.toString(), StandardCharsets.UTF_8);
            } catch (IOException writeFailure) {
                failure.addSuppressed(writeFailure);
                throw new IllegalStateException("Cannot record smoke failure", failure);
            } finally {
                server.halt(false);
            }
        }
    }

    private static void testNativeFe(ServerLevel world) {
        var box = POS.offset(4, 1, 4);
        var wire = box.west();
        var block = BuiltInRegistries.BLOCK.getValue(Identifier.parse("mhera:batbox"));
        var cable = BuiltInRegistries.BLOCK.getValue(Identifier.parse("mhera:tin_cable"));
        world.setBlockAndUpdate(
                box,
                block.defaultBlockState()
                        .setValue(
                                net.minecraft.world.level.block.state.properties
                                        .BlockStateProperties.FACING,
                                Direction.EAST));
        world.setBlockAndUpdate(wire, cable.defaultBlockState());
        var direct = world.getCapability(Capabilities.Energy.BLOCK, box, Direction.UP);
        var other = world.getCapability(Capabilities.Energy.BLOCK, box, Direction.DOWN);
        var line = world.getCapability(Capabilities.Energy.BLOCK, wire, Direction.WEST);
        var out = world.getCapability(Capabilities.Energy.BLOCK, box, Direction.EAST);
        require(direct != null && other != null && line != null && out != null, "FE capabilities");
        require(direct.getCapacityAsLong() == 160000 && line.getAmountAsLong() == 0, "FE capacity");
        var battery = BuiltInRegistries.ITEM.getValue(Identifier.parse("mhera:re_battery"));
        var stack = new ItemStack(battery);
        var item = ItemAccess.forStack(stack).getCapability(Capabilities.Energy.ITEM);
        require(item != null && item.getCapacityAsLong() == 40000, "portable FE capability");
        try (var root = Transaction.openRoot()) {
            require(direct.insert(17, root) == 17, "root reserve");
            try (var child = Transaction.open(root)) {
                int wired = line.insert(128, child);
                int charged = item.insert(13, child);
                require(
                        wired == 111 && charged == 13,
                        "nested reserve wire=" + wired + " battery=" + charged);
                require(other.getAmountAsLong() == 128, "provisional balance");
            }
            require(other.getAmountAsLong() == 17 && item.getAmountAsLong() == 0, "child rollback");
            try (var child = Transaction.open(root)) {
                require(
                        line.insert(128, child) == 111 && item.insert(400, child) == 400,
                        "reusable allowances");
                child.commit();
            }
            require(other.insert(1, root) == 0 && item.getAmountAsLong() == 400, "committed child");
        }
        require(direct.getAmountAsLong() == 0 && item.getAmountAsLong() == 0, "root rollback");
        try (var root = Transaction.openRoot()) {
            require(line.insert(999, root) == 128, "rollback restores cable throughput");
            require(
                    other.insert(1, root) == 0 && out.extract(1, root) == 0,
                    "same tick multi-face budget");
            require(item.insert(1, root) == 1, "charge one battery");
            root.commit();
        }
        require(other.getAmountAsLong() == 128 && line.getAmountAsLong() == 0, "root commit");
        require(item.getAmountAsLong() == 1 && stack.getMaxStackSize() == 1, "charged stack size");
        try (var root = Transaction.openRoot()) {
            require(out.extract(1, root) == 0, "cannot forward newly received storage energy");
            require(item.extract(1, root) == 1, "discharge one battery");
            root.commit();
        }
        require(stack.getMaxStackSize() == 64, "empty battery stacks");
        for (int count : new int[] {16, 64}) {
            var many = new ItemStack(battery, count);
            var view = ItemAccess.forStack(many).getCapability(Capabilities.Energy.ITEM);
            try (var root = Transaction.openRoot()) {
                require(
                        view != null && view.insert(1, root) == 0,
                        "stack needs a separate output slot");
                root.commit();
            }
            require(
                    many.getCount() == count && view.getAmountAsLong() == 0,
                    "unchanged empty stack");
        }
        world.removeBlock(wire, false);
        world.removeBlock(box, false);
        try (var root = Transaction.openRoot()) {
            require(
                    line.insert(1, root) == 0 && direct.getCapacityAsLong() == 0,
                    "removed FE views");
        }
        testCableRoutes(world);
    }

    // Two routes share the entry and exit. Only the middle segment of each limits flow.
    private static void testCableRoutes(ServerLevel world) {
        var start = POS.offset(4, 6, 4);
        var middle = start.east();
        var end = middle.east();
        var storage = end.east();
        var glass = BuiltInRegistries.BLOCK.getValue(Identifier.parse("mhera:glass_fibre_cable"));
        var tin = BuiltInRegistries.BLOCK.getValue(Identifier.parse("mhera:insulated_tin_cable"));
        var copper =
                BuiltInRegistries.BLOCK.getValue(Identifier.parse("mhera:insulated_copper_cable"));
        var box = BuiltInRegistries.BLOCK.getValue(Identifier.parse("mhera:mfsu"));
        world.setBlockAndUpdate(
                storage,
                box.defaultBlockState()
                        .setValue(
                                net.minecraft.world.level.block.state.properties
                                        .BlockStateProperties.FACING,
                                Direction.EAST));
        for (var pos : List.of(start, end, start.south(), end.south())) {
            world.setBlockAndUpdate(pos, glass.defaultBlockState());
        }
        world.setBlockAndUpdate(middle, tin.defaultBlockState());
        world.setBlockAndUpdate(middle.south(), copper.defaultBlockState());
        var line = world.getCapability(Capabilities.Energy.BLOCK, start, Direction.WEST);
        var receiver = world.getCapability(Capabilities.Energy.BLOCK, storage, Direction.WEST);
        require(line != null && receiver != null, "parallel cable capabilities");
        try (var primary = MeterSampling.watch(world, middle);
                var bypass = MeterSampling.watch(world, middle.south())) {
            try (var root = Transaction.openRoot()) {
                require(line.insert(128, root) == 128, "fill direct route");
                try (var child = Transaction.open(root)) {
                    require(line.insert(999, child) == 512, "use bypass once");
                }
                long searches = FeNetwork.of(world).statistics().searches();
                require(line.insert(999, root) == 512, "child rollback reopens bypass");
                require(
                        FeNetwork.of(world).statistics().searches() == searches,
                        "reuse bypass and exhausted frontier after rollback");
            }
            require(receiver.getAmountAsLong() == 0, "aborted reservations leave no charge");
            try (var root = Transaction.openRoot()) {
                require(line.insert(128, root) == 128, "root rollback reopens direct route");
                root.commit();
            }
            // Changing the route mid-tick must not reset the 128 FE already sent here.
            world.setBlockAndUpdate(middle, copper.defaultBlockState());
            require(CableSides.toggle(world, start, Direction.SOUTH), "close bypass");
            var updated = world.getCapability(Capabilities.Energy.BLOCK, start, Direction.WEST);
            try (var root = Transaction.openRoot()) {
                require(
                        updated != null && updated.insert(999, root) == 384,
                        "new rating minus old flow");
                root.commit();
            }
            require(receiver.getAmountAsLong() == 512, "no duplicate credit");
            MeterSampling.finishTick(world);
            require(
                    primary.read(3).max() == 512 && bypass.read(3).max() == 0,
                    "only committed cable flow is metered");
        }
        var detector = BuiltInRegistries.BLOCK.getValue(Identifier.parse("mhera:detector_cable"));
        var network = FeNetwork.of(world);
        world.setBlockAndUpdate(middle, detector.defaultBlockState());
        network.settle();
        require(!network.active(middle, 32), "new detector ignores earlier cable flow");
        try (var root = Transaction.openRoot()) {
            var port = world.getCapability(Capabilities.Energy.BLOCK, start, Direction.WEST);
            require(port != null && port.insert(128, root) == 128, "reserve detector flow");
            world.removeBlock(middle, false);
            world.setBlockAndUpdate(middle, detector.defaultBlockState());
        }
        try (var root = Transaction.openRoot()) {
            var port = world.getCapability(Capabilities.Energy.BLOCK, start, Direction.WEST);
            require(
                    port != null && port.insert(1, root) == 1,
                    "deliver after replacement and rollback");
            root.commit();
        }
        network.settle();
        require(network.active(middle, 32), "rollback does not hide new detector flow");
        require(receiver.getAmountAsLong() == 513, "only one additional FE committed");
        world.removeBlock(middle, false);
        world.setBlockAndUpdate(middle, detector.defaultBlockState());
        require(!network.active(middle, 32), "replaced detector forgets historical pulses");
        for (var pos :
                List.of(start, middle, end, start.south(), middle.south(), end.south(), storage)) {
            world.removeBlock(pos, false);
        }
    }

    private void writeSuccess() throws IOException {
        var result = new Properties();
        result.setProperty("status", "passed");
        result.setProperty("runId", System.getProperty("mhera.smoke.runId"));
        result.setProperty("minecraft", minecraft);
        result.setProperty("neoforge", neoforge);
        result.setProperty("machineraVersion", machineraVersion);
        result.setProperty("pid", Long.toString(ProcessHandle.current().pid()));
        result.setProperty(
                "checks",
                "mhera-loaded,crafting-recipe-sync,lava-rejected,coal-16000-fe,native-codec,output-128,fe-transactions,world-save");
        result.setProperty("codecBeforeSave", "363 ticks, 1480 FE");
        result.setProperty("finalEnergy", "15872");
        var temporary = Path.of("ready.properties.tmp");
        try (var writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
            result.store(writer, "26.x dedicated server smoke");
        }
        Files.move(temporary, Path.of("ready.properties"), StandardCopyOption.ATOMIC_MOVE);
    }

    private static void checkRecipeSync(ServerLevel level) {
        var key =
                ResourceKey.create(Registries.RECIPE, Identifier.parse("mhera:jetpack_attachment"));
        var recipes = level.getServer().getRecipeManager().recipeMap();
        var payload = RecipeContentPayload.create(Set.of(RecipeType.CRAFTING), recipes);
        var buffer =
                new RegistryFriendlyByteBuf(
                        Unpooled.buffer(), level.registryAccess(), ConnectionType.NEOFORGE);
        try {
            RecipeContentPayload.STREAM_CODEC.encode(buffer, payload);
            var received = RecipeContentPayload.STREAM_CODEC.decode(buffer);
            require(
                    received.recipes().stream().anyMatch(holder -> holder.id().equals(key)),
                    "Synced crafting recipes include the jetpack attachment");
        } finally {
            buffer.release();
        }
    }

    private static String version(String id) {
        return ModList.get()
                .getModContainerById(id)
                .orElseThrow()
                .getModInfo()
                .getVersion()
                .toString();
    }

    private static Generator machine(ServerLevel world) {
        var entity = world.getBlockEntity(POS);
        require(entity instanceof Generator, "Generator block entity exists");
        return (Generator) entity;
    }

    private static void require(boolean value, String message) {
        if (!value) {
            throw new AssertionError(message);
        }
    }

    private static final class GeneratorBlock extends Block implements EntityBlock {
        private GeneratorBlock(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new Generator(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
                Level level, BlockState state, BlockEntityType<T> actual) {
            if (!(level instanceof ServerLevel) || actual != TYPE.get()) {
                return null;
            }
            return (world, pos, block, entity) -> {
                if (entity instanceof Generator generator) {
                    generator.tickMachine();
                    generator.hostTicks++;
                    if (generator.isActive()) {
                        generator.workTicks++;
                    }
                }
            };
        }
    }

    private static final class Generator extends FuelGeneratorBlockEntity {
        private ItemStack fuel = ItemStack.EMPTY;
        private int hostTicks;
        private int workTicks;

        private Generator(BlockPos pos, BlockState state) {
            super(TYPE.get(), pos, state, FuelGenerator.DEFAULT_ENERGY_PER_TICK);
        }

        private void insert(ItemStack item) {
            fuel = item;
            setChanged();
        }

        @Override
        protected ItemStack fuelStack() {
            return fuel;
        }

        @Override
        protected void consumeFuel() {
            fuel.shrink(1);
        }
    }
}
