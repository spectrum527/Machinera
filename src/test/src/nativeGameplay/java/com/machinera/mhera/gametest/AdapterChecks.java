package com.machinera.mhera.gametest;

import static com.machinera.mhera.gametest.NativeTransferAccess.fe;

import com.machinera.mhera.gameplay.IndustrialMachine;
import com.machinera.mhera.industrial.PowerNode;
import com.machinera.mhera.platform.CapabilityFacade.Face;
import com.machinera.mhera.wrench.WrenchTarget;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Exercise both native energy APIs through the installed mod and a cold world restart. */
final class AdapterChecks {
    private static final BlockPos LINE = new BlockPos(3, 260, 5);
    private static final List<String> TIERS = List.of("lv", "mv", "hv", "ev", "iv");
    private static final List<String> WIRES =
            List.of(
                    "insulated_tin_cable",
                    "insulated_copper_cable",
                    "double_insulated_gold_cable",
                    "triple_insulated_iron_cable",
                    "glass_fibre_cable");

    private AdapterChecks() {}

    static void start(ServerLevel world, boolean read, BiConsumer<String, Boolean> check) {
        for (int i = 0; i < TIERS.size(); i++) {
            var id = TIERS.get(i) + "_energy_adapter";
            var pos = LINE.above(3 + 3 * i);
            var face = Direction.values()[i];
            int eu = 32 << (2 * i);
            if (!read) {
                craft(world, pos, id, i, check);
                place(world, pos, id, face);
            }
            var device = node(world, pos);
            if (read) {
                check.accept(
                        id + "-restart",
                        device.storedEu() == eu - .75
                                && device.offer() == eu - .75
                                && fe(world, pos, face, true, 3, true) == 3
                                && fe(world, pos, face, false, 1, true) == 0);
                continue;
            }
            var ports = device.energyPorts();
            check.accept(
                    id + "-ports",
                    ports.outputs().isEmpty()
                            && ports.inputs().size() == 5
                            && !ports.inputs().contains(Face.valueOf(face.name()))
                            && fe(world, pos, face.getOpposite(), true, 1, true) == -1
                            && device.packetLimit() == eu
                            && device.bufferedEu().capacity() == eu * 8);
            check.accept(
                    id + "-eu-to-fe",
                    device.receive(eu) == eu
                            && device.receive(1) == 0
                            && fe(world, pos, face, false, Integer.MAX_VALUE, true) == 4 * eu
                            && device.storedEu() == eu
                            && fe(world, pos, face, false, 3, false) == 3
                            && device.storedEu() == eu - .75
                            && device.offer() == 0);
            selectReverse(world, pos, check, id);
            check.accept(
                    id + "-preserved",
                    device.offer() == eu - .75
                            && device.receive(1) == 0
                            && fe(world, pos, face, false, 1, false) == 0
                            && fe(world, pos, face, true, 1, false) == 0
                            && device.energyPorts().inputs().isEmpty()
                            && device.energyPorts().outputs().size() == 5);
        }
        if (read) return;
        checkRotation(world, check);
        // A directional EU source, a pair of facing FE ports and a receiving EU storage block.
        place(world, LINE, "batbox", Direction.EAST);
        place(world, LINE.east(), "lv_energy_adapter", Direction.EAST);
        place(world, LINE.east(2), "lv_energy_adapter", Direction.WEST);
        place(world, LINE.east(3), "batbox", Direction.EAST);
        selectReverse(world, LINE.east(2), check, "line");
        var input = LINE.east(2);
        check.accept(
                "adapter-fe-to-eu",
                fe(world, input, Direction.WEST, true, 200, true) == 128
                        && node(world, input).storedEu() == 0
                        && fe(world, input, Direction.WEST, true, 5, false) == 5
                        && fe(world, input, Direction.WEST, true, 200, false) == 123
                        && fe(world, input, Direction.WEST, true, 1, false) == 0
                        && node(world, input).offer() == 32);
        check.accept("adapter-line-source", box(world, LINE).receive(160) == 160);
    }

    private static void checkRotation(ServerLevel world, BiConsumer<String, Boolean> check) {
        var pos = LINE.south(5);
        var cable = NativeGameplayFixture.block("insulated_tin_cable").defaultBlockState();
        world.setBlockAndUpdate(pos.east(), cable);
        world.setBlockAndUpdate(pos.west(), cable);
        place(world, pos, "lv_energy_adapter", Direction.EAST);
        var state = world.getBlockState(pos);
        var wrench = (WrenchTarget) state.getBlock();
        var original = NativeTransferAccess.feProbe(world, pos, Direction.EAST);
        check.accept(
                "adapter-before-turn",
                node(world, pos).receive(1) == 1
                        && original.getAsInt() == 4
                        && !world.getBlockState(pos.east()).getValue(BlockStateProperties.WEST)
                        && world.getBlockState(pos.west()).getValue(BlockStateProperties.EAST));
        check.accept(
                "adapter-after-turn",
                wrench.wrenchTurn(world, pos, state, Direction.WEST)
                        && original.getAsInt() == 0
                        && fe(world, pos, Direction.EAST, false, 4, true) == -1
                        && fe(world, pos, Direction.WEST, false, 4, true) == 4
                        && world.getBlockState(pos.east()).getValue(BlockStateProperties.WEST)
                        && !world.getBlockState(pos.west()).getValue(BlockStateProperties.EAST));
    }

    static void checkLine(ServerLevel world, BiConsumer<String, Boolean> check) {
        check.accept(
                "adapter-line-no-duplication",
                box(world, LINE).energy() == 0
                        && node(world, LINE.east()).storedEu() == 0
                        && node(world, LINE.east(2)).storedEu() == 0
                        && box(world, LINE.east(3)).energy() == 192);
    }

    private static void craft(
            ServerLevel world, BlockPos pos, String id, int i, BiConsumer<String, Boolean> check) {
        var player = FakePlayerFactory.getMinecraft(world);
        var grid =
                new CraftingMenu(
                        59, player.getInventory(), ContainerLevelAccess.create(world, pos));
        grid.getSlot(2)
                .set(
                        new ItemStack(
                                NativeGameplayFixture.item(
                                        i < 3 ? "circuit" : "advanced_circuit")));
        grid.getSlot(4).set(new ItemStack(NativeGameplayFixture.item(WIRES.get(i))));
        grid.getSlot(5).set(new ItemStack(NativeGameplayFixture.item("machine")));
        grid.getSlot(6).set(new ItemStack(NativeGameplayFixture.item(WIRES.get(i))));
        grid.getSlot(8).set(new ItemStack(Items.REDSTONE));
        grid.slotsChanged(grid.getSlot(1).container);
        check.accept(id + "-craft", grid.getSlot(0).getItem().is(NativeGameplayFixture.item(id)));
    }

    private static void selectReverse(
            ServerLevel world, BlockPos pos, BiConsumer<String, Boolean> check, String id) {
        var player = FakePlayerFactory.getMinecraft(world);
        player.setPos(pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5);
        var menu = node(world, pos).createMenu(60, player.getInventory(), player);
        var previous = player.containerMenu;
        player.containerMenu = menu;
        try {
            check.accept(
                    id + "-menu",
                    menu.slots.size() == 36
                            && !menu.clickMenuButton(player, 2)
                            && menu.clickMenuButton(player, 1)
                            && menu.clickMenuButton(player, 1));
        } finally {
            player.containerMenu = previous;
        }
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
