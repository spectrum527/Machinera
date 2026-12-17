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
                    if fluid in ("hydrogen", "biogas", "steam", "superheated_steam",
                                 "sulfur_dioxide", "sulfur_trioxide", "deuterium", "tritium", "fusion_fuel"):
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
                blade = read(recipes, "rubber_bark_blade")
                self.assertEqual(blade["pattern"], [" P", "S "])
                self.assertEqual(tag(blade["key"]["P"]), ns + ":plates/iron")
                self.assertEqual(tag(blade["key"]["S"]), ns + ":rods/wooden")
                self.assertEqual(blade["result"], {field: "mhera:rubber_bark_blade", "count": 1})
                assets = output / "assets/mhera"
                sprite = read(assets, "models/item/rubber_bark_blade")
                self.assertEqual(sprite["parent"], "minecraft:item/handheld")
                self.assertEqual(sprite["textures"]["layer0"], "mhera:items/tool/rubber_bark_blade")
                if target.startswith("neoforge-26."):
                    self.assertEqual(read(assets, "items/rubber_bark_blade")["model"]["model"],
                                     "mhera:item/rubber_bark_blade")
                for name in ("rubber_log", "rubber_wood"):
                    variants = read(assets, "blockstates/" + name)["variants"]
                    self.assertEqual(len(variants), 27)
                    intact = read(assets, "models/block/" + variants["axis=x,resin_hole=none"]["model"].split("/")[-1])
                    self.assertEqual(intact["elements"][0]["faces"]["north"]["rotation"], 90)
                    for axis in "xyz":
                        for kind in ("wet", "dry"):
                            for face in ("north", "south", "east", "west"):
                                key = f"axis={axis},resin_hole={kind}_{face}"
                                model = variants[key]["model"].removeprefix("mhera:")
                                textures = read(assets, "models/" + model)["textures"]
                                self.assertEqual(textures[face], f"mhera:blocks/resource/rubber_wood_{kind}_front")
                                self.assertEqual(sum(t.endswith("_front") for t in textures.values()), 1)
                                if name == "rubber_wood":
                                    self.assertNotIn("bottomtop", str(textures))

                forest = read(data, "tags/worldgen/biome/has_rubber_trees")
                self.assertFalse(forest["replace"])
                self.assertCountEqual(forest["values"], [
                    "#minecraft:is_forest", "#minecraft:is_jungle", "minecraft:windswept_forest",
                    {"id": "minecraft:cherry_grove", "required": False},
                ])
                plains = read(data, "tags/worldgen/biome/has_sparse_rubber_trees")
                self.assertFalse(plains["replace"])
                self.assertEqual(set(plains["values"]), {
                    "minecraft:plains", "minecraft:sunflower_plains", "minecraft:snowy_plains", "minecraft:ice_spikes",
                })
                loader = "forge" if forge else "neoforge"
                for feature, biome_tag, chance in (("rubber_tree", "has_rubber_trees", []),
                                                   ("rubber_tree_sparse", "has_sparse_rubber_trees", [12])):
                    modifier = read(data, f"{loader}/biome_modifier/add_{feature}")
                    self.assertEqual(modifier["biomes"], "#mhera:" + biome_tag)
                    self.assertEqual(modifier["features"], "mhera:" + feature)
                    self.assertEqual(modifier["step"], "vegetal_decoration")
                    placed = read(data, "worldgen/placed_feature/" + feature)
                    self.assertEqual(placed["feature"], "mhera:rubber_tree")
                    steps = placed["placement"]
                    self.assertEqual([p["chance"] for p in steps if p["type"] == "minecraft:rarity_filter"], chance)
                    self.assertIn({"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING_NO_LEAVES"}, steps)
                    self.assertIn({"type": "minecraft:biome"}, steps)
                    predicates = next(p["predicate"] for p in steps if p["type"] == "minecraft:block_predicate_filter")
                    self.assertEqual(predicates["type"], "minecraft:any_of")
                    self.assertEqual(predicates["predicates"][0]["state"]["Name"], "mhera:rubber_sapling")
                    ground = predicates["predicates"][1]["predicates"]
                    self.assertEqual(ground[0]["blocks"], ["minecraft:snow_block"])
                    self.assertEqual(ground[1]["tag"], "minecraft:dirt")
