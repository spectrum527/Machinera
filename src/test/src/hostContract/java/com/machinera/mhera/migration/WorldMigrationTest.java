package com.machinera.mhera.migration;

import static com.machinera.mhera.migration.MigrationTags.*;
import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.minecraft.nbt.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WorldMigrationTest {
    @TempDir Path directory;
    private static final Map<String, String> CURRENT =
            Map.of("minecraft", "1.21.1", "neoforge", "21.1.265", "mhera", "4.0.0");

    private Path seed(String version, String player) throws Exception {
        var dir = Files.createDirectory(directory.resolve(version));
        var root =
                MigrationHost.parse(
                        """
                {Data:{DataVersion:3955,Version:{Name:"1.21.1"},Player:%s},
                fml:{LoadingModList:[{ModId:minecraft,ModVersion:"1.21.1"},
                {ModId:neoforge,ModVersion:"21.1.265"},{ModId:mhera,ModVersion:"%s"}]}}
                """
                                .formatted(player, version));
        Files.write(dir.resolve("level.dat"), write(root, 1));
        Files.write(dir.resolve("level.dat_old"), write(root, 1));
        return dir;
    }

    @Test
    void enderStorageRetainsItsSelectorAndMigratesBothInventories() throws Exception {
        for (int active = 0; active <= 1; active++) {
            var world = seed(active == 0 ? "3.2.5" : "3.9.9", "{}");
            var storage = Files.createDirectory(world.resolve("EnderStorage"));
            var selector = new byte[] {(byte) active};
            Files.write(storage.resolve("lock.dat"), selector);
            for (int n = 1; n <= 2; n++) {
                var tag =
                        MigrationHost.parse(
                                """
                    {channel:{Items:[{id:"mhera:re_battery",count:1,components:{"mhera:eu":%dd}}]}}
                    """
                                        .formatted(n * 450));
                Files.write(storage.resolve("data" + n + ".dat"), write(tag, 1));
            }
            WorldMigration.open(world, () -> CURRENT);
            WorldMigration.open(world, () -> fail("attempted repeat migration"));
            assertArrayEquals(selector, Files.readAllBytes(storage.resolve("lock.dat")));
            for (int n = 1; n <= 2; n++) {
                var tag = read(Files.readAllBytes(storage.resolve("data" + n + ".dat")), 1);
                var battery = compound(list(child(tag, "channel"), "Items").get(0));
                assertEquals(
                        LongTag.valueOf(n * 1800L), child(battery, "components").get("mhera:fe"));
            }
        }
    }

    @Test
    void enderStorageExceptionDoesNotHideCorruptionOrOtherLockFiles() throws Exception {
        var world = seed("3.2.5", "{}");
        var original = Files.readAllBytes(world.resolve("level.dat"));
        var storage = Files.createDirectory(world.resolve("EnderStorage"));
        for (Path path :
                List.of(
                        storage.resolve("lock.dat"),
                        world.resolve("lock.dat"),
                        storage.resolve("data1.dat"))) {
            Files.write(
                    path, new byte[] {(byte) (path.equals(storage.resolve("lock.dat")) ? 2 : 1)});
            var error =
                    assertThrows(
                            IOException.class, () -> WorldMigration.open(world, () -> CURRENT));
            assertTrue(error.getMessage().contains(world.relativize(path).toString()));
            assertArrayEquals(original, Files.readAllBytes(world.resolve("level.dat")));
            Files.delete(path);
        }
    }

    @Test
    void bothSourcesUpgradeOnlyOnceIncludingEmbeddedPlayerAndOldLevel() throws Exception {
        for (String version : List.of("3.2.5", "3.9.9")) {
            Path world =
                    seed(
                            version,
                            """
                    {Inventory:[{id:"minecraft:shulker_box",count:1,components:{"minecraft:container":[{slot:0,
                    item:{id:"mhera:re_battery",components:{"mhera:eu":450.125d}}}]}}]}
                    """);
            WorldMigration.open(world, () -> CURRENT);
            for (String filename : List.of("level.dat", "level.dat_old")) {
                var root = read(Files.readAllBytes(world.resolve(filename)), 1);
                var player = child(child(root, "Data"), "Player");
                var box = compound(list(player, "Inventory").get(0));
                var stack =
                        child(
                                compound(
                                        list(child(box, "components"), "minecraft:container")
                                                .get(0)),
                                "item");
                assertEquals(LongTag.valueOf(1801), child(stack, "components").get("mhera:fe"));
                assertFalse(stack.contains("count"));
                assertFalse(child(stack, "components").contains("mhera:eu"));
                assertEquals(
                        "4.0.0",
                        text(
                                compound(list(child(root, "fml"), "LoadingModList").get(2)),
                                "ModVersion"));
            }
            WorldMigration.open(world, () -> fail("attempted repeat migration"));
        }
        try (var entries = Files.list(directory.resolve("mhera-backups"))) {
            assertEquals(2, entries.count());
        }
    }

    @Test
    void newAndCurrentWorldsDoNotTriggerMigration() throws Exception {
        WorldMigration.open(Files.createDirectory(directory.resolve("fresh")), () -> fail());
        Path current = seed("4.0.0", "{}");
        WorldMigration.open(current, () -> fail());
        assertFalse(Files.exists(directory.resolve("mhera-backups")));
        Files.writeString(current.resolve(WorldTransaction.PENDING), "restore");
        assertThrows(IOException.class, () -> WorldMigration.open(current, () -> CURRENT));
    }

    @Test
    void unknownSourceLoaderMismatchAndNegativeEnergyRefuseAccess() throws Exception {
        var unsupported = seed("3.2.4", "{}");
        assertThrows(
                IllegalArgumentException.class,
                () -> WorldMigration.open(unsupported, () -> CURRENT));
        var world =
                seed(
                        "3.9.9",
                        "{Inventory:[{id:\"mhera:re_battery\",components:{\"mhera:eu\":-0.01d}}]}");
        var before = Files.readAllBytes(world.resolve("level.dat"));
        var bad = new HashMap<>(CURRENT);
        bad.put("neoforge", "21.1.264");
        assertThrows(IllegalArgumentException.class, () -> WorldMigration.open(world, () -> bad));
        assertFalse(Files.exists(directory.resolve("mhera-backups")));
        assertThrows(IOException.class, () -> WorldMigration.open(world, () -> CURRENT));
        assertArrayEquals(before, Files.readAllBytes(world.resolve("level.dat")));
        try (var entries = Files.list(directory.resolve("mhera-backups"))) {
            assertArrayEquals(
                    before,
                    Files.readAllBytes(
                            entries.findFirst().orElseThrow().resolve("world/level.dat")));
        }
    }

    @Test
    void roundInFeBeforeSplittingRefundsAndRetainFractionalGeneration() throws Exception {
        for (boolean forge : List.of(true, false)) {
            var records = new LegacyRecords(WorldMigration.ERA, forge);
            double[] amounts = {
                0.1, Math.nextDown(0.125), 0.125, 0.2, 0.625, 1.125, 1000000000.125
            };
            long[] expected = {0, 0, 1, 1, 3, 5, 4000000001L};
            for (int i = 0; i < amounts.length; i++) {
                var data =
                        MigrationHost.parse("{id:\"mhera:power_device\",water_fraction:0.0625d}");
                data.putDouble("eu", amounts[i]);
                records.visit(data);
                assertEquals(LongTag.valueOf(expected[i]), data.get("fe"));
                assertEquals(DoubleTag.valueOf(0.25), data.get("water_fraction"));
            }
            var item = MigrationHost.parse("{id:\"mhera:iv_energy_adapter\",count:1}");
            var charge = new CompoundTag();
            charge.putDouble(forge ? "mhera_energy" : "mhera:eu", 40960.125);
            item.put(forge ? "tag" : "components", charge);
            records.visit(item);
            var body = child(charge, forge ? "BlockEntityTag" : "minecraft:block_entity_data");
            assertEquals(163840, integer(body, "fe", -1));
            assertEquals(1, integer(body, "refund_fe", -1));
        }
    }

    @Test
    void transformerRoundingNeverExceedsItsOriginalBudget() throws Exception {
        var records = new LegacyRecords(WorldMigration.ERA, false);
        var tag =
                MigrationHost.parse(
                        "{id:\"ecera:molecular_transformer\",total_eu:1d,energy_used:0.625d,energy_in:0.375d}");
        records.visit(tag);
        assertEquals(3, integer(tag, "energy_used_fe", -1));
        assertEquals(1, integer(tag, "energy_in_fe", -1));
        var invalid =
                MigrationHost.parse(
                        "{id:\"ecera:molecular_transformer\",total_eu:1d,energy_used:0.625d,energy_in:0.5d}");
        assertThrows(IllegalArgumentException.class, () -> records.visit(invalid));
    }

    @Test
    void fractionalCostsRoundOnlyAfterScaling() throws Exception {
        var path = Path.of("trera/general.json");
        var json = MigrationData.edit(path, "{\"terminalDispatchCostEu\":0.625}".getBytes());
        assertTrue(new String(json).contains("\"terminalDispatchCostFe\": 3"));
        var wiki =
                MigrationData.edit(
                        Path.of("recipe.json"),
                        """
                {"type":"machine_recipe","energy_unit":"EU","energy_per_tick":0.2,"duration_ticks":5,"total_energy":1}
                """
                                .getBytes());
        var data = JsonParser.parseString(new String(wiki)).getAsJsonObject();
        assertEquals(1, data.get("energy_per_tick").getAsInt());
        assertEquals(5, data.get("total_energy").getAsInt());
        assertThrows(
                IllegalArgumentException.class,
                () -> MigrationData.edit(path, "{\"terminalDispatchCostEu\":-0.01}".getBytes()));
    }

    @Test
    void paletteCompactionDoesNotGiveTheExistingTransformerARefund() throws Exception {
        var root =
                MigrationHost.parse(
                        """
            {xPos:0,zPos:0,sections:[{Y:-1b,block_states:{palette:[{Name:"minecraft:air"},
                {Name:"mhera:iv_energy_adapter",Properties:{facing:west}},{Name:"mhera:ev_transformer",Properties:{facing:west}}]}}],
              block_entities:[{x:0,y:-16,z:0,id:"mhera:power_device",mode:0,eu:65536d,credit:1.25d},
              {x:1,y:-16,z:0,id:"mhera:power_device",mode:0,eu:5d}]}
            """);
        long[] indices = new long[256];
        indices[0] = 33;
        var states = child(compound(list(root, "sections").get(0)), "block_states");
        states.putLongArray("data", indices);
        var missing = root.copy();
        missing.remove("block_entities");
        var records = new LegacyRecords(WorldMigration.ERA, false);
        assertThrows(IllegalArgumentException.class, () -> records.visit(missing));
        assertTrue(records.visit(root));
        assertEquals(2, list(states, "palette").size());
        assertEquals(17, ((LongArrayTag) states.get("data")).getAsLongArray()[0]);
        var old = compound(list(root, "block_entities").get(0));
        var other = compound(list(root, "block_entities").get(1));
        assertEquals(2, integer(old, "mode", -1));
        assertEquals(5, integer(old, "credit_fe", -1));
        assertEquals(163840, integer(old, "fe", -1));
        assertEquals(98304, integer(old, "refund_fe", -1));
        assertEquals(0, integer(other, "mode", -1));
        assertEquals(20, integer(other, "fe", -1));
        assertFalse(other.contains("refund_fe"));
        for (int codec : List.of(1, 2, 3)) assertEquals(root, read(write(root, codec), codec));
    }

    @Test
    void warehouseAndMachineOwnersPreserveNonEnergyBalances() throws Exception {
        var root =
                MigrationHost.parse(
                        """
            {machines:[
            {id:"mnera:atm_machine",mnera:{stored_eu:12d,fuel_rem:3}},
            {id:"trera:smart_port",trera:{eu:14400d,priority:2}},
            {id:"cvera:machine",cvera:{version:1,machine:juicer,energy:123d,paid:5,ticks:80,draw:4,reserve:320,signature:{power:4}}},
            {id:"avera:mana_fluid_generator",avera_eu:24d,avera_pending_eu:160,avera_pending_max_eu:160},
            {id:"ecera:molecular_transformer",total_eu:2500000000d,energy_used:1250d,energy_in:10d},
            {id:"cpera:eu_adapter",Energy:{energy:98765}},
            {id:"mhera:power_device",eu:20d,NeoForgeData:{mhera_machine_sides:940}}],
            account:{balance:552L,price:15},shipment:{eta:483,paid:1b,tracking:abc},
            storage:[{s:1,i:"trera:operation_terminal",c:1}]}
            """);
        var row = compound(list(root, "storage").get(0));
        row.putString(
                "n",
                "{id:\"trera:operation_terminal\",count:1,components:{\"minecraft:custom_data\":{treraTerminalEu:10.5d}}}");
        var original = root.copy();
        new LegacyRecords(WorldMigration.ERA, false).visit(root);
        var machines = list(root, "machines");
        assertEquals(
                12, integer(child(compound(machines.get(0)), "mnera"), "fuel_remaining_fe", -1));
        assertEquals(57600, integer(child(compound(machines.get(1)), "trera"), "fe", -1));
        var kitchen = child(compound(machines.get(2)), "cvera");
        assertEquals(2, integer(kitchen, "version", 0));
        assertEquals(5, integer(kitchen, "paid", 0));
        assertEquals(16, integer(kitchen, "draw", 0));
        assertEquals(1280, integer(kitchen, "reserve", 0));
        assertEquals(16, integer(child(kitchen, "signature"), "power", 0));
        assertEquals(640, integer(compound(machines.get(3)), "pending_fe", -1));
        assertEquals(10000000000L, integer(compound(machines.get(4)), "total_fe", -1));
        assertEquals(list(original, "machines").get(5), machines.get(5));
        assertEquals(
                940,
                integer(child(compound(machines.get(6)), "NeoForgeData"), "mhera_item_sides", 0));
        assertEquals(child(original, "account"), child(root, "account"));
        assertEquals(child(original, "shipment"), child(root, "shipment"));
        assertEquals(
                42,
                integer(child(MigrationHost.parse(text(row, "n")), "components"), "trera:fe", 0));
    }

    @Test
    void forgeItemsChargedStacksAndTerminalAliases() throws Exception {
        var records = new LegacyRecords(WorldMigration.ERA, true);
        var row = MigrationHost.parse("{S:1,I:\"mnera:comm_terminal\",C:1}");
        row.putString("N", "{mnera_energy_eu:10,energy_eu:10,Binding:[I;1,2,3]}");
        records.visit(row);
        assertEquals(40, integer(MigrationHost.parse(text(row, "N")), "mnera_fe", -1));
        for (String data :
                List.of(
                        "{id:\"mnera:comm_terminal\",Count:1b,tag:{energy_eu:1,mnera_energy_eu:2}}",
                        "{id:\"mhera:re_battery\",Count:2b,tag:{mhera_energy:1}}",
                        "{id:\"mhera:re_battery\",Count:1b,tag:{mhera_energy:10001}}",
                        "{id:\"mhera:power_device\",eu:1,fe:5L}",
                        "{id:\"mhera:power_device\",eu:-1}",
                        "{id:\"mhera:power_device\",eu:9223372036854775807L}")) {
            var tag = MigrationHost.parse(data);
            assertThrows(IllegalArgumentException.class, () -> records.visit(tag));
        }
    }

    @Test
    void playerRecipeBookAndStatCollisions() throws Exception {
        var tag =
                MigrationHost.parse(
                        """
            {recipeBook:{recipes:["mhera:ev_energy_adapter","mhera:iv_energy_adapter"],
                toBeDisplayed:["mhera:lv_energy_adapter"]}}
            """);
        new LegacyRecords(WorldMigration.ERA, false).visit(tag);
        assertEquals(1, list(child(tag, "recipeBook"), "recipes").size());
        assertEquals(
                StringTag.valueOf("mhera:industry/shaped/ev_transformer"),
                list(child(tag, "recipeBook"), "recipes").get(0));
        var stats =
                MigrationData.edit(
                        Path.of("players/stats/user.json"),
                        """
            {"stats":{"minecraft:used":{"mhera:iv_energy_adapter":4,"mhera:ev_energy_adapter":7,"mhera:ev_transformer":3}}}
            """
                                .getBytes());
        assertEquals(
                14,
                JsonParser.parseString(new String(stats))
                        .getAsJsonObject()
                        .getAsJsonObject("stats")
                        .getAsJsonObject("minecraft:used")
                        .get("mhera:ev_transformer")
                        .getAsInt());
    }

    @Test
    void ecoleraKeepsConvertedValuesWhenThreeRestoresItsEuKeys() throws Exception {
        var installed = Map.of("ecera", "4.0.0");
        var file = directory.resolve("ecera-common.toml");
        String eu =
                """
                [solar]
                advancedSolarGenDay = 8
                advancedSolarStorage = 32_000
                hybridHelmetGenNight = 13
                quantumGeneratorDefaultTier = 3
                [gas]
                naturalGasEnergyPerBucket = 10500
                waterGasOutputEuPerTick = 32
                """;
        Files.writeString(file, eu);
        LegacyConfig.prepare(directory, installed);
        String first = Files.readString(file);
        assertTrue(first.contains("advancedSolarStorage = 128000"));
        assertTrue(first.contains("hybridHelmetGenNight = 52"));
        assertTrue(first.contains("waterGasOutputFePerTick = 128"));
        assertFalse(first.contains("quantumGeneratorDefaultTier"));
        // Forge reorders fields, reintroduces the tier and drops FePerTick on downgrade.
        String rollback =
                """
                [gas]
                waterGasOutputEuPerTick = 32
                naturalGasEnergyPerBucket = 42000
                [solar]
                quantumGeneratorDefaultTier = 3
                #Range: 1 ~ 1000000000
                advancedSolarStorage = 128000
                advancedSolarGenDay = 32
                hybridHelmetGenNight = 52
                """;
        Files.writeString(file, rollback);
        LegacyConfig.prepare(directory, installed);
        String retried = Files.readString(file);
        assertEquals(
                rollback.replace("waterGasOutputEuPerTick = 32", "waterGasOutputFePerTick = 128")
                        .replace("quantumGeneratorDefaultTier = 3\n", ""),
                retried);
        LegacyConfig.prepare(directory, installed);
        assertEquals(retried, Files.readString(file));
        try (var backups = Files.newDirectoryStream(directory, "*.bak")) {
            var copies = new ArrayList<String>();
            for (var backup : backups) copies.add(Files.readString(backup));
            assertEquals(2, copies.size());
            assertTrue(copies.containsAll(List.of(eu, rollback)));
        }
        Files.writeString(file, eu);
        LegacyConfig.prepare(directory, installed);
        assertEquals(first, Files.readString(file));
    }

    @Test
    void firstInstallAlsoRemembersTheLoadedFeValuesWithoutAnEuBackup() throws Exception {
        var file = directory.resolve("ecera-common.toml");
        var snapshot = directory.resolve("ecera-common.toml.last-fe.bak");
        var installed = Map.of("ecera", "4.0.0");
        String loaded =
                "[solar]\nadvancedSolarStorage = 128000\nadvancedSolarGenDay = 37\n[gas]\nwaterGasSolarFePerTick = 8\n";
        String rolled = loaded.replace("waterGasSolarFePerTick = 8", "waterGasSolarEuPerTick = 2");
        Files.writeString(file, loaded);
        LegacyConfig.prepare(directory, installed);
        LegacyConfig.snapshot(directory);
        assertEquals(loaded, Files.readString(snapshot));
        Files.writeString(file, rolled);
        LegacyConfig.snapshot(directory);
        assertEquals(loaded, Files.readString(snapshot));
        LegacyConfig.prepare(directory, installed);
        assertEquals(loaded, Files.readString(file));
        // A newer, edited FE config supersedes older backups, even if the old EU amount * 4
        // matches.
        Files.writeString(file, loaded.replace("Day = 37", "Day = 44"));
        LegacyConfig.snapshot(directory);
        Files.writeString(file, rolled.replace("Day = 37", "Day = 148"));
        LegacyConfig.prepare(directory, installed);
        assertEquals(loaded.replace("Day = 37", "Day = 592"), Files.readString(file));
    }

    @Test
    void ecoleraChecksPriorConversionPerKeyAndDoesNotGuessFromDefaultValues() throws Exception {
        var file = directory.resolve("ecera-common.toml");
        var installed = Map.of("ecera", "4.0.0");
        String old =
                "[solar]\nquantumGeneratorDefaultTier = 3\nadvancedSolarStorage = 128000\nadvancedSolarGenDay = 8\n";
        Files.writeString(file, old);
        LegacyConfig.prepare(directory, installed);
        assertTrue(Files.readString(file).contains("advancedSolarStorage = 512000"));

        Files.writeString(file, old.replace("128000", "512000").replace("Day = 8", "Day = 21"));
        LegacyConfig.prepare(directory, installed);
        assertEquals(
                "[solar]\nadvancedSolarStorage = 512000\nadvancedSolarGenDay = 84\n",
                Files.readString(file));

        String mixed =
                "[solar]\nadvancedSolarGenDay = 32\nquantumGeneratorDefaultTier = 3\n[gas]\nwaterGasOutputFePerTick = 128\n";
        Files.writeString(file, mixed);
        LegacyConfig.prepare(directory, installed);
        assertEquals(
                mixed.replace("quantumGeneratorDefaultTier = 3\n", ""), Files.readString(file));
        Files.writeString(file, mixed + "waterGasOutputEuPerTick = 32\n");
        assertThrows(
                IllegalArgumentException.class, () -> LegacyConfig.prepare(directory, installed));
        assertEquals(mixed + "waterGasOutputEuPerTick = 32\n", Files.readString(file));
    }

    @Test
    void settingsAndDataPacksDoNotScaleTwice() throws Exception {
        Path settings = Path.of("ecera-common.toml");
        byte[] config =
                MigrationData.edit(
                        settings,
                        "[solar]\nadvancedSolarStorage = 32000\nquantumGeneratorDefaultTier = 3\n"
                                .getBytes());
        assertEquals("[solar]\nadvancedSolarStorage = 128000\n", new String(config));
        assertArrayEquals(config, MigrationData.edit(settings, config));
        Path recipe = Path.of("data/example/cvera_profiles/base.json");
        byte[] result = MigrationData.edit(recipe, "{\"eu_per_tick\":16,\"ticks\":300}".getBytes());
        assertTrue(new String(result).contains("\"fe_per_tick\": 64"));
        assertTrue(new String(result).contains("\"ticks\": 300"));
        assertArrayEquals(result, MigrationData.edit(recipe, result));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        MigrationData.edit(
                                recipe, "{\"eu_per_tick\":1,\"fe_per_tick\":2}".getBytes()));
    }

    @Test
    void mintAliasAndArchiveVerification() throws Exception {
        var old =
                """
            {"recipes":[{"energy":42,"durationTicks":80}]}
            """
                        .getBytes();
        assertTrue(
                new String(MigrationData.edit(Path.of("mnera/custom_mint_recipes.json"), old))
                        .contains("\"fe_cost\": 168"));
        Path world = seed("3.2.5", "{}");
        Path zip = Files.createDirectories(world.resolve("datapacks")).resolve("extra.zip");
        try (var out = new java.util.zip.ZipOutputStream(Files.newOutputStream(zip))) {
            out.putNextEntry(new java.util.zip.ZipEntry("data/example/mint_recipes/sample.json"));
            out.write(old);
            out.closeEntry();
        }
        WorldMigration.open(world, () -> CURRENT);
        try (var in = new java.util.zip.ZipInputStream(Files.newInputStream(zip))) {
            assertEquals("data/example/mint_recipes/sample.json", in.getNextEntry().getName());
            String result = new String(in.readAllBytes());
            assertTrue(result.contains("\"fe_cost\": 168"));
            assertTrue(result.contains("\"durationTicks\": 80"));
        }
    }

    @Test
    void rejectForeignLoaderEvenIfItClaimsTheSameGameVersion() throws Exception {
        Path world = seed("3.2.5", "{}");
        var original = read(Files.readAllBytes(world.resolve("level.dat")), 1);
        var row = compound(list(child(original, "fml"), "LoadingModList").get(1));
        row.putString("ModId", "forge");
        Files.write(world.resolve("level.dat"), write(original, 1));
        assertThrows(
                IllegalArgumentException.class, () -> WorldMigration.open(world, () -> CURRENT));
        assertFalse(Files.exists(directory.resolve("mhera-backups")));
    }

    @Test
    void supportsDirectUpgradeToLaterFourPointXReleases() throws Exception {
        var next = Map.of("minecraft", "1.21.1", "neoforge", "21.1.265", "mhera", "4.1.0");
        Path world =
                seed(
                        "3.9.9",
                        "{Inventory:[{id:\"mhera:re_battery\",count:1,components:{\"mhera:eu\":250d}}]}");
        WorldMigration.open(world, () -> next);
        var root = read(Files.readAllBytes(world.resolve("level.dat")), 1);
        assertEquals(
                "4.1.0",
                text(compound(list(child(root, "fml"), "LoadingModList").get(2)), "ModVersion"));
        var configDir = Files.createDirectory(directory.resolve("cfg-410"));
        var file = configDir.resolve("ecera-common.toml");
        Files.writeString(
                file, "[solar]\nadvancedSolarStorage = 32000\nquantumGeneratorDefaultTier = 3\n");
        LegacyConfig.prepare(configDir, Map.of("ecera", "4.1.0"));
        assertEquals("[solar]\nadvancedSolarStorage = 128000\n", Files.readString(file));
    }
}
