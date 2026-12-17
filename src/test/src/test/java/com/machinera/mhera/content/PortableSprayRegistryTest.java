package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.content.PortableSprayRegistry.ChemicalSprayAgent;
import com.machinera.mhera.content.PortableSprayRegistry.FlammableSprayFuel;
import com.machinera.mhera.content.PortableSprayRegistry.SprayEffectMode;
import com.machinera.mhera.content.PortableSprayRegistry.SprayMedium;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link PortableSprayRegistry}: built-in flamethrower fuels, chemical sprayer
 * agents, caustic alkali leather/fur armor corrosion rules, cross-loader tag aliases, addon
 * override precedence, validation, and test isolation.
 */
class PortableSprayRegistryTest {
    @AfterEach
    void cleanupAddonRegistrations() {
        PortableSprayRegistry.clearAddonsForTest();
    }

    @Test
    void builtinFlammableFuelsMatchExactIdsAndCrossLoaderTags() {
        assertEquals(4000, PortableSprayRegistry.DEFAULT_CAPACITY_MB);

        var all = PortableSprayRegistry.allFlammableFuels();
        assertEquals(5, all.size(), "Expected exactly 5 built-in flammable spray fuels");

        var expectedExact =
                List.of(
                        "mhera:hydrogen",
                        "mhera:biogas",
                        "ecera:natural_gas",
                        "ecera:water_gas",
                        "mhera:creosote");
        for (String fluidId : expectedExact) {
            var fuel = PortableSprayRegistry.findFlammableFuel(fluidId, tag -> false);
            assertNotNull(fuel, "Missing exact built-in fuel for " + fluidId);
            assertEquals(fluidId, fuel.fluidIdOrTag());
            assertFalse(fuel.isTag());
            assertTrue(PortableSprayRegistry.isFlammableFuel(fluidId, tag -> false));
            assertTrue(fuel.mbPerTick() > 0);
            assertTrue(fuel.range() > 0.0);
            assertTrue(fuel.fireDamage() > 0.0f);
            assertTrue(fuel.igniteSeconds() > 0);

            String path = fluidId.substring(fluidId.indexOf(':') + 1);
            var byCommonTag =
                    PortableSprayRegistry.findFlammableFuel(
                            "othermod:" + path, ("c:" + path)::equals);
            assertEquals(fuel, byCommonTag, "Expected #c:" + path + " fallback match");
            var byForgeTag =
                    PortableSprayRegistry.findFlammableFuel(
                            "othermod:" + path, ("forge:" + path)::equals);
            assertEquals(fuel, byForgeTag, "Expected #forge:" + path + " fallback match");
        }

        // Non-flammable and blank/null queries return null / false.
        assertNull(PortableSprayRegistry.findFlammableFuel("minecraft:water", tag -> false));
        assertNull(PortableSprayRegistry.findFlammableFuel("mhera:chlorine", tag -> false));
        assertNull(PortableSprayRegistry.findFlammableFuel("", tag -> true));
        assertNull(PortableSprayRegistry.findFlammableFuel(null, tag -> true));
        assertFalse(PortableSprayRegistry.isFlammableFuel("minecraft:water", null));
    }

