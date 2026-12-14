package com.machinera.mhera.gametest;

import static com.machinera.mhera.gametest.NativeTransferAccess.fe;

import com.machinera.mhera.gameplay.IndustrialMachine;
import com.machinera.mhera.industrial.PowerNode;
import com.machinera.mhera.platform.CapabilityFacade.Face;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Exercise both native energy APIs through the installed mod and a cold world restart. */
final class AdapterChecks {
    private static final BlockPos LINE = new BlockPos(3, 260, 5);
    private static final List<String> GRADES = List.of("lv", "mv", "hv", "ev");

    private AdapterChecks() {}

    static void start(ServerLevel world, boolean read, BiConsumer<String, Boolean> check) {
        for (int i = 0; i < GRADES.size(); i++) {
            String id = GRADES.get(i) + "_transformer";
            var pos = LINE.above(3 + i * 3);
            Direction face = Direction.values()[i];
            int branch = 128 << (2 * i);
            if (!read) place(world, pos, id, face);
            var device = node(world, pos);
            if (read) {
                check.accept(id + "-restart", device.feStored() == 4L * branch);
                continue;
            }
            check.accept(
                    id + "-ports",
                    device.energyPorts()
                                    .inputs()
                                    .equals(java.util.Set.of(Face.valueOf(face.name())))
                            && device.energyPorts().outputs().size() == 5
                            && device.feCapacity() == 20L * branch);
            check.accept(
                    id + "-simulation",
                    fe(world, pos, face, true, Integer.MAX_VALUE, true) == 5 * branch
                            && device.feStored() == 0);
            check.accept(
                    id + "-input",
                    fe(world, pos, face, true, Integer.MAX_VALUE, false) == 5 * branch
                            && fe(world, pos, face, true, 1, false) == 0);
            check.accept(
                    id + "-branch",
                    fe(world, pos, face.getOpposite(), false, Integer.MAX_VALUE, false) == branch
                            && fe(world, pos, face.getOpposite(), false, 1, false) == 0);
            check.accept(
                    id + "-direction",
                    fe(world, pos, face, false, 1, true) <= 0
                            && fe(world, pos, face.getOpposite(), true, 1, true) <= 0);
        }
        if (!read) {
            place(world, LINE, "creative_generator", Direction.EAST);
            place(world, LINE.east(), "lv_transformer", Direction.WEST);
            place(world, LINE.east(2), "batbox", Direction.EAST);
        }
    }

    static void checkLine(ServerLevel world, BiConsumer<String, Boolean> check) {
        check.accept("native-fe-splitter-line", box(world, LINE.east(2)).energy() > 0);
    }

    private static PowerNode node(ServerLevel world, BlockPos pos) {
        return (PowerNode) world.getBlockEntity(pos);
    }

    private static IndustrialMachine box(ServerLevel world, BlockPos pos) {
        return (IndustrialMachine) world.getBlockEntity(pos);
    }

    private static void place(ServerLevel world, BlockPos pos, String id, Direction side) {
        world.setBlockAndUpdate(
                pos,
                NativeGameplayFixture.block(id)
                        .defaultBlockState()
                        .setValue(BlockStateProperties.FACING, side));
    }
}
