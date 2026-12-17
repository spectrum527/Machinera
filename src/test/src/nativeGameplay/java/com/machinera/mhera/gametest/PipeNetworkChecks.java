package com.machinera.mhera.gametest;

import com.machinera.mhera.logistics.TransportBlock;
import com.machinera.mhera.logistics.TransportNode;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.fluids.FluidStack;

/** Live tests of transactions, nozzle through-flow and on-disk item routing rules. */
final class PipeNetworkChecks {
    private static final BlockPos SORT = new BlockPos(3, 224, 4);
    private static final BlockPos FORK = SORT.above(4),
            WATER = FORK.above(4),
            MIX = WATER.above(4),
            RESERVE = MIX.above(4),
            GATE = RESERVE.above(4),
            RETURN = GATE.above(4),
            PASSIVE = RETURN.above(4),
            CHANGE = PASSIVE.above(4);
    private long start;
    private boolean flowing, complete, switched, removed;

    static void ecolera(ServerLevel level, BiConsumer<String, Boolean> check, boolean verify) {
        var registry = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
        var origin = new BlockPos(21, 140, 23);
        for (boolean reinforced : new boolean[] {false, true}) {
            var pos = reinforced ? origin.south() : origin;
            String name = reinforced ? "reinforced_iridium_fluid_pipe" : "iridium_fluid_pipe";
            var block =
                    registry.stream()
                            .filter(b -> registry.getKey(b).toString().equals("ecera:" + name))
                            .findFirst();
            if (block.isEmpty())
                continue; // Earlier Ecolera releases do not contain fusion conduits.
            if (!verify) {
                level.setBlockAndUpdate(pos, block.get().defaultBlockState());
                block(level, pos.west(), "bronze_tank");
                block(
                        level,
                        pos.east(),
                        reinforced ? "steel_fluid_pipe_large" : "steel_fluid_pipe_medium");
                block(level, pos.east(2), "bronze_tank");
                pull(level, pos);
                check.accept(
                        "ecolera-nozzle-" + name,
                        ((TransportNode) level.getBlockEntity(pos)).nozzle(Direction.WEST)
                                == TransportNode.Nozzle.EXTRACTION);
                check.accept(
                        "ecolera-input-" + name,
                        NativeTransferAccess.fill(
                                        level,
                                        pos.west(),
                                        Direction.UP,
                                        new FluidStack(Fluids.WATER, 12000),
                                        false)
                                == 12000);
            } else {
                check.accept(
                        "ecolera-bore-" + name,
                        TransportBlock.connected(level.getBlockState(pos), Direction.EAST)
                                && !TransportBlock.connected(
                                        level.getBlockState(pos),
                                        reinforced ? Direction.NORTH : Direction.SOUTH));
                int retained = NativeTransferAccess.volume(level, pos, Direction.UP);
                int line = NativeTransferAccess.volume(level, pos.east(), Direction.UP);
                int sent = NativeTransferAccess.volume(level, pos.east(2), Direction.UP);
                int supply = NativeTransferAccess.volume(level, pos.west(), Direction.UP);
                int rate = reinforced ? 480 : 240;
                if (supply != 0
                        || retained <= 0
                        || line != rate
                        || sent <= 0
                        || sent > 17 * rate
                        || retained + line + sent != 12000)
                    throw new AssertionError(
                            name
                                    + " tank="
                                    + supply
                                    + " pipe="
                                    + retained
                                    + " steel="
                                    + line
                                    + " delivered="
                                    + sent);
                check.accept("ecolera-rate-and-balance-" + name, true);
            }
        }
    }

    private static ItemStack dye(String color) {
        var registry = net.minecraft.core.registries.BuiltInRegistries.ITEM;
        return new ItemStack(
                registry.stream()
                        .filter(
                                i ->
                                        registry.getKey(i)
                                                .toString()
                                                .equals("minecraft:" + color + "_dye"))
                        .findFirst()
                        .orElseThrow());
    }