    @Test
    void builtinChemicalAgentsExposeExactCombatProfilesAndCrossLoaderTags() {
        var all = PortableSprayRegistry.allChemicalAgents();
        assertEquals(3, all.size(), "Expected exactly 3 built-in chemical spray agents");

        var acid = PortableSprayRegistry.findChemicalAgent("mhera:sulfuric_acid", tag -> false);
        assertNotNull(acid);
        assertEquals(400, PortableSprayRegistry.DEFAULT_CAPACITY_MB / acid.mbPerTick());
        assertEquals(12, acid.armorCorrosionDurability());
        assertEquals(3f, acid.physicalDamage());
        assertEquals(3f, acid.magicDamage());
        assertEquals(0f, acid.suitDamageMultiplier());
        assertTrue(PortableSprayRegistry.isAcidCorrodibleArmor("minecraft:iron_chestplate"));
        assertTrue(PortableSprayRegistry.isAcidCorrodibleArmor("mhera:bronze_boots"));
        assertFalse(PortableSprayRegistry.isAcidCorrodibleArmor("minecraft:leather_leggings"));
        assertFalse(PortableSprayRegistry.isAcidCorrodibleArmor("mhera:hazmat_helmet"));
        // Chlorine: buffed 7.5 magic damage, GAS phase, Poison/Weakness fallback, 0x suit
        // multiplier (full immunity), zero armor corrosion.
        var chlorine = PortableSprayRegistry.findChemicalAgent("mhera:chlorine", tag -> false);
        assertNotNull(chlorine);
        assertEquals("mhera:chemical_chlorine", chlorine.id());
        assertEquals(SprayEffectMode.POISON_OR_WEAKNESS, chlorine.effectMode());
        assertEquals(SprayMedium.GAS, chlorine.medium());
        assertEquals(0.0f, chlorine.suitDamageMultiplier(), 1e-6f);
        assertEquals(0.0f, chlorine.physicalDamage(), 1e-6f);
        assertEquals(7.5f, chlorine.magicDamage(), 1e-6f);
        assertTrue(chlorine.cloudDurationTicks() > 0);
        assertTrue(chlorine.cloudRadius() > 0.0);
        assertTrue(chlorine.effectDurationTicks() > 0);
        assertEquals(0, chlorine.armorCorrosionDurability());

        // Sodium hydroxide: buffed 4.5 physical + 4.5 magic damage, LIQUID phase, Blindness, 0.25x
        // suit reduction, 20 durability armor corrosion per hit pulse.
        var naoh = PortableSprayRegistry.findChemicalAgent("mhera:sodium_hydroxide", tag -> false);
        assertNotNull(naoh);
        assertEquals("mhera:chemical_sodium_hydroxide", naoh.id());
        assertEquals(SprayEffectMode.BLINDNESS, naoh.effectMode());
        assertEquals(naoh.effectMode(), acid.effectMode());
        assertEquals(60, acid.effectDurationTicks());
        assertEquals(naoh.effectDurationTicks(), acid.effectDurationTicks());
        assertEquals(0, acid.effectAmplifier());
        assertEquals(naoh.effectAmplifier(), acid.effectAmplifier());
        assertTrue(
                acid.physicalDamage() < naoh.physicalDamage()
                        && acid.magicDamage() < naoh.magicDamage());
        assertEquals(SprayMedium.LIQUID, naoh.medium());
        assertEquals(0.25f, naoh.suitDamageMultiplier(), 1e-6f);
        assertEquals(4.5f, naoh.physicalDamage(), 1e-6f);
        assertEquals(4.5f, naoh.magicDamage(), 1e-6f);
        assertTrue(naoh.cloudDurationTicks() > 0);
        assertTrue(naoh.cloudRadius() > 0.0);
        assertTrue(naoh.effectDurationTicks() > 0);
        assertEquals(
                PortableSprayRegistry.DEFAULT_ALKALI_ARMOR_CORROSION,
                naoh.armorCorrosionDurability());
        assertEquals(20, naoh.armorCorrosionDurability());

        // Cross-loader #c: and #forge: tag fallbacks for both agents.
        assertEquals(
                chlorine,
                PortableSprayRegistry.findChemicalAgent("othermod:chlorine", "c:chlorine"::equals));
        assertEquals(
                chlorine,
                PortableSprayRegistry.findChemicalAgent(
                        "othermod:chlorine", "forge:chlorine"::equals));
        assertEquals(
                naoh,
                PortableSprayRegistry.findChemicalAgent(
                        "othermod:caustic_soda", "c:sodium_hydroxide"::equals));
        assertEquals(
                naoh,
                PortableSprayRegistry.findChemicalAgent(
                        "othermod:caustic_soda", "forge:sodium_hydroxide"::equals));

        // Non-chemical and blank/null queries return null / false.
        assertNull(PortableSprayRegistry.findChemicalAgent("mhera:hydrogen", tag -> false));
        assertNull(PortableSprayRegistry.findChemicalAgent("minecraft:water", tag -> false));
        assertNull(PortableSprayRegistry.findChemicalAgent("", tag -> true));
        assertNull(PortableSprayRegistry.findChemicalAgent(null, tag -> true));
        assertFalse(PortableSprayRegistry.isChemicalAgent("mhera:hydrogen", null));
    }

