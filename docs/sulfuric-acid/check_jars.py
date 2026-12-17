"""Compare the two mods' built, version-specific artifacts with the design and source tables."""
from collections import Counter
from hashlib import sha256
from pathlib import Path
from zipfile import ZipFile
import argparse
import csv
import json

DOC = Path(__file__).resolve().parent
BASE = DOC.parents[1]
SPEC = BASE / "spec/registry"
VERSIONS = {"1.19.2": (12, 32), "1.20.1": (12, 36), "1.21.1": (27, 36),
            "26.1.2": (45, 40), "26.2": (45, 40)}


def rows(path, delim="\t"):
    with path.open(encoding="utf8") as stream:
        return list(csv.DictReader(stream, delimiter=delim))


def amounts(field):
    if field == "-":
        return {}
    return {k if ":" in k else "mhera:" + k: int(q)
            for k, q in (entry.split("@") for entry in field.split(","))}


def check(root, version):
    copper, pulp = VERSIONS[version]
    forge = version.startswith(("1.19.", "1.20."))
    platform = "forge" if forge else "neoforge"
    target = platform + "-" + version
    folder = Path("src") / platform / version / "build/libs"
    main = BASE / folder / f"mhera-{target}-4.0.0.jar"
    addon = root / "Cultivera"
    farm = addon / folder / f"cvera-{target}-4.0.0.jar"
    lock = dict(line.split("=", 1) for line in (addon / "gradle/dependencies.properties")
                .read_text().splitlines() if line.startswith("mhera-"))
    assert sha256(main.read_bytes()).hexdigest() == lock[main.name]
    with ZipFile(farm) as z:
        assert z.testzip() is None
        samples = {r["input"]: r for r in json.loads(z.read("cvera/catalog.json"))["profiles"]
                   if r["kind"] == "sample"}
        for r in rows(addon / "src/datagen/catalog/samples.csv", ","):
            if r["id"] in samples:
                spec = samples[r["id"]]
                assert spec["fe_per_tick_per_copy"] == int(r["fe_per_tick"])
        for crop in ("potato", "carrot", "beetroot", "pumpkin", "melon_slice",
                     "melon_seeds", "pumpkin_seeds", "beetroot_seeds"):
            spec = samples["minecraft:" + crop]
            assert (spec["outputs"], spec["ticks"], spec["water_mb"], spec["booster_mb"]) == (
                [1, 3], 300, 250, 100)
    with ZipFile(main) as z:
        assert z.testzip() is None
        def read(path):
            return json.loads(z.read(path + ".json"))
        for spec in ("processing-recipes.tsv", "workshop-recipes.tsv", "industrial-fluids.tsv",
                     "chemical-reaction-recipes.tsv", "industrial-materials.tsv",
                     "acid-corrodible-armor.tsv"):
            assert z.read("com/machinera/mhera/content/" + spec) == (SPEC / spec).read_bytes()
        chem = {Path(k).stem: json.loads(z.read(k)) for k in z.namelist()
                if k.startswith("data/mhera/chemical_reaction/") and k.endswith(".json")}
        crafts = "data/mhera/" + ("recipes/" if forge else "recipe/")
        for row in rows(DOC / "recipes.tsv"):
            code, title, tier, t, power, mods, fi, ii, fo, io, name = row.values()
            if tier == "craft":
                r = read(crafts + name)
                assert r["type"] == "minecraft:crafting_shapeless"
                assert Counter(i if isinstance(i, str) else i["item"]
                               for i in r["ingredients"]) == amounts(ii), code
                result = r["result"]
                assert {result.get("id", result.get("item")): result["count"]} == amounts(io)
                continue
            r = chem[name]
            assert (r["duration"], r["fe_per_tick"], r.get("heat_tier", "none")) == (
                int(t), int(power), tier), code
            assert r.get("required_mods", []) == ([] if mods == "-" else [mods])
            for key, field in (("fluid_inputs", fi), ("item_inputs", ii),
                               ("fluid_outputs", fo), ("item_outputs", io)):
                assert {entry.get("fluid", entry.get("item")): entry.get("amount", entry.get("count"))
                        for entry in r[key]} == amounts(field), (code, key)
        cleaned = [r for k, r in chem.items() if k.startswith("clean_")]
        assert len(cleaned) == copper
        for r in cleaned:
            dirty, = r["item_inputs"]
            stage, shape = dirty["item"].split(":")[1].split("_", 1)
            assert dirty["count"] == 8 and "waxed" not in shape
            expected = "minecraft:" + ("copper_block" if shape == "copper" else shape)
            assert r["item_outputs"] == [{"item": expected, "count": 8}]
            assert r == dict(chem[f"clean_{stage}_copper"], item_inputs=[dirty],
                             item_outputs=r["item_outputs"])
        paper = [r for k, r in chem.items() if k.startswith("wood_pulp_paper")]
        assert len(paper) == pulp and len({r["item_inputs"][1]["item"] for r in paper}) == pulp
        for r in paper:
            sulfate, logs = r["item_inputs"]
            assert sulfate == {"item": "mhera:sodium_sulfate_dust", "count": 1}
            assert logs["count"] == 2 and logs["item"].endswith(("_log", "_wood"))
            assert r == dict(chem["wood_pulp_paper"], item_inputs=[sulfate, logs])
        for folder, ticks in (("", 200), ("blasting/", 100)):
            r = read(crafts + folder + "steel_ingot_from_steel_dust")
            assert r["experience"] == 0 and r["cookingtime"] == ticks
            assert r["result"] in ("mhera:steel_ingot", {"id": "mhera:steel_ingot"})
            assert "dusts/steel" in str(r["ingredient"])
        namespace = "forge" if forge else "c"
        tags = "data/" + namespace + "/tags/" + ("items/" if forge else "item/")
        armor = [row["id"] for row in rows(SPEC / "acid-corrodible-armor.tsv")]
        assert len(armor) == len(set(armor))
        assert not any("golden_" in piece for piece in armor)
        armor_tag = "data/mhera/tags/" + ("items/" if forge else "item/") + "acid_corrodible_armor"
        assert read(armor_tag)["values"] == [{"id": piece, "required": False} for piece in armor]
        assert "mhera:steel_dust" in read(tags+"dusts/steel")["values"]
        assert "mhera:steel_dust" not in read(tags+"dusts/iron")["values"]
        for block in ("gypsum_block", "gypsum_board"):
            assert read("assets/mhera/blockstates/" + block)["variants"]
            loot = "data/mhera/" + ("loot_tables" if forge else "loot_table") + "/blocks/"
            assert read(loot + block)["pools"][0]["entries"][0]["name"] == "mhera:" + block
        for fl in ("sulfur_dioxide","sulfur_trioxide","sulfuric_acid","hydrochloric_acid",
                   "sodium_silicate_solution","hydrolysate"):
            assert read(crafts + "cells/fill_" + fl)["cell_use"] == "fill"
            assert read(crafts + "cells/recover_" + fl + "_cell")["cell_use"] == "recover"
            for suffix in ("_cell", "_bucket"):
                assert read("assets/mhera/models/item/" + fl + suffix)["textures"]["layer1"]
        print(target, "reaction variants", 34 + copper + pulp, "including 2 gated by Ecolera")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--era", type=Path, required=True)
    args = parser.parse_args()
    for ver in VERSIONS:
        check(args.era, ver)