    private static Container barrel(ServerLevel level, BlockPos pos) {
        return (Container) level.getBlockEntity(pos);
    }

    private static void block(ServerLevel level, BlockPos pos, String name) {
        level.setBlockAndUpdate(pos, NativeGameplayFixture.block(name).defaultBlockState());
    }

    private static void placeBarrel(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
    }

    private static void pull(ServerLevel level, BlockPos pos) {
        TransportChecks.click(
                level,
                pos,
                Direction.WEST,
                new ItemStack(NativeGameplayFixture.item("pipe_extraction_nozzle")));
    }

    private static int insert(ServerLevel level, BlockPos pos, ItemStack item, boolean simulate) {
        return NativeTransferAccess.insert(level, pos, Direction.WEST, item, simulate);
    }

    void place(ServerLevel world, BiConsumer<String, Boolean> check) {
        start = world.getGameTime();
        block(world, SORT, "item_sorter_small");
        block(world, SORT.east(), "steel_item_pipe_small");
        block(world, SORT.south(), "bronze_item_pipe_small");
        block(world, SORT.north(), "steel_item_pipe_tiny");
        TransportChecks.click(world, SORT.east(), Direction.UP, dye("white"));
        TransportChecks.click(world, SORT.south(), Direction.UP, dye("orange"));
        placeBarrel(world, SORT.east(2));
        placeBarrel(world, SORT.south(2));
        placeBarrel(world, SORT.west());
        pull(world, SORT);
        check.accept(
                "mixed-metal-matching-bore-only",
                TransportBlock.connected(world.getBlockState(SORT), Direction.SOUTH)
                        && !TransportBlock.connected(world.getBlockState(SORT), Direction.NORTH)
                        && !TransportBlock.connected(
                                world.getBlockState(SORT.north()), Direction.SOUTH));
        var player = FakePlayerFactory.getMinecraft(world);
        var original = player.containerMenu;
        var sorter = (TransportNode) world.getBlockEntity(SORT);
        var menu = sorter.createMenu(99, player.getInventory(), player);
        player.containerMenu = menu;
        try {
            menu.setCarried(new ItemStack(Items.DIAMOND, 3));
            check.accept(
                    "sorter-copy-and-white",
                    menu.clickMenuButton(player, 0)
                            && menu.clickMenuButton(player, 18)
                            && menu.getCarried().getCount() == 3
                            && menu.getSlot(0).getItem().getCount() == 1);
            menu.setCarried(new ItemStack(Items.EMERALD));
            check.accept(
                    "sorter-orange-and-strict",
                    menu.clickMenuButton(player, 1)
                            && menu.clickMenuButton(player, 19)
                            && menu.clickMenuButton(player, 19)
                            && menu.clickMenuButton(player, 36));
        } finally {
            menu.setCarried(ItemStack.EMPTY);
            player.containerMenu = original;
        }
        var stock = barrel(world, SORT.west());
        stock.setItem(0, new ItemStack(Items.STICK, 3));
        stock.setItem(1, new ItemStack(Items.DIAMOND, 6));
        stock.setItem(2, new ItemStack(Items.EMERALD, 7));

        block(world, FORK, "bronze_item_pipe_small");
        placeBarrel(world, FORK.west());
        placeBarrel(world, FORK.north());
        placeBarrel(world, FORK.south());
        pull(world, FORK);
        TransportChecks.click(
                world,
                FORK,
                Direction.NORTH,
                new ItemStack(NativeGameplayFixture.item("pipe_injection_nozzle")));
        barrel(world, FORK.west()).setItem(0, new ItemStack(Items.QUARTZ, 32));

        block(world, MIX, "steel_item_pipe_small");
        placeBarrel(world, MIX.east());
        check.accept(
                "multiple-batches-one-block",
                insert(world, MIX, new ItemStack(Items.GOLD_INGOT, 2), false) == 2
                        && insert(world, MIX, new ItemStack(Items.IRON_INGOT, 2), false) == 2);
        world.removeBlock(MIX.east(), false);

        block(world, RESERVE, "steel_item_pipe_large");
        block(world, RESERVE.east(), "bronze_item_pipe_large");
        placeBarrel(world, RESERVE.east(2));
        var limited = barrel(world, RESERVE.east(2));
        for (int i = 1; i < limited.getContainerSize(); i++)
            limited.setItem(i, new ItemStack(Items.STICK, 64));
        limited.setItem(0, new ItemStack(Items.REDSTONE, 62));
        var stack = new ItemStack(Items.REDSTONE, 64);
        check.accept(
                "two-free-spaces-simulate-rollback-and-reserve",
                insert(world, RESERVE, stack, true) == 2
                        && insert(world, RESERVE, stack, false) == 2
                        && insert(world, RESERVE, stack, true) == 0);

        block(world, WATER, "bronze_fluid_pipe_medium");
        block(world, WATER.east(), "steel_fluid_pipe_medium");
        block(world, WATER.east(2), "bronze_fluid_pipe_medium");
        block(world, WATER.west(), "bronze_tank");
        block(world, WATER.north(), "bronze_tank");
        block(world, WATER.east(3), "bronze_tank");
        block(world, WATER.south(), "steel_fluid_pipe_large");
        pull(world, WATER);
        TransportChecks.click(
                world,
                WATER.east(2),
                Direction.EAST,
                new ItemStack(NativeGameplayFixture.item("pipe_injection_nozzle")));
        check.accept(
                "fluid-bore-isolation",
                !TransportBlock.connected(world.getBlockState(WATER), Direction.SOUTH));
        check.accept(
                "nozzle-fluid-input",
                NativeTransferAccess.fill(
                                world,
                                WATER.west(),
                                Direction.UP,
                                new FluidStack(Fluids.WATER, 2400),
                                false)
                        == 2400);

        block(world, GATE, "diversion_item_pipe_small");
        block(world, GATE.east(), "restrictive_item_pipe_small");
        placeBarrel(world, GATE.east(2));
        placeBarrel(world, GATE.south());
        TransportChecks.click(world, GATE, Direction.SOUTH, ItemStack.EMPTY);
        check.accept(
                "redstone-closed",
                !TransportBlock.connected(world.getBlockState(GATE), Direction.SOUTH));
        check.accept(
                "restrictive-fallback", insert(world, GATE, new ItemStack(Items.COAL), false) == 1);

        block(world, RETURN, "steel_item_pipe_small");
        placeBarrel(world, RETURN.west());
        placeBarrel(world, RETURN.east());
        pull(world, RETURN);
        barrel(world, RETURN.west()).setItem(0, new ItemStack(Items.FLINT, 2));
        // Fill the original target after admission. The normal branch has one space left,
        // so the rejected remainder must be sent down the restrictive branch.
        block(world, CHANGE, "steel_item_pipe_small");
        placeBarrel(world, CHANGE.east());
        block(world, CHANGE.north(), "bronze_item_pipe_small");
        block(world, CHANGE.south(), "restrictive_item_pipe_small");
        placeBarrel(world, CHANGE.north(2));
        placeBarrel(world, CHANGE.south(2));
        var almostFull = barrel(world, CHANGE.north(2));
        for (int slot = 1; slot < almostFull.getContainerSize(); slot++)
            almostFull.setItem(slot, new ItemStack(Items.STICK, 64));
        almostFull.setItem(0, new ItemStack(Items.SUGAR, 63));
        check.accept(
                "fast-route-quoted-four",
                insert(world, CHANGE, new ItemStack(Items.SUGAR, 4), false) == 4);
        var originalSink = barrel(world, CHANGE.east());
        for (int slot = 0; slot < originalSink.getContainerSize(); slot++)
            originalSink.setItem(slot, new ItemStack(Items.STICK, 64));
        block(world, PASSIVE, "bronze_item_pipe_small");
        placeBarrel(world, PASSIVE.west());
        placeBarrel(world, PASSIVE.east());
        barrel(world, PASSIVE.west()).setItem(0, new ItemStack(Items.BRICK, 4));
    }