    @Test
    void sulfuricAcidTargetsMetalEquipmentButCannotWearGoldThroughAnAddonTag() {
        for (var material :
                List.of(
                        "minecraft:iron",
                        "minecraft:chainmail",
                        "minecraft:copper",
                        "mhera:bronze",
                        "twilightforest:ironwood",
                        "twilightforest:steeleaf",
                        "twilightforest:fiery",
                        "twilightforest:knightmetal",
                        "aether:valkyrie",
                        "aether:gravitite",
                        "cataclysm:ignitium",
                        "cataclysm:cursium",
                        "iceandfire:dragonsteel_fire",
                        "iceandfire:dragonsteel_ice",
                        "iceandfire:dragonsteel_lightning",
                        "iceandfire:armor_silver_metal",
                        "iceandfire:armor_copper_metal",
                        "mekanismtools:osmium",
                        "mekanismtools:bronze",
                        "mekanismtools:steel",
                        "mekanismtools:refined_glowstone",
                        "mekanismtools:refined_obsidian")) {
            for (var piece : List.of("helmet", "chestplate", "leggings", "boots")) {
                String id = material + "_" + piece;
                assertTrue(PortableSprayRegistry.isAcidCorrodibleArmor(id), id);
                assertFalse(PortableSprayRegistry.isAlkaliCorrodibleArmor(id, tag -> false), id);
            }
        }
        for (String id :
                List.of(
                        "twilightforest:phantom_helmet",
                        "twilightforest:phantom_chestplate",
                        "cataclysm:ignitium_elytra_chestplate",
                        "cataclysm:bone_reptile_helmet",
                        "cataclysm:bone_reptile_chestplate",
                        "cataclysm:monstrous_helm",
                        "aether:sentry_boots",
                        "aether:iron_gloves",
                        "aether:chainmail_gloves",
                        "aether:gravitite_gloves",
                        "aether:valkyrie_gloves",
                        "mekanism:free_runners_armored",
                        "mekanism:jetpack_armored",
                        "mekanism:mekasuit_helmet",
                        "mekanism:mekasuit_bodyarmor",
                        "mekanism:mekasuit_pants",
                        "mekanism:mekasuit_boots")) {
            assertTrue(PortableSprayRegistry.isAcidCorrodibleArmor(id), id);
        }
        for (var piece : List.of("helmet", "chestplate", "leggings", "boots", "horse_armor")) {
            assertFalse(
                    PortableSprayRegistry.isAcidCorrodibleArmor(
                            "minecraft:golden_" + piece, tag -> true));
        }
        for (String id :
                List.of(
                        "minecraft:diamond_helmet",
                        "minecraft:leather_boots",
                        "twilightforest:yeti_helmet",
                        "aether:zanite_helmet",
                        "aether:obsidian_chestplate",
                        "iceandfire:armor_silver_helmet",
                        "iceandfire:armor_copper_helmet",
                        "iceandfire:dragonsteel_fire_sword",
                        "mekanismtools:lapis_lazuli_chestplate",
                        "other:steel_chestplate",
                        "mekanism:hazmat_boots")) {
            assertFalse(PortableSprayRegistry.isAcidCorrodibleArmor(id), id);
        }
        assertTrue(
                PortableSprayRegistry.isAcidCorrodibleArmor(
                        "other:custom_mail", "mhera:acid_corrodible_armor"::equals));
        assertFalse(PortableSprayRegistry.isAcidCorrodibleArmor("aether:golden_gloves", t -> true));
        assertFalse(PortableSprayRegistry.isAcidCorrodibleArmor("aether:diamond_gloves"));
        assertFalse(PortableSprayRegistry.isAcidCorrodibleArmor(null, t -> true));
    }

