package com.machinera.mhera.gametest;

import com.machinera.mhera.industrial.WorkshopMenu;
import com.machinera.mhera.industrial.WorkshopNode;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Exercises the packaged recipe table, native ports, menu restrictions and exact FE costs. */
final class AlloyFurnaceChecks {
    private static final BlockPos BRONZE = new BlockPos(17, 162, 17);
    private static final BlockPos MIXED = BRONZE.east(2);
    private static final BlockPos ADVANCED = MIXED.east(2);
    private static final BlockPos NETHERITE = ADVANCED.east(2);
    private WorkshopMenu bronze;
    private WorkshopMenu mixed;
    private WorkshopMenu advanced;
    private WorkshopMenu netherite;
    private int resumedAt = -1;

    void setup(ServerLevel level, BiConsumer<String, Boolean> check) {
        var dust = NativeArmorCheckAccess.craft(level, bronzeGrid("copper_dust", "tin_dust"));
        check.accept(
                "bronze-craft-three-copper-dust-one-tin-dust",
                dust.is(NativeGameplayFixture.item("bronze_dust")) && dust.getCount() == 4);
        check.accept(
                "bronze-craft-rejects-crushed-ore",
                !NativeArmorCheckAccess.hasCraft(level, bronzeGrid("crushed_copper", "tin_dust"))
                        && !NativeArmorCheckAccess.hasCraft(
                                level, bronzeGrid("copper_dust", "crushed_tin"))
                        && !NativeArmorCheckAccess.hasCraft(
                                level, bronzeGrid("crushed_copper", "crushed_tin")));
        bronze = place(level, BRONZE, 12800);
        mixed = place(level, MIXED, 12800);
        advanced = place(level, ADVANCED, 12800);
        netherite = place(level, NETHERITE, 25600);
        check.accept(
                "alloy-only-base-recipes-without-addons",
                WorkshopPlatform.workshopRecipes("alloy_furnace").size() == 4);
        check.accept(
                "alloy-input-output-and-upgrade-slots",
                bronze.slots.stream().limit(27).filter(slot -> slot.isActive()).count() == 9
                        && !bronze.getSlot(9).mayPlace(new ItemStack(Items.COPPER_INGOT))
                        && bronze.getSlot(18)
                                .mayPlace(
                                        WorkshopPlatform.itemStack("mhera:overclocker_upgrade", 1))
                        && !bronze.getSlot(18)
                                .mayPlace(
                                        WorkshopPlatform.itemStack(
                                                "mhera:fluid_ejector_upgrade", 1)));
        check.accept(
                "alloy-reject-unrelated-and-duplicate-ingredients",
                !insert(level, BRONZE, "minecraft:dirt", 1)
                        && insert(level, BRONZE, "mhera:tin_dust", 1)
                        && !insert(level, BRONZE, "mhera:tin_ingot", 1)
                        && insert(level, BRONZE, "minecraft:copper_ingot", 3)
                        && !insert(level, BRONZE, "minecraft:iron_ingot", 1));
        bronze.getSlot(9).set(WorkshopPlatform.itemStack("mhera:bronze_ingot", 61));
        check.accept(
                "alloy-mixed-dusts-and-ingots",
                insert(level, MIXED, "mhera:bronze_dust", 3)
                        && insert(level, MIXED, "mhera:tin_ingot", 3)
                        && insert(level, MIXED, "minecraft:iron_ingot", 4));
        check.accept(
                "alloy-advanced-plates-unordered",
                insert(level, ADVANCED, "mhera:tin_plate", 3)
                        && insert(level, ADVANCED, "mhera:bronze_plate", 3)
                        && insert(level, ADVANCED, "mhera:iron_plate", 3));
        netherite.getSlot(2).set(new ItemStack(Items.GOLD_INGOT, 2));
        check.accept(
                "alloy-netherite-partial-input",
                insert(level, NETHERITE, "minecraft:netherite_scrap", 1));
    }

    void tick(ServerLevel level, int elapsed, BiConsumer<String, Boolean> check) {
        // Forced chunks can start ticking well after the server starts sprinting.
        if (resumedAt < 0 && (mixed.energy() == 0 || elapsed >= 1200)) {
            resumedAt = elapsed;
            check.accept(
                    "alloy-blocked-output-preserves-batch",
                    bronze.energy() == 12800
                            && count(bronze, 9, "mhera:bronze_ingot", 61)
                            && count(bronze, 0, "mhera:tin_dust", 1)
                            && count(bronze, 1, "minecraft:copper_ingot", 3));
            bronze.getSlot(9).remove(1);
            check.accept(
                    "alloy-exact-mixed-metal-payment",
                    mixed.energy() == 0
                            && count(mixed, 9, "mhera:mixed_metal_ingot", 2)
                            && count(mixed, 2, "minecraft:iron_ingot", 1)
                            && mixed.getSlot(0).getItem().isEmpty()
                            && mixed.getSlot(1).getItem().isEmpty());
            check.accept(
                    "alloy-advanced-output",
                    advanced.energy() == 0 && count(advanced, 9, "mhera:alloy", 2));
            check.accept(
                    "alloy-no-short-payment",
                    netherite.energy() == 25600
                            && netherite.progress() == 0
                            && netherite.getSlot(9).getItem().isEmpty()
                            && insert(level, NETHERITE, "minecraft:netherite_scrap", 1));
        } else if (resumedAt >= 0 && elapsed == resumedAt + 440) {
            check.accept(
                    "alloy-exact-fit-resumes",
                    bronze.energy() == 0
                            && count(bronze, 9, "mhera:bronze_ingot", 64)
                            && NativeTransferAccess.extract(
                                            level, BRONZE, Direction.DOWN, 64, false)
                                    == 64);
            check.accept(
                    "alloy-netherite-two-plus-two",
                    netherite.energy() == 0
                            && count(netherite, 9, "minecraft:netherite_ingot", 1)
                            && netherite.getSlot(0).getItem().isEmpty()
                            && netherite.getSlot(2).getItem().isEmpty());
        }
    }

    private static CraftingInput bronzeGrid(String copper, String tin) {
        var cu = NativeGameplayFixture.item(copper);
        return CraftingInput.of(
                2,
                2,
                List.of(
                        new ItemStack(cu),
                        new ItemStack(cu),
                        new ItemStack(NativeGameplayFixture.item(tin)),
                        new ItemStack(cu)));
    }

    private static WorkshopMenu place(ServerLevel level, BlockPos pos, int energy) {
        var player = FakePlayerFactory.getMinecraft(level);
        NativeGameplayFixture.place(level, player, "alloy_furnace", pos);
        var node = (WorkshopNode) level.getBlockEntity(pos);
        if (node.receive(energy) != energy) throw new AssertionError("Alloy furnace capacity");
        return (WorkshopMenu) node.createMenu(1, player.getInventory(), player);
    }

    private static boolean insert(ServerLevel level, BlockPos pos, String item, int count) {
        var stack = WorkshopPlatform.itemStack(item, count);
        return NativeTransferAccess.insertAny(level, pos, Direction.UP, stack, false) == count;
    }

    private static boolean count(WorkshopMenu menu, int slot, String item, int count) {
        var stack = menu.getSlot(slot).getItem();
        return stack.getCount() == count && stack.is(WorkshopPlatform.itemStack(item, 1).getItem());
    }
}
