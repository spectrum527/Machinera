"""Validate Blast Furnace multi-gas recipes, lang keys, and bilingual Wikiera symmetry."""

import csv
import json
from pathlib import Path
import re
import unittest


ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "assets/mhera"
RECIPES_TSV = ROOT / "spec/registry/workshop-recipes.tsv"

EXPECTED_BLAST_RECIPES = {
    "blast_furnace/iron_ingot_air_to_steel_ingot": ("mhera:air", "#forge:ingots/iron", 4000, 1),
    "blast_furnace/dusts_iron_air_to_steel_ingot": ("mhera:air", "#forge:dusts/iron", 4000, 1),
    "blast_furnace/iron_ingot_oxygen_to_steel_ingot": ("mhera:oxygen", "#forge:ingots/iron", 800, 1),
    "blast_furnace/dusts_iron_oxygen_to_steel_ingot": ("mhera:oxygen", "#forge:dusts/iron", 800, 1),
    "blast_furnace/iron_ore_hydrogen_to_steel_ingot": ("mhera:hydrogen", "#forge:ores/iron", 200, 1),
    "blast_furnace/raw_iron_hydrogen_to_steel_ingot": (
        "mhera:hydrogen",
        "#forge:raw_materials/iron",
        200,
        1,
    ),
    "blast_furnace/crushed_iron_hydrogen_to_steel_ingot": (
        "mhera:hydrogen",
        "mhera:crushed_iron",
        200,
        1,
    ),
    "blast_furnace/purified_iron_hydrogen_to_steel_ingot": (
        "mhera:hydrogen",
        "mhera:purified_iron",
        150,
        1,
    ),
}


class BlastFurnaceOverhaulTest(unittest.TestCase):
    def test_workshop_recipes_tsv_exact_eight_blast_furnace_rows(self):
        with RECIPES_TSV.open(encoding="utf-8") as stream:
            rows = [
                row
                for row in csv.DictReader(stream, delimiter="\t")
                if row["machine"] == "blast_furnace"
            ]

        self.assertEqual(len(rows), len(EXPECTED_BLAST_RECIPES))
        seen = {}
        for row in rows:
            recipe_id = row["recipe"]
            self.assertNotIn(recipe_id, seen, f"Duplicate recipe {recipe_id}")
            seen[recipe_id] = row

            self.assertIn(recipe_id, EXPECTED_BLAST_RECIPES, f"Unexpected recipe {recipe_id}")
            gas_id, item_spec, duration, rate = EXPECTED_BLAST_RECIPES[recipe_id]

            inputs = [part.rsplit("@", 1) for part in row["inputs"].split(",")]
            self.assertEqual(len(inputs), 2, recipe_id)
            in_gas, in_gas_mb = inputs[0][0], int(inputs[0][1])
            in_item, in_item_cnt = inputs[1][0], int(inputs[1][1])

            reqs = json.loads(row["requirements"])
            self.assertEqual(reqs.get("duration"), duration, recipe_id)
            self.assertEqual(reqs.get("fluid"), rate, recipe_id)
            self.assertEqual(in_gas, gas_id, recipe_id)
            self.assertEqual(in_gas_mb, duration * rate, recipe_id)
            self.assertEqual(in_item, item_spec, recipe_id)
            self.assertEqual(in_item_cnt, 1, recipe_id)
            self.assertEqual(row["outputs"], "mhera:steel_ingot@1,mhera:slag@1", recipe_id)

        self.assertEqual(set(seen), set(EXPECTED_BLAST_RECIPES))

    def test_lang_keys_reflect_multi_gas_blast_furnace_slots(self):
        zh = json.loads((ASSETS / "lang/zh_cn.json").read_text(encoding="utf-8"))
        en = json.loads((ASSETS / "lang/en_us.json").read_text(encoding="utf-8"))

        for key in ("gui.mhera.workshop.slot.air", "gui.mhera.workshop.slot.return"):
            self.assertIn(key, zh)
            self.assertIn(key, en)

        self.assertIn("空气", zh["gui.mhera.workshop.slot.air"])
        self.assertIn("氧气", zh["gui.mhera.workshop.slot.air"])
        self.assertIn("氢气", zh["gui.mhera.workshop.slot.air"])
        self.assertIn("Air", en["gui.mhera.workshop.slot.air"])
        self.assertIn("Oxygen", en["gui.mhera.workshop.slot.air"])
        self.assertIn("Hydrogen", en["gui.mhera.workshop.slot.air"])
        self.assertNotIn("air cell", en["gui.mhera.workshop.slot.return"].lower())

    def test_bilingual_wikiera_symmetry_and_no_stale_6000_tick_blast_furnace_refs(self):
        entries = (
            "blast_furnace",
            "steel_ingot",
            "air_cell",
            "oxygen",
            "hydrogen",
            "electrolyzer",
        )
        for entry in entries:
            zh = json.loads(
                (ASSETS / f"era_wiki/entries/zh_cn/{entry}.json").read_text(encoding="utf-8")
            )
            en = json.loads(
                (ASSETS / f"era_wiki/entries/en_us/{entry}.json").read_text(encoding="utf-8")
            )
            self.assertEqual(zh["id"], en["id"], entry)
            self.assertEqual(zh["category"], en["category"], entry)
            self.assertEqual(zh["item_bindings"], en["item_bindings"], entry)
            self.assertEqual(
                [s["id"] for s in zh["sections"]],
                [s["id"] for s in en["sections"]],
                entry,
            )

        # Blast Furnace wiki machine_recipe blocks must showcase 4000t / 800t / 150t symmetrically.
        for lang in ("zh_cn", "en_us"):
            bf = json.loads(
                (ASSETS / f"era_wiki/entries/{lang}/blast_furnace.json").read_text(encoding="utf-8")
            )
            durations = [
                block["duration_ticks"]
                for section in bf["sections"]
                for block in section["blocks"]
                if block.get("type") == "machine_recipe"
            ]
            self.assertEqual(durations, [4000, 800, 150], lang)

        # Scan all Wikiera entries for stale 6,000-tick Blast Furnace or air+ore descriptions.
        stale_blast_6000 = re.compile(r"(?:blast_furnace|Blast Furnace|高炉|steel_ingot|钢锭).{0,160}6,?000", re.DOTALL)
        for lang in ("zh_cn", "en_us"):
            for path in sorted((ASSETS / f"era_wiki/entries/{lang}").glob("*.json")):
                text = path.read_text(encoding="utf-8")
                if path.stem in ("blast_furnace", "steel_ingot", "air_cell"):
                    self.assertNotRegex(text, r"\b6,?000\b", f"Stale 6000 reference in {path}")
                else:
                    self.assertIsNone(
                        stale_blast_6000.search(text),
                        f"Stale Blast Furnace 6000-tick reference in {path}",
                    )


if __name__ == "__main__":
    unittest.main()