    @Test
    void addonRegistrationFollowsExactBeforeTagAndAddonBeforeBuiltinPrecedence() {
        // 1. Flammable fuel 4-tier precedence:
        //    addon exact ID > builtin exact ID > addon #tag > builtin #tag
        var addonHydrogenTag =
                new FlammableSprayFuel(
                        "addon:hydrogen_tag", "#c:hydrogen", 8, 9.0, 26.0, 7.5f, 7, 0xA0E0FF);
        PortableSprayRegistry.registerFlammableFuel(addonHydrogenTag);
        assertTrue(addonHydrogenTag.isTag());

        // Builtin exact ID beats addon #tag when fluidId matches builtin exact ID.
        var exactBuiltin =
                PortableSprayRegistry.findFlammableFuel("mhera:hydrogen", "c:hydrogen"::equals);
        assertNotNull(exactBuiltin);
        assertEquals("mhera:flammable_hydrogen", exactBuiltin.id());

        // Third-party fluid matching tag picks addon #tag over builtin #tag fallback (both c: and
        // forge:).
        assertEquals(
                addonHydrogenTag,
                PortableSprayRegistry.findFlammableFuel("othermod:hydrogen", "c:hydrogen"::equals));
        assertEquals(
                addonHydrogenTag,
                PortableSprayRegistry.findFlammableFuel(
                        "othermod:hydrogen", "forge:hydrogen"::equals));

        // Addon exact ID beats builtin exact ID.
        var addonHydrogenExact =
                new FlammableSprayFuel(
                        "addon:hydrogen_exact", "mhera:hydrogen", 6, 10.0, 28.0, 9.0f, 8, 0xFFFFFF);
        PortableSprayRegistry.registerFlammableFuel(addonHydrogenExact);
        assertEquals(
                addonHydrogenExact,
                PortableSprayRegistry.findFlammableFuel("mhera:hydrogen", "c:hydrogen"::equals));
        assertEquals(7, PortableSprayRegistry.allFlammableFuels().size());

        // 2. Chemical agent 4-tier precedence:
        //    addon exact ID > builtin exact ID > addon #tag > builtin #tag
        var addonChlorineTag =
                new ChemicalSprayAgent(
                        "addon:chlorine_tag",
                        "#forge:chlorine",
                        8,
                        9.0,
                        30.0,
                        1.0f,
                        7.0f,
                        80,
                        3.5,
                        0xC0FF40,
                        SprayEffectMode.POISON_OR_WEAKNESS,
                        160,
                        2,
                        0.1f);
        PortableSprayRegistry.registerChemicalAgent(addonChlorineTag);
        assertTrue(addonChlorineTag.isTag());

        // Builtin exact ID beats addon #tag.
        var builtinChlorine =
                PortableSprayRegistry.findChemicalAgent("mhera:chlorine", "forge:chlorine"::equals);
        assertNotNull(builtinChlorine);
        assertEquals("mhera:chemical_chlorine", builtinChlorine.id());

        // Third-party fluid matching tag picks addon #tag over builtin #tag fallback (c: or
        // forge:).
        assertEquals(
                addonChlorineTag,
                PortableSprayRegistry.findChemicalAgent("othermod:gas", "c:chlorine"::equals));
        assertEquals(
                addonChlorineTag,
                PortableSprayRegistry.findChemicalAgent("othermod:gas", "forge:chlorine"::equals));

        // Addon exact ID beats builtin exact ID.
        var addonChlorineExact =
                new ChemicalSprayAgent(
                        "addon:chlorine_exact",
                        "mhera:chlorine",
                        5,
                        10.0,
                        32.0,
                        2.0f,
                        8.0f,
                        100,
                        4.0,
                        0x80FF00,
                        SprayEffectMode.NONE,
                        0,
                        0,
                        0.5f);
        PortableSprayRegistry.registerChemicalAgent(addonChlorineExact);
        assertEquals(
                addonChlorineExact,
                PortableSprayRegistry.findChemicalAgent("mhera:chlorine", "c:chlorine"::equals));
        assertEquals(5, PortableSprayRegistry.allChemicalAgents().size());

        // clearAddonsForTest() restores clean built-in state.
        PortableSprayRegistry.clearAddonsForTest();
        assertEquals(5, PortableSprayRegistry.allFlammableFuels().size());
        assertEquals(3, PortableSprayRegistry.allChemicalAgents().size());
        assertEquals(
                "mhera:flammable_hydrogen",
                PortableSprayRegistry.findFlammableFuel("mhera:hydrogen", "c:hydrogen"::equals)
                        .id());
        assertEquals(
                "mhera:flammable_hydrogen",
                PortableSprayRegistry.findFlammableFuel("othermod:hydrogen", "c:hydrogen"::equals)
                        .id());
        assertEquals(
                "mhera:chemical_chlorine",
                PortableSprayRegistry.findChemicalAgent("mhera:chlorine", "c:chlorine"::equals)
                        .id());
        assertEquals(
                "mhera:chemical_chlorine",
                PortableSprayRegistry.findChemicalAgent("othermod:gas", "c:chlorine"::equals).id());
    }

