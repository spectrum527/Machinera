package com.machinera.mhera.foamtest;

import com.machinera.mhera.industrial.WorkshopNode;
import com.machinera.mhera.world.FoamEquip;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Survival construction and container checks shared by the native world fixtures. */
public final class FoamChecks {
    private final Function<String, Block> blocks;
    private final Function<String, Item> items;
    private final BiConsumer<String, Boolean> check;

    private record Machine(WorkshopNode node, AbstractContainerMenu menu) {
        ItemStack slot(int index) {
            return menu.getSlot(index).getItem();
        }

        int remaining() {
            return node.fluidContents().get(0).amount();
        }
    }

    private int elapsed;
    private Machine enrich, fill, bottler, blocked, water, overflow;
    private AbstractContainerMenu generator;

    /** Uses the active loader's item and block registries. */
    public FoamChecks(
            Function<String, Block> blocks,
            Function<String, Item> items,
            BiConsumer<String, Boolean> check) {
        this.blocks = blocks;
        this.items = items;
        this.check = check;
    }

    private ItemStack stack(String path) {
        return new ItemStack(items.apply(path));
    }

    private static int room(ItemStack stack) {
        return stack.getItem() instanceof FoamEquip gear ? gear.room(stack) : -1;
    }

    /** Waits for item entities to be visible, then allows the machines to finish. */
    public boolean tick(ServerLevel level, ServerPlayer player, BlockPos origin) {
        if (!level.isPositionEntityTicking(origin)) return false;
        if (elapsed++ == 0) start(level, player, origin);
        return elapsed >= 130;
    }

    private void start(ServerLevel level, ServerPlayer player, BlockPos origin) {
        var previousPos = player.position();
        boolean sneaking = player.isShiftKeyDown();
        var previous = player.getItemBySlot(EquipmentSlot.CHEST);
        var main = player.getMainHandItem();
        var off = player.getOffhandItem();
        float pitch = player.getXRot();
        float yaw = player.getYRot();
        try {
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            player.setShiftKeyDown(false);
            collectAndSpray(level, player, origin);
            checkFuel(level, player, origin.north(2));
            var machines = origin.above(6);
            enrich = machine(level, player, machines, 3, "cf_pack", true);
            fill = machine(level, player, machines.east(2), 1, "foam_sprayer", false);
            var almostFull = fill.slot(0);
            ((FoamEquip) almostFull.getItem()).fill(almostFull, 7750);
            bottler = machine(level, player, machines.east(4), 0, "cf_pack", false);
            blocked = machine(level, player, machines.east(6), 1, "foam_sprayer", false);
            blocked.menu.getSlot(9).set(new ItemStack(Items.COBBLESTONE, 64));
            water = machine(level, player, machines.east(8), 1, "cf_pack", true);
            overflow = machine(level, player, machines.east(10), 3, "foam_sprayer", true);
            var partial = overflow.slot(0);
            ((FoamEquip) partial.getItem()).fill(partial, 7500);
        } finally {
            player.setItemSlot(EquipmentSlot.CHEST, previous);
            player.setItemInHand(InteractionHand.MAIN_HAND, main);
            player.setItemInHand(InteractionHand.OFF_HAND, off);
            player.setXRot(pitch);
            player.setYRot(yaw);
            player.setShiftKeyDown(sneaking);
            player.setPos(previousPos.x, previousPos.y, previousPos.z);
        }
    }

    private void checkFuel(ServerLevel level, ServerPlayer player, BlockPos pos) {
        level.setBlockAndUpdate(pos, blocks.apply("generator").defaultBlockState());
        generator =
                ((MenuProvider) level.getBlockEntity(pos))
                        .createMenu(9, player.getInventory(), player);
        var fuel = generator.getSlot(0);
        check.accept(
                "foam-wood-fuel-only",
                fuel.mayPlace(stack("wooden_scaffold"))
                        && fuel.mayPlace(stack("reinforced_wooden_scaffold"))
                        && !fuel.mayPlace(stack("iron_scaffold"))
                        && !fuel.mayPlace(stack("reinforced_iron_scaffold")));
        fuel.set(stack("wooden_scaffold"));
    }

