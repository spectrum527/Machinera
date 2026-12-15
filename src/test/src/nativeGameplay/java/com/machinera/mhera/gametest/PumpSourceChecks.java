package com.machinera.mhera.gametest;

import com.machinera.mhera.industrial.WorkshopNode;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** Two contained 8 × 8 × 4 pools put real pumps exactly at the default threshold. */
final class PumpSourceChecks {
    private static final BlockPos WATER = new BlockPos(20, 175, 20);
    private static final BlockPos LAVA = WATER.above(10);
    private WorkshopNode water;
    private WorkshopNode lava;
    private int ticks;

    void setup(ServerLevel world) {
        water = pool(world, WATER, Blocks.WATER);
        lava = pool(world, LAVA, Blocks.LAVA);
    }

    private static WorkshopNode pool(ServerLevel world, BlockPos intake, Block liquid) {
        for (var pos : BlockPos.betweenClosed(intake.offset(-1, -4, -1), intake.offset(8, 0, 8))) {
            world.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        for (var pos : BlockPos.betweenClosed(intake.below(3), intake.offset(7, 0, 7))) {
            world.setBlockAndUpdate(pos, liquid.defaultBlockState());
        }
        world.setBlockAndUpdate(
                intake.above(),
                NativeGameplayFixture.block("pump")
                        .defaultBlockState()
                        .setValue(BlockStateProperties.FACING, Direction.DOWN));
        var pump = (WorkshopNode) world.getBlockEntity(intake.above());
        pump.receive(160);
        return pump;
    }

    boolean tick(ServerLevel world, BiConsumer<String, Boolean> check) {
        if (ticks >= 100) return true;
        if (!water.ranThisTick(world) || !lava.ranThisTick(world)) return false;
        ++ticks;
        if (ticks == 19) {
            check.accept("pump-no-early-bucket", stored(water, 0, 8) && stored(lava, 0, 8));
        }
        if (ticks == 59) {
            world.setBlockAndUpdate(
                    WATER.offset(7, -3, 7),
                    Blocks.STONE_SLAB
                            .defaultBlockState()
                            .setValue(BlockStateProperties.WATERLOGGED, true));
            world.setBlockAndUpdate(
                    LAVA.offset(7, -3, 7),
                    Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 1));
        }
        if (ticks % 20 != 0) return false;
        if (ticks == 100) {
            check.accept(
                    "pump-drains-only-available-tank-contents",
                    stored(water, 4600, 0)
                            && NativeTransferAccess.volume(world, WATER, Direction.UP) == 0);
            check.accept("pump-stops-without-a-source", stored(lava, 4000, 160));
            return true;
        }
        int amount = ticks / 20 * 1000;
        boolean preserve = ticks != 60;
        check.accept(
                "pump-water-cycle-" + ticks,
                stored(water, amount, 0) && world.getFluidState(WATER).isSource() == preserve);
        check.accept(
                "pump-lava-cycle-" + ticks,
                stored(lava, amount, 0) && world.getFluidState(LAVA).isSource() == preserve);
        if (ticks == 60) {
            world.setBlockAndUpdate(WATER, Blocks.WATER.defaultBlockState());
            world.setBlockAndUpdate(LAVA, Blocks.LAVA.defaultBlockState());
            world.setBlockAndUpdate(WATER.offset(7, -3, 7), Blocks.WATER.defaultBlockState());
            world.setBlockAndUpdate(LAVA.offset(7, -3, 7), Blocks.LAVA.defaultBlockState());
        }
        if (ticks == 80) {
            world.setBlockAndUpdate(
                    WATER, NativeGameplayFixture.block("bronze_tank").defaultBlockState());
            check.accept(
                    "pump-partial-tank-supplied",
                    NativeTransferAccess.fill(
                                    world,
                                    WATER,
                                    Direction.UP,
                                    new FluidStack(Fluids.WATER, 600),
                                    false)
                            == 600);
            world.setBlockAndUpdate(LAVA, Blocks.STONE.defaultBlockState());
        }
        water.receive(160);
        lava.receive(160);
        return false;
    }

    private static boolean stored(WorkshopNode pump, int amount, int energy) {
        return pump.fluidContents().getFirst().amount() == amount
                && pump.bufferedEu().stored() == energy;
    }
}