    @Test
    void recordValidationAndNormalizationGuardInvalidParameters() {
        assertThrows(
                NullPointerException.class,
                () -> PortableSprayRegistry.registerFlammableFuel(null));
        assertThrows(
                NullPointerException.class,
                () -> PortableSprayRegistry.registerChemicalAgent(null));

        // FlammableSprayFuel validation
        assertThrows(
                IllegalArgumentException.class,
                () -> new FlammableSprayFuel(" ", "mhera:hydrogen", 10, 8.0, 20.0, 5.0f, 5, 0));
        assertThrows(
                IllegalArgumentException.class,
                () -> new FlammableSprayFuel("a:b", "", 10, 8.0, 20.0, 5.0f, 5, 0));
        assertThrows(
                IllegalArgumentException.class,
                () -> new FlammableSprayFuel("a:b", "mhera:x", 0, 8.0, 20.0, 5.0f, 5, 0));
        assertThrows(
                IllegalArgumentException.class,
                () -> new FlammableSprayFuel("a:b", "mhera:x", 10, 0.0, 20.0, 5.0f, 5, 0));
        assertThrows(
                IllegalArgumentException.class,
                () -> new FlammableSprayFuel("a:b", "mhera:x", 10, Double.NaN, 20.0, 5.0f, 5, 0));
        assertThrows(
                IllegalArgumentException.class,
                () -> new FlammableSprayFuel("a:b", "mhera:x", 10, 8.0, 0.0, 5.0f, 5, 0));
        assertThrows(
                IllegalArgumentException.class,
                () -> new FlammableSprayFuel("a:b", "mhera:x", 10, 8.0, 91.0, 5.0f, 5, 0));
        assertThrows(
                IllegalArgumentException.class,
                () -> new FlammableSprayFuel("a:b", "mhera:x", 10, 8.0, 20.0, -0.1f, 5, 0));
        assertThrows(
                IllegalArgumentException.class,
                () -> new FlammableSprayFuel("a:b", "mhera:x", 10, 8.0, 20.0, 5.0f, -1, 0));

        // ChemicalSprayAgent validation
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ChemicalSprayAgent(
                                "a:b",
                                "mhera:x",
                                0,
                                8.0,
                                20.0,
                                1f,
                                1f,
                                20,
                                2.0,
                                0,
                                SprayEffectMode.NONE,
                                0,
                                0,
                                0f));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ChemicalSprayAgent(
                                "a:b",
                                "mhera:x",
                                10,
                                8.0,
                                20.0,
                                -1f,
                                1f,
                                20,
                                2.0,
                                0,
                                SprayEffectMode.NONE,
                                0,
                                0,
                                0f));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ChemicalSprayAgent(
                                "a:b",
                                "mhera:x",
                                10,
                                8.0,
                                20.0,
                                1f,
                                -1f,
                                20,
                                2.0,
                                0,
                                SprayEffectMode.NONE,
                                0,
                                0,
                                0f));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ChemicalSprayAgent(
                                "a:b",
                                "mhera:x",
                                10,
                                8.0,
                                20.0,
                                1f,
                                1f,
                                -1,
                                2.0,
                                0,
                                SprayEffectMode.NONE,
                                0,
                                0,
                                0f));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ChemicalSprayAgent(
                                "a:b",
                                "mhera:x",
                                10,
                                8.0,
                                20.0,
                                1f,
                                1f,
                                20,
                                -0.5,
                                0,
                                SprayEffectMode.NONE,
                                0,
                                0,
                                0f));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ChemicalSprayAgent(
                                "a:b",
                                "mhera:x",
                                10,
                                8.0,
                                20.0,
                                1f,
                                1f,
                                20,
                                2.0,
                                0,
                                SprayEffectMode.NONE,
                                -1,
                                0,
                                0f));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ChemicalSprayAgent(
                                "a:b",
                                "mhera:x",
                                10,
                                8.0,
                                20.0,
                                1f,
                                1f,
                                20,
                                2.0,
                                0,
                                SprayEffectMode.NONE,
                                0,
                                -1,
                                0f));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ChemicalSprayAgent(
                                "a:b",
                                "mhera:x",
                                10,
                                8.0,
                                20.0,
                                1f,
                                1f,
                                20,
                                2.0,
                                0,
                                SprayEffectMode.NONE,
                                0,
                                0,
                                -0.1f));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ChemicalSprayAgent(
                                "a:b",
                                "mhera:x",
                                10,
                                8.0,
                                20.0,
                                1f,
                                1f,
                                20,
                                2.0,
                                0,
                                SprayEffectMode.NONE,
                                0,
                                0,
                                0.25f,
                                -1));

        // 14-arg backward-compatible constructor defaults armorCorrosionDurability to 0.
        var normalizedAgent =
                new ChemicalSprayAgent(
                        " addon:agent ",
                        " mhera:custom ",
                        5,
                        6.0,
                        15.0,
                        1.0f,
                        2.0f,
                        40,
                        2.5,
                        0xAA654321,
                        null,
                        0,
                        0,
                        0.5f);
        assertEquals("addon:agent", normalizedAgent.id());
        assertEquals("mhera:custom", normalizedAgent.fluidIdOrTag());
        assertEquals(0x654321, normalizedAgent.particleColorRgb());
        assertEquals(SprayEffectMode.NONE, normalizedAgent.effectMode());
        assertEquals(0, normalizedAgent.armorCorrosionDurability());

        // 15-arg canonical constructor preserves explicit armor corrosion durability.
        var corrosiveAgent =
                new ChemicalSprayAgent(
                        "addon:strong_lye",
                        "addon:potassium_hydroxide",
                        12,
                        8.0,
                        26.0,
                        3.0f,
                        3.0f,
                        60,
                        3.0,
                        0xF0F4FA,
                        SprayEffectMode.BLINDNESS,
                        60,
                        0,
                        0.25f,
                        25);
        assertEquals(25, corrosiveAgent.armorCorrosionDurability());

        // Normalization: trim identifiers, mask RGB to 24-bit.
        var trimmedFuel =
                new FlammableSprayFuel(
                        " addon:fuel ", " #c:custom_fuel ", 5, 6.0, 15.0, 3.0f, 2, 0xFF123456);
        assertEquals("addon:fuel", trimmedFuel.id());
        assertEquals("#c:custom_fuel", trimmedFuel.fluidIdOrTag());
        assertEquals(0x123456, trimmedFuel.flameColorRgb());
    }

    @Test
    void alkaliCorrodibleArmorMatchesVanillaAdventureLeatherFurAndTagsWhileExcludingOthers() {
        assertEquals(
                "mhera:alkali_corrodible_armor", PortableSprayRegistry.ALKALI_CORRODIBLE_ARMOR_TAG);

        // Positive built-in IDs: vanilla leather + Twilight Forest fur + Ice and Fire troll/sheep +
        // Aether leather gloves.
        var pieces = List.of("helmet", "chestplate", "leggings", "boots");
        for (String piece : pieces) {
            assertTrue(
                    PortableSprayRegistry.isAlkaliCorrodibleArmor(
                            "minecraft:leather_" + piece, tag -> false),
                    "Vanilla leather_" + piece);
            assertTrue(
                    PortableSprayRegistry.isAlkaliCorrodibleArmor(
                            "twilightforest:arctic_" + piece, tag -> false),
                    "Twilight Forest arctic_" + piece);
            assertTrue(
                    PortableSprayRegistry.isAlkaliCorrodibleArmor(
                            "twilightforest:yeti_" + piece, tag -> false),
                    "Twilight Forest yeti_" + piece);
            assertTrue(
                    PortableSprayRegistry.isAlkaliCorrodibleArmor(
                            "iceandfire:sheep_" + piece, tag -> false),
                    "Ice and Fire sheep_" + piece);
            for (String variant : List.of("forest", "frost", "mountain")) {
                assertTrue(
                        PortableSprayRegistry.isAlkaliCorrodibleArmor(
                                "iceandfire:armor_troll_" + variant + "_" + piece, tag -> false),
                        "Ice and Fire armor_troll_" + variant + "_" + piece);
                assertTrue(
                        PortableSprayRegistry.isAlkaliCorrodibleArmor(
                                "iceandfire:troll_leather_" + variant + "_" + piece, tag -> false),
                        "Ice and Fire troll_leather_" + variant + "_" + piece);
            }
        }
        assertTrue(
                PortableSprayRegistry.isAlkaliCorrodibleArmor(
                        "minecraft:leather_horse_armor", tag -> false));
        assertTrue(
                PortableSprayRegistry.isAlkaliCorrodibleArmor(
                        "aether:leather_gloves", tag -> false));

        // Positive tag matches: #mhera:alkali_corrodible_armor, #c:armors/leather <->
        // #forge:armors/leather, #c:armors/fur <-> #forge:armors/fur.
        for (String tag :
                List.of(
                        "mhera:alkali_corrodible_armor",
                        "c:armors/leather",
                        "forge:armors/leather",
                        "c:armors/fur",
                        "forge:armors/fur")) {
            assertTrue(
                    PortableSprayRegistry.isAlkaliCorrodibleArmor(
                            "othermod:custom_pelt_tunic", tag::equals),
                    "Expected tag match for #" + tag);
        }

        // Negative assertions: metal/gem/netherite, Machinera hazmat/nano/quantum suits, and
        // non-fur adventure armors.
        for (String nonCorrodible :
                List.of(
                        "minecraft:iron_helmet",
                        "minecraft:iron_chestplate",
                        "minecraft:diamond_leggings",
                        "minecraft:netherite_boots",
                        "mhera:hazmat_helmet",
                        "mhera:hazmat_chestplate",
                        "mhera:hazmat_leggings",
                        "mhera:rubber_boots",
                        "mhera:nano_helmet",
                        "mhera:nano_chestplate",
                        "mhera:nano_leggings",
                        "mhera:nano_boots",
                        "mhera:quantum_helmet",
                        "mhera:quantum_chestplate",
                        "mhera:quantum_leggings",
                        "mhera:quantum_boots",
                        "iceandfire:dragonsteel_fire_chestplate",
                        "twilightforest:naga_chestplate")) {
            assertFalse(
                    PortableSprayRegistry.isAlkaliCorrodibleArmor(nonCorrodible, tag -> false),
                    "Must not mark " + nonCorrodible + " as alkali-corrodible");
        }
        assertFalse(PortableSprayRegistry.isAlkaliCorrodibleArmor(null, tag -> true));
        assertFalse(PortableSprayRegistry.isAlkaliCorrodibleArmor("", tag -> true));
        assertFalse(
                PortableSprayRegistry.isAlkaliCorrodibleArmor("minecraft:iron_chestplate", null));
    }

    @Test
    void addonAlkaliCorrodibleArmorsSupportExactIdsTagsValidationAndClearIsolation() {
        var builtinCount = PortableSprayRegistry.allAlkaliCorrodibleArmors().size();

        assertThrows(
                IllegalArgumentException.class,
                () -> PortableSprayRegistry.registerAlkaliCorrodibleArmor(null));
        assertThrows(
                IllegalArgumentException.class,
                () -> PortableSprayRegistry.registerAlkaliCorrodibleArmor(""));
        assertThrows(
                IllegalArgumentException.class,
                () -> PortableSprayRegistry.registerAlkaliCorrodibleArmor("   "));

        assertFalse(
                PortableSprayRegistry.isAlkaliCorrodibleArmor(
                        "avera:wolf_pelt_cloak", tag -> false));
        assertFalse(
                PortableSprayRegistry.isAlkaliCorrodibleArmor(
                        "othermod:bear_hood", "forge:armors/pelt"::equals));

        // Register custom ID (with whitespace trim + deduplication) and custom #tag.
        PortableSprayRegistry.registerAlkaliCorrodibleArmor(" avera:wolf_pelt_cloak ");
        PortableSprayRegistry.registerAlkaliCorrodibleArmor("avera:wolf_pelt_cloak");
        PortableSprayRegistry.registerAlkaliCorrodibleArmor("#c:armors/pelt");
        assertEquals(builtinCount + 2, PortableSprayRegistry.allAlkaliCorrodibleArmors().size());

        assertTrue(
                PortableSprayRegistry.isAlkaliCorrodibleArmor(
                        "avera:wolf_pelt_cloak", tag -> false));
        assertTrue(
                PortableSprayRegistry.isAlkaliCorrodibleArmor(
                        "othermod:bear_hood", "c:armors/pelt"::equals));
        assertTrue(
                PortableSprayRegistry.isAlkaliCorrodibleArmor(
                        "othermod:bear_hood", "forge:armors/pelt"::equals));

        // clearAddonsForTest() completely removes addon armors without leaking or touching
        // built-ins.
        PortableSprayRegistry.clearAddonsForTest();
        assertEquals(builtinCount, PortableSprayRegistry.allAlkaliCorrodibleArmors().size());
        assertFalse(
                PortableSprayRegistry.isAlkaliCorrodibleArmor(
                        "avera:wolf_pelt_cloak", tag -> false));
        assertFalse(
                PortableSprayRegistry.isAlkaliCorrodibleArmor(
                        "othermod:bear_hood", "c:armors/pelt"::equals));
        assertFalse(
                PortableSprayRegistry.isAlkaliCorrodibleArmor(
                        "othermod:bear_hood", "forge:armors/pelt"::equals));
        assertTrue(
                PortableSprayRegistry.isAlkaliCorrodibleArmor(
                        "minecraft:leather_chestplate", tag -> false));
    }
}