    private void collectAndSpray(ServerLevel level, ServerPlayer player, BlockPos origin) {
        player.setPos(origin.getX() + .5, origin.getY() + 1, origin.getZ() + .5);
        player.setXRot(90);
        player.setYRot(0);
        var powder = stack("cf_powder");
        var slab =
                Blocks.OAK_SLAB
                        .defaultBlockState()
                        .setValue(BlockStateProperties.WATERLOGGED, true);
        level.setBlockAndUpdate(origin, slab);
        use(level, player, powder);
        check.accept(
                "foam-waterlogged-block-untouched",
                powder.getCount() == 1 && level.getBlockState(origin) == slab);
        level.setBlockAndUpdate(
                origin, Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 2));
        use(level, player, powder);
        check.accept(
                "foam-flowing-water-untouched",
                powder.getCount() == 1 && level.getBlockState(origin).is(Blocks.WATER));
        level.setBlockAndUpdate(origin, Blocks.WATER.defaultBlockState());
        use(level, player, powder);
        check.accept(
                "foam-powder-converts-source",
                powder.isEmpty()
                        && level.getBlockState(origin).is(blocks.apply("construction_foam")));
        var pack = stack("cf_pack");
        var sprayer = stack("foam_sprayer");
        var almostFull = stack("foam_sprayer");
        ((FoamEquip) almostFull.getItem()).fill(almostFull, 7500);
        use(level, player, almostFull);
        check.accept(
                "foam-partial-bucket-preserves-source",
                room(almostFull) == 500 && level.getFluidState(origin).isSource());
        use(level, player, pack);
        check.accept(
                "foam-pack-collects-source", level.isEmptyBlock(origin) && room(pack) == 79000);
        var chest = player.inventoryMenu.getSlot(6);
        check.accept(
                "foam-chest-accepts-pack-only", chest.mayPlace(pack) && !chest.mayPlace(sprayer));
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        use(level, player, pack);
        pack = player.getItemBySlot(EquipmentSlot.CHEST);
        check.accept(
                "foam-right-click-equips-pack",
                room(pack) == 79000 && player.getMainHandItem().isEmpty());
        player.setShiftKeyDown(true);
        player.setXRot(0);
        use(level, player, sprayer);
        var air = origin.above(2).south(3);
        check.accept(
                "foam-free-spray-from-pack",
                level.getBlockState(air).is(blocks.apply("foam"))
                        && room(pack) == 79100
                        && room(sprayer) == 8000);
        // The same random draw fails the ordinary one-in-three cure but sets every cast.
        level.getBlockState(air).randomTick(level, air, RandomSource.create(2));
        check.accept("foam-free-spray-slower", level.getBlockState(air).is(blocks.apply("foam")));
        castFrames(level, player, origin, pack, sprayer);
    }

    private void castFrames(
            ServerLevel level,
            ServerPlayer player,
            BlockPos origin,
            ItemStack pack,
            ItemStack sprayer) {
        String[] frames = {
            "wooden_scaffold",
            "iron_scaffold",
            "reinforced_wooden_scaffold",
            "reinforced_iron_scaffold"
        };
        for (int i = 0; i < frames.length; i++) {
            var pos = origin.east(i);
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(pos, blocks.apply(frames[i]).defaultBlockState());
        }
        player.setShiftKeyDown(false);
        player.gameMode.useItemOn(
                player,
                level,
                sprayer,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(origin), Direction.UP, origin, false));
        for (int i = 0; i < frames.length; i++) {
            var pos = origin.east(i);
            level.getBlockState(pos).randomTick(level, pos, RandomSource.create(2));
            check.accept(
                    "foam-first-tick-" + frames[i],
                    level.getBlockState(pos)
                            .is(blocks.apply(i == 0 ? "white_wall" : "reinforced_stone")));
        }
        var drops =
                level
                        .getEntitiesOfClass(
                                ItemEntity.class,
                                new AABB(origin).expandTowards(3, 0, 0).inflate(.5))
                        .stream()
                        .map(ItemEntity::getItem)
                        .toList();
        int[] expected = {2, 1, 0, 0};
        for (int i = 0; i < frames.length; i++) {
            var item = items.apply(frames[i]);
            int count = drops.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
            check.accept("foam-returns-" + frames[i], count == expected[i]);
        }
        check.accept(
                "foam-casts-consume-four-charges-and-fences",
                room(pack) == 79500
                        && drops.stream().noneMatch(s -> s.is(items.apply("iron_fence"))));
    }

    private static void use(ServerLevel level, ServerPlayer player, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        player.gameMode.useItem(player, level, held, InteractionHand.MAIN_HAND);
    }

    private Machine machine(
            ServerLevel level,
            ServerPlayer player,
            BlockPos pos,
            int mode,
            String tool,
            boolean useWater) {
        level.setBlockAndUpdate(
                pos, blocks.apply(mode == 0 ? "fluid_bottler" : "canner").defaultBlockState());
        var node = (WorkshopNode) level.getBlockEntity(pos);
        player.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + 1.5);
        var menu = node.createMenu(8, player.getInventory(), player);
        for (int i = 0; i < mode; i++)
            if (!menu.clickMenuButton(player, 0))
                throw new AssertionError("Cannot select foam canning mode");
        player.setItemInHand(
                InteractionHand.MAIN_HAND,
                useWater ? new ItemStack(Items.WATER_BUCKET) : stack("construction_foam_bucket"));
        var vessel = stack(tool);
        if (!node.exchangeHeldFluid(player, InteractionHand.MAIN_HAND, Direction.UP)
                || !menu.getSlot(0).mayPlace(vessel))
            throw new AssertionError("Cannot load " + tool + " in mode " + mode);
        menu.getSlot(0).set(vessel);
        if (mode == 3) menu.getSlot(1).set(stack("cf_powder"));
        node.receive(1600);
        return new Machine(node, menu);
    }

    /** Checks committed output, unconsumed inputs and residual liquid after the work cycles. */
    public void verify() {
        check.accept("foam-generator-burns-wood", generator.getSlot(0).getItem().isEmpty());
        check.accept(
                "foam-enrich-keeps-whole-batch",
                room(overflow.slot(0)) == 500
                        && overflow.slot(1).isEmpty()
                        && overflow.slot(9).isEmpty()
                        && overflow.node.fluidContents().get(1).amount() == 1000);
        check.accept(
                "foam-enrich-backpack",
                room(enrich.slot(9)) == 79000
                        && enrich.remaining() == 0
                        && enrich.slot(0).isEmpty()
                        && enrich.slot(1).isEmpty()
                        && enrich.node.fluidContents().get(1).amount() == 0);
        check.accept(
                "foam-canner-partial-and-full",
                room(fill.slot(9)) == 0
                        && fill.remaining() == 750
                        && !fill.menu.getSlot(0).mayPlace(fill.slot(9)));
        check.accept(
                "foam-bottler-backpack",
                room(bottler.slot(9)) == 79000 && bottler.remaining() == 0);
        check.accept(
                "foam-blocked-output-unchanged",
                room(blocked.slot(0)) == 8000 && blocked.remaining() == 1000);
        check.accept(
                "foam-rejects-water",
                room(water.slot(0)) == 80000
                        && water.remaining() == 1000
                        && water.slot(9).isEmpty());
    }
}
