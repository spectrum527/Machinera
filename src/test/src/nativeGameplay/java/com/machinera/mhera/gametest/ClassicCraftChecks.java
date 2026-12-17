package com.machinera.mhera.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/**
 * Submit the observed Classic and survival-access patterns through a vanilla server crafting grid.
 */
final class ClassicCraftChecks {
    private ClassicCraftChecks() {}

    static void run(ServerLevel level, BiConsumer<String, Boolean> check) {
        PipeGeometryChecks.run(level, NativeGameplayFixture::block);
        check.accept("all-1024-physical-pipe-shapes", true);
        checkUuCraft(
                level,
                check,
                "circuit",
                "mhera:iron_plate",
                "minecraft:redstone",
                "minecraft:redstone");
        checkUuCraft(
                level,
                check,
                "advanced_circuit",
                "mhera:circuit",
                "minecraft:glowstone_dust",
                "minecraft:glowstone_dust");
        checkUuCraft(level, check, "electric_motor", "mhera:coil", "minecraft:iron_ingot");
        checkUuCraft(level, check, "carbon_mesh", "mhera:carbon_fibre");
        checkUuCraft(
                level,
                check,
                "raw_crystal_memory",
                "mhera:silicon_dioxide_dust",
                "mhera:silicon_dioxide_dust",
                "mhera:obsidian_dust");
        var player = FakePlayerFactory.getMinecraft(level);
        var source =
                Objects.requireNonNull(
                        ClassicCraftChecks.class.getResourceAsStream("/classic-recipes.json"));
        try (var reader = new InputStreamReader(source, StandardCharsets.UTF_8)) {
            for (JsonElement element :
                    JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("recipes")) {
                var recipe = element.getAsJsonObject();
                String result = recipe.get("output").getAsString();
                var grid =
                        new CraftingMenu(
                                55,
                                player.getInventory(),
                                ContainerLevelAccess.create(level, new BlockPos(5, 150, 5)));
                if (recipe.has("pattern")) {
                    int row = 0;
                    for (var line : recipe.getAsJsonArray("pattern")) {
                        char[] chars = line.getAsString().toCharArray();
                        for (int x = 0; x < chars.length; x++)
                            if (chars[x] != ' ')
                                grid.getSlot(1 + row * 3 + x)
                                        .set(
                                                sampleIngredient(
                                                        result,
                                                        recipe.getAsJsonObject("key")
                                                                .get(Character.toString(chars[x]))
                                                                .getAsString()));
                        row++;
                    }
                } else {
                    int i = 1;
                    for (var ingredient : recipe.getAsJsonArray("ingredients"))
                        grid.getSlot(i++).set(sampleIngredient(result, ingredient.getAsString()));
                }
                grid.slotsChanged(grid.getSlot(1).container);
                var actual = grid.getSlot(0).getItem();
                check.accept(
                        "craft-" + result,
                        actual.is(NativeGameplayFixture.item(result))
                                && actual.getCount() == recipe.get("count").getAsInt());
            }
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static void checkUuCraft(
            ServerLevel level, BiConsumer<String, Boolean> check, String result, String... parts) {
        var grid =
                new CraftingMenu(
                        55,
                        FakePlayerFactory.getMinecraft(level).getInventory(),
                        ContainerLevelAccess.create(level, new BlockPos(5, 150, 5)));
        // Spread ingredients across the grid to verify that the shortcuts really are shapeless.
        grid.getSlot(9).set(sample("mhera:uu_matter"));
        for (int i = 0; i < parts.length; i++) {
            grid.getSlot(1 + 2 * i).set(sample(parts[i]));
        }
        grid.slotsChanged(grid.getSlot(1).container);
        var actual = grid.getSlot(0).getItem();
        check.accept(
                "craft-uu-" + result,
                actual.is(NativeGameplayFixture.item(result)) && actual.getCount() == 1);
    }

    private static ItemStack sampleIngredient(String output, String id) {
        // The observed layouts are retained, with the native shell required by this release.
        if (id.equals("mhera:empty_cell")) {
            id =
                    switch (output) {
                        case "near_depleted_uranium", "bio_cell", "hydrated_coal_cell" ->
                                "mhera:fluid_cell";
                        default -> id;
                    };
        }
        return sample(id);
    }

    private static ItemStack sample(String id) {
        var registry = BuiltInRegistries.ITEM;
        return new ItemStack(
                registry.stream()
                        .filter(item -> registry.getKey(item).toString().equals(id))
                        .findFirst()
                        .orElseThrow());
    }
}