    boolean observe(ServerLevel world, BiConsumer<String, Boolean> check) {
        if (complete) return true;
        long age = world.getGameTime() - start;
        var pipe = (TransportNode) world.getBlockEntity(WATER);
        if (pipe.fluidContents().orElseThrow().amount() == 0 && pipe.clientFluidFlowMask() != 0)
            flowing = true;
        if (!removed && barrel(world, RETURN.west()).isEmpty()) {
            world.removeBlock(RETURN.east(), false);
            removed = true;
        }
        if (!switched && age >= 7) {
            world.setBlockAndUpdate(GATE.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            switched = true;
        }
        if (age == 10) {
            check.accept(
                    "redstone-open",
                    TransportBlock.connected(world.getBlockState(GATE), Direction.SOUTH));
            check.accept(
                    "normal-beats-restrictive",
                    insert(world, GATE, new ItemStack(Items.LAPIS_LAZULI), false) == 1);
        }
        if (age < 36) return false;
        check.accept(
                "partial-reroute-then-overflow",
                barrel(world, CHANGE.north(2)).countItem(Items.SUGAR) == 64
                        && barrel(world, CHANGE.south(2)).countItem(Items.SUGAR) == 3
                        && barrel(world, CHANGE.east()).countItem(Items.SUGAR) == 0);
        check.accept(
                "sorted-colored-items",
                barrel(world, SORT.east(2)).countItem(Items.DIAMOND) == 6
                        && barrel(world, SORT.south(2)).countItem(Items.EMERALD) == 7
                        && barrel(world, SORT.west()).countItem(Items.STICK) == 3);
        check.accept(
                "equal-cost-ordinary-and-nozzle",
                barrel(world, FORK.north()).countItem(Items.QUARTZ) == 16
                        && barrel(world, FORK.south()).countItem(Items.QUARTZ) == 16);
        check.accept(
                "no-passive-pull",
                barrel(world, PASSIVE.west()).countItem(Items.BRICK) == 4
                        && barrel(world, PASSIVE.east()).isEmpty());
        check.accept(
                "return-to-source",
                removed && barrel(world, RETURN.west()).countItem(Items.FLINT) == 2);
        check.accept(
                "redstone-and-overflow",
                barrel(world, GATE.south()).countItem(Items.LAPIS_LAZULI) == 1
                        && barrel(world, GATE.east(2)).countItem(Items.COAL) == 1);
        check.accept(
                "limited-inventory-full",
                barrel(world, RESERVE.east(2)).countItem(Items.REDSTONE) == 64);
        check.accept(
                "empty-nozzle-has-flow-then-clears", flowing && pipe.clientFluidFlowMask() == 0);
        check.accept(
                "near-and-distant-equal-fluid",
                NativeTransferAccess.volume(world, WATER.north(), Direction.UP) == 1200
                        && NativeTransferAccess.volume(world, WATER.east(3), Direction.UP) == 1200);
        complete = true;
        return true;
    }

    void restart(ServerLevel world, BiConsumer<String, Boolean> check) {
        placeBarrel(world, MIX.east());
        check.accept(
                "sorter-config-loaded",
                insert(world, SORT, new ItemStack(Items.EMERALD), true) == 1
                        && insert(world, SORT, new ItemStack(Items.STICK), true) == 0);
        world.removeBlock(GATE.above(), false);
    }

    boolean delivered(ServerLevel level, BiConsumer<String, Boolean> check) {
        var result = barrel(level, MIX.east());
        if (result.countItem(Items.GOLD_INGOT) != 2 || result.countItem(Items.IRON_INGOT) != 2)
            return false;
        check.accept(
                "mixed-batches-survive-restart",
                NativeTransferAccess.cargo(level, MIX, Direction.EAST).isEmpty());
        check.accept(
                "redstone-mode-survives-restart",
                !TransportBlock.connected(level.getBlockState(GATE), Direction.SOUTH));
        return true;
    }
}
