package com.machinera.mhera;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.machinera.mhera.content.PowerGrid;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class BuildContractTest {
    private static final Pattern DEPENDENCY_FIELD =
            Pattern.compile(
                    "\\s*(modId|versionRange|type|mandatory)\\s*=\\s*(?:\"([^\"]*)\"|(true|false))\\s*(?:#.*)?");

    @Test
    void everyPlatformShipsTheWearableLayerAndItsGeometry() throws IOException {
        for (var platform : platformJars()) {
            try (var jar = new JarFile(platform.path().toFile())) {
                for (String type :
                        List.of(
                                "MheraArmor3dEvents",
                                "PackRenderLayer",
                                "ArmorVisuals",
                                "VanillaGeoModel")) {
                    assertNotNull(
                            jar.getJarEntry(
                                    "com/machinera/mhera/client/armor3d/" + type + ".class"),
                            platform.target() + " " + type);
                }
                assertEquals(
                        29,
                        jar.stream()
                                .filter(
                                        entry ->
                                                entry.getName().startsWith("assets/mhera/geo/")
                                                        && entry.getName().endsWith(".geo.json"))
                                .count(),
                        platform.target());
                for (var pack :
                        List.of("compressed_gas_jetpack", "high_voltage_electric_jetpack")) {
                    for (var prefix : List.of("", "nano_pack_", "quantum_pack_")) {
                        assertNotNull(
                                jar.getJarEntry("assets/mhera/geo/" + prefix + pack + ".geo.json"));
                    }
                    assertNotNull(
                            jar.getJarEntry("assets/mhera/textures/items/armor/" + pack + ".png"));
                }
                assertNull(jar.getJarEntry("assets/mhera/textures/armor/nano_layer_2.png"));
                assertNull(jar.getJarEntry("assets/qa/armor3d/nano_layer_2.png"));
            }
        }
    }

    @Test
    void packagedCropContractsAndDataAreComplete() throws Exception {
        for (var platform : platformJars()) {
            try (var jar = new JarFile(platform.path().toFile())) {
                String root = "data/mhera/mhera_crops/";
                assertEquals(
                        50L,
                        jar.stream()
                                .filter(
                                        e ->
                                                e.getName().startsWith(root + "species/")
                                                        && e.getName().endsWith(".json"))
                                .count(),
                        platform.target());
                for (String resource :
                        List.of(
                                "traits/growth",
                                "traits/gain",
                                "traits/resistance",
                                "profiles/standard",
                                "frames/crop_stick")) {
                    assertNotNull(
                            jar.getJarEntry(root + resource + ".json"),
                            platform.target() + " " + resource);
                }
                for (String api :
                        List.of(
                                "CropCatalog",
                                "CropEngine",
                                "CropContext",
                                "CropRegistrar",
                                "CropGenome")) {
                    assertBytecodeVersion(
                            jar,
                            "com/machinera/mhera/api/crop/" + api + ".class",
                            61,
                            platform.target());
                }
                for (String bridge : List.of("CropFrameAccess", "CropSeedAccess", "CropAccess")) {
                    assertNotNull(
                            jar.getJarEntry(
                                    "com/machinera/mhera/api/crop/minecraft/" + bridge + ".class"));
                }
                assertFalse(
                        jar.stream()
                                .anyMatch(
                                        e ->
                                                e.getName().startsWith("orchard/")
                                                        || e.getName().startsWith("orchardprobe/")
                                                        || e.getName()
                                                                .startsWith("data/orchard/")));
            }
        }
    }

    @Test
    void jarsContainEntrypointMetadataAndCorrectBytecode() throws Exception {
        for (var platform : platformJars()) {
            try (var jar = new JarFile(platform.path().toFile())) {
                assertBytecodeVersion(
                        jar,
                        "com/machinera/mhera/Machinera.class",
                        platform.bytecodeVersion(),
                        platform.target());
                assertBytecodeVersion(
                        jar,
                        "com/machinera/mhera/energy/graph/EnergyGraph.class",
                        61,
                        platform.target() + " (common)");

                var metadataPath =
                        platform.isForge() ? "META-INF/mods.toml" : "META-INF/neoforge.mods.toml";
                var metadata = jar.getJarEntry(metadataPath);
                assertNotNull(metadata, platform.target() + ": " + metadataPath);
                String text;
                try (var stream = jar.getInputStream(metadata)) {
                    text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                }
                assertTrue(text.contains("modId=\"mhera\""), platform.target());
                assertTrue(
                        text.contains("version=\"" + requiredProperty("mhera.modVersion") + "\""),
                        platform.target());
                assertTrue(text.contains("displayName=\"Machinera (机电纪元)\""), platform.target());
                assertTrue(text.contains("authors=\"Alex9125\""), platform.target());
                if ("26.2".equals(platform.target())) {
                    assertTrue(text.contains("iconFile=\"logo.png\""), platform.target());
                    assertFalse(text.contains("logoFile="), platform.target());
                } else {
                    assertTrue(text.contains("logoFile=\"logo.png\""), platform.target());
                }
                assertTrue(text.contains("logoBlur=false"), platform.target());
                assertNotNull(jar.getJarEntry("logo.png"), platform.target() + ": logo.png");
                assertTrue(
                        text.contains("displayURL=\"https://github.com/spectrum527/Machinera\""),
                        platform.target());
                assertTrue(text.contains("[[dependencies.mhera]]"), platform.target());
                assertFalse(text.contains("modId=\"ic2\""), platform.target());
                assertFalse(text.contains("modId=\"ia2\""), platform.target());
                assertFalse(text.contains("${"), platform.target());

                var dependencies = dependencies(text, platform.target());
                var expectedMcRange =
                        "1.20.1".equals(platform.target())
                                ? "[1.20.1,1.20.2)"
                                : "[" + platform.target() + "]";
                assertDependency(
                        dependencies,
                        "minecraft",
                        expectedMcRange,
                        platform.target(),
                        platform.isForge());
                if (platform.isForge()) {
                    assertTrue(text.contains("modLoader=\"javafml\""), platform.target());
                    var expectedForgeRange =
                            "1.20.1".equals(platform.target())
                                    ? "[47.3.0,)"
                                    : "[" + platform.loaderVersion() + ",44)";
                    assertDependency(
                            dependencies, "forge", expectedForgeRange, platform.target(), true);
                    var manifest = jar.getManifest();
                    assertNotNull(manifest, platform.target() + ": MANIFEST.MF");
                    assertEquals(
                            "mhera.mixins.json",
                            manifest.getMainAttributes().getValue("MixinConfigs"),
                            platform.target() + ": MixinConfigs manifest attribute");
                    assertNotNull(
                            jar.getJarEntry("com/machinera/mhera/config/active-keys.tsv"),
                            platform.target());
                    assertNotNull(
                            jar.getJarEntry("assets/mhera/status/client.json"), platform.target());
                    for (String type :
                            Set.of(
                                    "energy/graph/EnergyGraph",
                                    "content/PowerGrid",
                                    "machine/BlockEntityBase",
                                    "machine/FuelGenerator",
                                    "machine/ForgeMachineBlockEntity",
                                    "machine/FuelGeneratorBlockEntity")) {
                        assertNotNull(
                                jar.getJarEntry("com/machinera/mhera/" + type + ".class"),
                                platform.target() + ": " + type);
                    }
                } else {
                    assertDependency(
                            dependencies,
                            "neoforge",
                            "[" + platform.loaderVersion() + ",)",
                            platform.target(),
                            false);
                }

                var mixins = jar.getJarEntry("mhera.mixins.json");
                assertNotNull(mixins, platform.target() + ": mhera.mixins.json");
                try (var stream = jar.getInputStream(mixins)) {
                    var mixinText = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                    assertTrue(
                            mixinText.contains("\"minVersion\""),
                            platform.target() + ": mhera.mixins.json must declare minVersion");
                    for (String name :
                            List.of("ServerWorldAccessMixin", "ClientWorldAccessMixin")) {
                        assertTrue(mixinText.contains("\"" + name + "\""));
                        assertNotNull(
                                jar.getJarEntry("com/machinera/mhera/mixin/" + name + ".class"));
                    }
                    for (String name :
                            List.of(
                                    "WorldMigration",
                                    "WorldTransaction",
                                    "LegacyRecords",
                                    "MigrationHost",
                                    "AnvilMigration",
                                    "LegacyConfig")) {
                        assertNotNull(
                                jar.getJarEntry(
                                        "com/machinera/mhera/migration/" + name + ".class"));
                    }
                }
                String recipeDir =
                        platform.isForge() ? "data/mhera/recipes/" : "data/mhera/recipe/";
                assertNull(
                        jar.getJarEntry(
                                recipeDir + "industry/shaped/heat_exchanger_from_gold.json"),
                        platform.target() + ": conflicting heat_exchanger_from_gold recipe");
                assertNotNull(
                        jar.getJarEntry(
                                recipeDir + "industry/shaped/component_heat_exchanger.json"),
                        platform.target() + ": component_heat_exchanger recipe");
                assertNotNull(jar.getJarEntry("LICENSE"));
                assertNotNull(jar.getJarEntry("COPYING"));
                assertNotNull(jar.getJarEntry("LICENSE-ASSETS"));
                for (var language : List.of("en_us", "zh_cn")) {
                    var translation = jar.getJarEntry("assets/mhera/lang/" + language + ".json");
                    assertNotNull(translation, platform.target() + ": " + language);
                    try (var stream = jar.getInputStream(translation)) {
                        var locale = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                        assertStorageNames(locale, language);
                        String brandName = language.equals("zh_cn") ? "机电纪元" : "Machinera";
                        assertTrue(
                                locale.contains("\"itemGroup.mhera\": \"" + brandName + "\""),
                                platform.target() + ": " + language);
                        String accessName = language.equals("zh_cn") ? "六面权限" : "Side access";
                        assertTrue(
                                locale.contains(
                                        "\"gui.mhera.access.button\": \"" + accessName + "\""),
                                language);
                    }
                }
                var notice = jar.getJarEntry("NOTICE.md");
                assertNotNull(notice);
                try (var stream = jar.getInputStream(notice)) {
                    assertArrayEquals(
                            Files.readAllBytes(Path.of(requiredProperty("mhera.notice"))),
                            stream.readAllBytes(),
                            platform.target());
                }
            }
        }
    }

    private static void assertStorageNames(String locale, String language) {
        boolean chinese = language.equals("zh_cn");
        var tiers =
                chinese
                        ? List.of("低压", "中压", "高压", "超高压", "特高压")
                        : List.of("LV", "MV", "HV", "EV", "UHV");
        for (String id : List.of("batbox", "cesu", "mfe", "mfsu", "uhv_storage")) {
            String tier = tiers.get(PowerGrid.storage(id).tier() - 1);
            String unit = tier + (chinese ? "储电箱" : " Storage Unit");
            String pad = tier + (chinese ? "充电座" : " Charge Pad");
            for (String prefix : List.of("block.mhera.", "item.mhera.")) {
                String key = prefix + id;
                assertTrue(
                        locale.contains("\"%s\": \"%s\"".formatted(key, unit)),
                        language + " " + key);
                assertTrue(
                        locale.contains("\"%s_chargepad\": \"%s\"".formatted(key, pad)),
                        language + " " + key + "_chargepad");
            }
        }
        assertFalse(locale.contains("classic_mfe") || locale.contains("classic_mfsu"), language);
    }

    @Test
    void retiredAdapterRecipesAndPortsAreAbsentButMigrationArticlesRemain() throws IOException {
        for (var platform : platformJars()) {
            try (var jar = new JarFile(platform.path().toFile())) {
                String assets = "assets/mhera/";
                String recipes = platform.isForge() ? "data/mhera/recipes/" : "data/mhera/recipe/";
                String drops =
                        platform.isForge()
                                ? "data/mhera/loot_tables/blocks/"
                                : "data/mhera/loot_table/blocks/";
                assertNull(jar.getJarEntry("com/machinera/mhera/industrial/AdapterPort.class"));
                assertNotNull(jar.getJarEntry("com/machinera/mhera/power/NativeEnergy.class"));
                for (String id : com.machinera.mhera.industrial.LegacyAdapters.ENERGY_ADAPTERS) {
                    for (String path :
                            List.of(
                                    recipes,
                                    drops,
                                    assets + "blockstates/",
                                    assets + "models/item/",
                                    assets + "models/block/",
                                    assets + "items/"))
                        assertNull(
                                jar.getJarEntry(path + id + ".json"),
                                platform.target() + " " + path + id);
                    for (String lang : List.of("en_us", "zh_cn"))
                        assertNotNull(
                                jar.getJarEntry(
                                        assets + "era_wiki/entries/" + lang + "/" + id + ".json"));
                    for (String suffix :
                            List.of("front", "front_active", "side", "side_active", "top")) {
                        String texture =
                                assets
                                        + "textures/blocks/wiring/adapter/"
                                        + id
                                        + "_"
                                        + suffix
                                        + ".png";
                        var entry = jar.getJarEntry(texture);
                        assertNotNull(entry, texture);
                        try (var stream = jar.getInputStream(entry)) {
                            var image = ImageIO.read(stream);
                            assertEquals(16, image.getWidth());
                            assertEquals(16, image.getHeight());
                        }
                    }
                }
            }
        }
    }

    @Test
    void sideAccessControlsArePackagedForEveryLoader() throws IOException {
        for (var platform : platformJars()) {
            try (var jar = new JarFile(platform.path().toFile())) {
                var entry = jar.getJarEntry("assets/mhera/textures/gui/side_access.png");
                assertNotNull(entry, platform.target());
                try (var stream = jar.getInputStream(entry)) {
                    var atlas = ImageIO.read(stream);
                    assertEquals(256, atlas.getWidth());
                    assertEquals(128, atlas.getHeight());
                    for (int col = 0; col < 4; col++) {
                        int x = col * 44 + 4;
                        assertNotEquals(
                                atlas.getRGB(x, 10), atlas.getRGB(x, 50), "Lit mode " + col);
                    }
                }
            }
        }
    }

    @Test
    void packagedMachinesAnimateOnlyTheirWorkingSurfaces() throws IOException {
        var rows = Files.readAllLines(Path.of(requiredProperty("mhera.machineSurfaces")));
        var directions = rows.getFirst().split("\t");
        for (var target : platformJars()) {
            try (var jar = new JarFile(target.path().toFile())) {
                var checked = new HashSet<String>();
                var idle = new HashMap<String, String[]>();
                var fronts = new HashSet<String>();
                for (var line : rows.subList(1, rows.size())) {
                    var row = line.split("\t");
                    var id = row[0];
                    if (row[1].equals("off")) {
                        idle.put(id, row);
                        continue;
                    }
                    // Legacy adapters are absent in 4.x. Transformer 'active' selects a direction.
                    if (id.endsWith("_energy_adapter") || id.endsWith("_transformer")) continue;
                    String label = target.target() + " " + id;
                    var off = idle.get(id);
                    assertNotNull(off, label);
                    assertFalse(row[4].equals(off[4]), label + " front has no working state");
                    assertTrue(fronts.add(off[4]), label + " reuses another machine's face");
                    var state = resourceText(jar, "blockstates/" + id + ".json");
                    assertTrue(state.contains("\"mhera:block/" + id + "_active\""), label);
                    for (var variant : List.of(off, row)) {
                        String suffix = variant == off ? "" : "_active";
                        String model = resourceText(jar, "models/block/" + id + suffix + ".json");
                        for (int i = 2; i < directions.length; i++) {
                            String sprite = variant[i];
                            assertTrue(
                                    model.contains(
                                            "\"" + directions[i] + "\": \"mhera:" + sprite + "\""),
                                    label + " " + directions[i]);
                            String path = "textures/" + sprite + ".png";
                            boolean animated = !sprite.equals(off[i]);
                            assertEquals(
                                    animated,
                                    jar.getJarEntry("assets/mhera/" + path + ".mcmeta") != null,
                                    label + " " + path);
                            if (checked.add(path)) checkMachineSprite(jar, path, animated);
                        }
                    }
                }
                assertTrue(fronts.size() >= 80, target.target());
            }
        }
    }

    private static void checkMachineSprite(JarFile jar, String path, boolean animated)
            throws IOException {
        var entry = jar.getJarEntry("assets/mhera/" + path);
        assertNotNull(entry, path);
        try (var input = jar.getInputStream(entry)) {
            var image = ImageIO.read(input);
            assertNotNull(image, path);
            assertEquals(16, image.getWidth(), path);
            assertEquals(animated ? 128 : 16, image.getHeight(), path);
            if (!animated) return;
            assertTrue(
                    resourceText(jar, path + ".mcmeta")
                            .matches("(?s).*\\\"frametime\\\"\\s*:\\s*[1-9][0-9]*.*"),
                    path);
            var frames = new HashSet<Integer>();
            for (int y = 0; y < image.getHeight(); y += 16) {
                var pixels = image.getRGB(0, y, 16, 16, null, 0, 16);
                assertTrue(
                        frames.add(java.util.Arrays.hashCode(pixels)),
                        path + " duplicate frame at " + y);
            }
        }
    }

    private static String resourceText(JarFile jar, String path) throws IOException {
        var entry = jar.getJarEntry("assets/mhera/" + path);
        assertNotNull(entry, path);
        try (var input = jar.getInputStream(entry)) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void sideAccessGearHasATransparentOutlineAndCenter() throws IOException {
        for (var platform : platformJars()) {
            try (var jar = new JarFile(platform.path().toFile())) {
                var entry = jar.getJarEntry("assets/mhera/textures/gui/icons/side_access_gear.png");
                assertNotNull(entry);
                try (var stream = jar.getInputStream(entry)) {
                    var icon = ImageIO.read(stream);
                    assertNotNull(icon);
                    assertEquals(16, icon.getWidth());
                    assertEquals(16, icon.getHeight());
                    assertTrue(icon.getColorModel().hasAlpha());
                    assertEquals(0, icon.getRGB(0, 0) >>> 24, "transparent margin");
                    assertEquals(0, icon.getRGB(8, 8) >>> 24, "open center");
                    assertTrue((icon.getRGB(8, 2) >>> 24) > 0, "visible upper tooth");
                }
            }
        }
    }

    @Test
    void productionJarsExcludeFixturesAndOldResources() throws Exception {
        var compiledTests = compiledTestEntries();
        for (var platform : platformJars()) {
            try (var jar = new JarFile(platform.path().toFile())) {
                var unexpectedEntries =
                        jar.stream()
                                .map(JarEntry::getName)
                                .filter(
                                        name ->
                                                name.startsWith("com/machinera/mhera/gametest/")
                                                        || name.startsWith(
                                                                "com/machinera/mhera/forge/qa/")
                                                        || name.startsWith("data/mhera_qa/")
                                                        || name.startsWith("assets/mhera_qa/")
                                                        || name.startsWith("data/mhera_gametest/")
                                                        || name.startsWith("data/ia2_gametest/")
                                                        || name.startsWith("assets/ic2/")
                                                        || name.startsWith("data/ic2/")
                                                        || name.startsWith("assets/ia2/")
                                                        || name.startsWith("assets/brand/")
                                                        || name.startsWith("data/ia2/")
                                                        || compiledTests.contains(name)
                                                        || name.startsWith("org/junit/")
                                                        || name.startsWith("org/opentest4j/")
                                                        || name.endsWith(".csv")
                                                        || name.startsWith("org/apiguardian/")
                                                        || (platform.isForge()
                                                                && (name.startsWith(
                                                                                "assets/mhera/equipment/")
                                                                        || name.startsWith(
                                                                                "assets/mhera/textures/entity/equipment/"))))
                                .toList();
                assertTrue(
                        unexpectedEntries.isEmpty(),
                        () ->
                                platform.path()
                                        + " contains unexpected entries: "
                                        + unexpectedEntries);
                var metadataPath =
                        platform.isForge() ? "META-INF/mods.toml" : "META-INF/neoforge.mods.toml";
                var metadata = jar.getJarEntry(metadataPath);
                assertNotNull(metadata);
                try (var stream = jar.getInputStream(metadata)) {
                    var content = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                    assertFalse(
                            content.contains(platform.isForge() ? "mhera_qa" : "mhera_gametest"),
                            platform.path().toString());
                }
            }
        }
    }

    @Test
    void softLinkApiMethodsExistInAllFourTargetJars() throws Exception {
        for (var platform : platformJars()) {
            try (var jar = new JarFile(platform.path().toFile())) {
                var euItemsMethods =
                        readClassMethods(jar, "com/machinera/mhera/power/EuItems.class");
                assertTrue(
                        euItemsMethods.contains(
                                "registerAdapter(Lnet/minecraft/world/item/Item;Lcom/machinera/mhera/power/EuItem;)V"),
                        platform.target() + ": missing EuItems.registerAdapter");
                assertTrue(
                        euItemsMethods.contains(
                                "unregisterAdapter(Lnet/minecraft/world/item/Item;)V"),
                        platform.target() + ": missing EuItems.unregisterAdapter");
                assertTrue(
                        euItemsMethods.contains(
                                "resolve(Lnet/minecraft/world/item/ItemStack;)Lcom/machinera/mhera/power/EuItem;"),
                        platform.target() + ": missing EuItems.resolve");

                var workshopMethods =
                        readClassMethods(
                                jar, "com/machinera/mhera/industrial/WorkshopRecipeRegistry.class");
                assertTrue(
                        workshopMethods.contains("invalidateCache()V"),
                        platform.target() + ": missing WorkshopRecipeRegistry.invalidateCache");

                var powerMethods =
                        readClassMethods(jar, "com/machinera/mhera/industrial/PowerPlatform.class");
                assertTrue(
                        powerMethods.contains("reactorUse(Lnet/minecraft/world/item/ItemStack;)I"),
                        platform.target() + ": missing PowerPlatform.reactorUse(ItemStack)");
            }
        }
    }

    private static Set<String> readClassMethods(JarFile jar, String classEntry) throws IOException {
        var entry = jar.getJarEntry(classEntry);
        assertNotNull(entry, "Missing class entry: " + classEntry);
        byte[] raw;
        try (var stream = jar.getInputStream(entry)) {
            raw = stream.readAllBytes();
        }
        try (var in = new DataInputStream(new ByteArrayInputStream(raw))) {
            assertEquals(0xCAFEBABE, in.readInt(), classEntry);
            in.readUnsignedShort(); // minor
            in.readUnsignedShort(); // major
            int cpCount = in.readUnsignedShort();
            String[] utf8 = new String[cpCount];
            for (int i = 1; i < cpCount; i++) {
                int tag = in.readUnsignedByte();
                switch (tag) {
                    case 1 -> utf8[i] = in.readUTF();
                    case 3, 4, 9, 10, 11, 12, 17, 18 -> in.skipBytes(4);
                    case 5, 6 -> {
                        in.skipBytes(8);
                        i++; // long/double occupy 2 slots
                    }
                    case 7, 8, 16, 19, 20 -> in.skipBytes(2);
                    case 15 -> in.skipBytes(3);
                    default -> throw new IOException("Unsupported constant pool tag " + tag);
                }
            }
            in.skipBytes(6); // access_flags, this_class, super_class
            int interfacesCount = in.readUnsignedShort();
            in.skipBytes(interfacesCount * 2);
            int fieldsCount = in.readUnsignedShort();
            for (int i = 0; i < fieldsCount; i++) {
                in.skipBytes(6); // access, name, descriptor
                int attrs = in.readUnsignedShort();
                for (int a = 0; a < attrs; a++) {
                    in.skipBytes(2);
                    in.skipBytes(in.readInt());
                }
            }
            int methodsCount = in.readUnsignedShort();
            var methods = new HashSet<String>();
            for (int i = 0; i < methodsCount; i++) {
                int access = in.readUnsignedShort();
                int nameIndex = in.readUnsignedShort();
                int descIndex = in.readUnsignedShort();
                int attrs = in.readUnsignedShort();
                for (int a = 0; a < attrs; a++) {
                    in.skipBytes(2);
                    in.skipBytes(in.readInt());
                }
                if ((access & 0x0001) != 0 && (access & 0x0008) != 0) { // public static
                    methods.add(utf8[nameIndex] + utf8[descIndex]);
                }
            }
            return methods;
        }
    }

    private static void assertBytecodeVersion(
            JarFile jar, String classEntry, int expectedMajor, String label) throws IOException {
        var entry = jar.getJarEntry(classEntry);
        assertNotNull(entry, label + ": " + classEntry);
        try (var bytes = new DataInputStream(jar.getInputStream(entry))) {
            assertEquals(0xCAFEBABE, bytes.readInt(), label);
            bytes.readUnsignedShort();
            assertEquals(expectedMajor, bytes.readUnsignedShort(), label + ": " + classEntry);
        }
    }

    private static List<PlatformJar> platformJars() {
        var names = List.of(requiredProperty("mhera.targets").split(",", -1));
        assertEquals(names.size(), new HashSet<>(names).size(), "Duplicate test targets");
        return names.stream()
                .map(
                        name -> {
                            var bytecodeVersion =
                                    switch (name) {
                                        case "1.19.2", "1.20.1" -> 61;
                                        case "1.21.1" -> 65;
                                        case "26.1.2", "26.2" -> 69;
                                        default ->
                                                throw new AssertionError(
                                                        "Unexpected target: " + name);
                                    };
                            var prefix = "mhera.target." + name + ".";
                            var loader = System.getProperty(prefix + "loader", "neoforge");
                            var loaderVersion = System.getProperty(prefix + "loaderVersion");
                            if (loaderVersion == null || loaderVersion.isBlank()) {
                                loaderVersion = requiredProperty(prefix + "neoForgeVersion");
                            }
                            return new PlatformJar(
                                    name,
                                    loader,
                                    Path.of(requiredProperty(prefix + "jar")),
                                    loaderVersion,
                                    bytecodeVersion);
                        })
                .toList();
    }

    private static String requiredProperty(String key) {
        var value = System.getProperty(key);
        assertNotNull(value, "Gradle did not provide " + key);
        assertFalse(value.isBlank(), "Gradle provided an empty " + key);
        return value;
    }

    private static List<Map<String, String>> dependencies(String text, String target) {
        var result = new ArrayList<Map<String, String>>();
        Map<String, String> current = null;
        for (var line : text.split("\\R")) {
            var trimmed = line.strip();
            if (trimmed.startsWith("[")) {
                if (current != null) {
                    result.add(current);
                }
                current = trimmed.equals("[[dependencies.mhera]]") ? new HashMap<>() : null;
            } else if (current != null) {
                var field = DEPENDENCY_FIELD.matcher(line);
                if (field.matches()) {
                    var value = field.group(2) != null ? field.group(2) : field.group(3);
                    assertNull(
                            current.put(field.group(1), value),
                            target + ": duplicate dependency field");
                }
            }
        }
        if (current != null) {
            result.add(current);
        }
        assertTrue(result.stream().allMatch(entry -> entry.containsKey("modId")), target);
        return result;
    }

    private static void assertDependency(
            List<Map<String, String>> dependencies,
            String modId,
            String expectedRange,
            String target,
            boolean forge) {
        var matches =
                dependencies.stream().filter(entry -> modId.equals(entry.get("modId"))).toList();
        assertEquals(1, matches.size(), target + ": expected exactly one " + modId + " dependency");
        var matched = matches.get(0);
        if (forge) {
            assertEquals("true", matched.get("mandatory"), target + ": " + modId);
        } else {
            assertEquals("required", matched.get("type"), target + ": " + modId);
        }
        assertEquals(expectedRange, matched.get("versionRange"), target + ": " + modId);
    }

    private record PlatformJar(
            String target, String loader, Path path, String loaderVersion, int bytecodeVersion) {
        boolean isForge() {
            return "forge".equals(loader);
        }
    }

    private static Set<String> compiledTestEntries() throws IOException {
        var classDirectories = System.getProperty("mhera.testClassesDirs");
        assertNotNull(classDirectories, "Gradle did not provide the JUnit class directories");
        var entries = new HashSet<String>();
        for (String directory : classDirectories.split(File.pathSeparator)) {
            var root = Path.of(directory);
            if (!Files.isDirectory(root)) {
                continue;
            }
            try (var paths = Files.walk(root)) {
                paths.filter(Files::isRegularFile)
                        .filter(path -> path.getFileName().toString().endsWith(".class"))
                        .map(root::relativize)
                        .map(path -> path.toString().replace(File.separatorChar, '/'))
                        .forEach(entries::add);
            }
        }
        assertFalse(
                entries.isEmpty(), "No compiled JUnit classes were available for isolation checks");
        return entries;
    }
}
