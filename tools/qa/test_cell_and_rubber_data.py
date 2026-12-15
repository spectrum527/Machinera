"""Exercise the shipping data generator for each loader's native resource layout."""

import csv
import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]


class CellAndRubberDataTest(unittest.TestCase):
    def test_shipped_cell_recipes_and_rubber_biomes(self):
        targets = ["forge-1.19.2", "forge-1.20.1", "neoforge-1.21.1", "neoforge-26.1.2", "neoforge-26.2"]
        with (ROOT / "spec/registry/industrial-fluids.tsv").open(encoding="utf-8") as source:
            fluids = [definition["path"] for definition in csv.DictReader(source, delimiter="\t")]
        for target in targets:
            with self.subTest(target=target), tempfile.TemporaryDirectory() as temp:
                output = Path(temp) / "pack"
                subprocess.run([
                    sys.executable, str(ROOT / "src/datagen/generate_resources.py"),
                    "--target", target, "--output", str(output), "--logistics",
                ], check=True, capture_output=True, text=True)
                data = output / "data/mhera"
                forge = target.startswith("forge-")
                recipes = data / ("recipes" if forge else "recipe")
                field = "item" if forge else "id"
                def read(folder, name):
                    return json.loads((folder / (name + ".json")).read_text(encoding="utf-8"))
                def item(ingredient):
                    return ingredient if isinstance(ingredient, str) else ingredient.get("item")
                def tag(ingredient):
                    if isinstance(ingredient, str):
                        return ingredient[1:] if ingredient.startswith("#") else None
                    return ingredient.get("tag")
                ns = "forge" if forge else "c"
                basic = read(recipes, "empty_cell")
                self.assertEqual(basic["pattern"], ["TGT"])
                self.assertEqual(tag(basic["key"]["T"]), ns + ":item_casings/tin")
                self.assertEqual(tag(basic["key"]["G"]), ns + ":glass_panes")
                self.assertEqual(basic["result"], {field: "mhera:empty_cell", "count": 4})
                for liquid in ("water", "lava"):
                    for recipe, shell, result in [
                        ("cells/basic_"+liquid, "empty_cell", "basic_"+liquid+"_cell"),
                        ("industry/shapeless/"+liquid+"_cell", "fluid_cell", liquid+"_cell"),
                    ]:
                        derived = read(recipes, recipe)
                        self.assertEqual(derived["cell_use"], "fill")
                        self.assertEqual(derived["result"][field], "mhera:"+result)
                        expected_bucket = ("minecraft:" + liquid + "_bucket") if forge else ("#c:buckets/" + liquid)
                        actual_inputs = [
                            ("#" + tag(i)) if tag(i) else item(i)
                            for i in derived["ingredients"]
                        ]
                        self.assertCountEqual(actual_inputs, ["mhera:"+shell, expected_bucket])
                        restored = read(recipes, "cells/recover_"+result)
                        self.assertEqual(restored["cell_use"], "recover")
                        self.assertEqual(restored["result"][field], "mhera:"+shell)
                for fluid in fluids:
                    bucket = fluid + "_bucket"
                    model = read(output / "assets/mhera/models/item", bucket)
                    self.assertEqual(model["textures"]["layer0"], "minecraft:item/bucket", bucket)
                    self.assertIn(model["textures"]["layer1"],
                                  (f"mhera:items/bucket/{fluid}", f"mhera:items/bucket_contents/{fluid}"))
                    if fluid in ("hydrogen", "biogas", "steam", "superheated_steam"):
                        for view in ("gui", "ground", "fixed", "head", "thirdperson_righthand"):
                            self.assertEqual(model["display"][view]["rotation"][2], 180, bucket)
                        self.assertEqual(model["display"]["firstperson_righthand"]["rotation"][2], -155, bucket)
                    else:
                        self.assertNotIn("display", model, bucket)
                    if target.startswith("neoforge-26."):
                        item_def = read(output / "assets/mhera/items", bucket)
                        self.assertEqual(item_def["model"]["model"], f"mhera:item/{bucket}")
                    fill = read(recipes, "cells/fill_"+fluid)
                    self.assertEqual(fill["cell_use"], "fill")
                    self.assertIn("mhera:fluid_cell", [item(i) for i in fill["ingredients"]])
                    self.assertIn(ns + ":buckets/" + fluid, [tag(i) for i in fill["ingredients"]])
                    self.assertEqual(fill["result"][field], "mhera:"+fluid+"_cell")
                    self.assertNotIn("cell_preview_fluid", fill)
                    recovered = read(recipes, "cells/recover_"+fluid+"_cell")
                    self.assertEqual(recovered["cell_use"], "recover")
                    self.assertEqual(recovered["result"][field], "mhera:fluid_cell")
                    self.assertTrue((output / f"assets/mhera/models/item/{fluid}_cell.json").exists())
                for tank in ("tank", "bronze_tank", "iron_tank", "steel_tank", "iridium_tank"):
                    emptied = read(recipes, "tanks/empty_" + tank)
                    self.assertEqual(emptied["type"], "mhera:cell_shapeless")
                    self.assertEqual(emptied["cell_use"], "empty_tank")
                    self.assertEqual([item(i) for i in emptied["ingredients"]], ["mhera:" + tank])
                    self.assertEqual(emptied["result"], {field: "mhera:" + tank, "count": 1})
                pickaxe_tag = read(
                    output / "data/minecraft",
                    ("tags/blocks/" if forge else "tags/block/") + "mineable/pickaxe",
                )["values"]
                for tank in ("tank", "bronze_tank", "iron_tank", "steel_tank", "iridium_tank"):
                    self.assertIn("mhera:" + tank, pickaxe_tag)
                self.assertFalse((output / "assets/mhera/models/item/copper_ingot.json").exists())
                self.assertFalse((recipes / "classic/copper_ingot.json").exists())
                coolant_recipe = read(recipes, "industry/shaped/reactor_coolant_cell")
                coolant_tag_name = tag(coolant_recipe["key"]["B"])
                self.assertIsNotNone(coolant_tag_name)
                coolant_tag = read(data, ("tags/items/" if forge else "tags/item/") + coolant_tag_name.removeprefix("mhera:"))
                coolant_ids = [entry if isinstance(entry, str) else entry["id"] for entry in coolant_tag["values"]]
                self.assertIn("mhera:coolant_cell", coolant_ids)
                for recipe, consumed in [("classic/bio_cell", "empty"), ("world/hydration_cell", "bind_water"), ("classic/heavy_water_bucket", "water")]:
                    self.assertEqual(read(recipes, recipe)["cell_use"], consumed)
                tag = read(data, "tags/worldgen/biome/has_rubber_trees")
                self.assertFalse(tag["replace"])
                self.assertEqual(set(tag["values"]), {
                    "#minecraft:is_forest", "#minecraft:is_jungle", "minecraft:plains",
                    "minecraft:sunflower_plains", "minecraft:snowy_plains", "minecraft:ice_spikes",
                })
                modifier = read(data, ("forge" if forge else "neoforge")+"/biome_modifier/add_rubber_tree")
                self.assertEqual(modifier["biomes"], "#mhera:has_rubber_trees")
                self.assertEqual(modifier["features"], "mhera:rubber_tree")
                placed = read(data, "worldgen/placed_feature/rubber_tree")["placement"]
                self.assertIn({"type": "minecraft:rarity_filter", "chance": 6}, placed)
                predicates = next(p["predicate"] for p in placed if p["type"] == "minecraft:block_predicate_filter")
                self.assertEqual(predicates["type"], "minecraft:any_of")
                self.assertEqual(predicates["predicates"][0]["state"]["Name"], "mhera:rubber_sapling")
                ground = predicates["predicates"][1]["predicates"]
                self.assertEqual(ground[0]["blocks"], ["minecraft:snow_block"])
                self.assertEqual(ground[1]["tag"], "minecraft:dirt")
