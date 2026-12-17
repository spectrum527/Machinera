"""机电纪元 4.0.0 硫酸产线的只读稳态核算。Python 3.10+，需要 scipy。
python audit.py --era "/path/to/Era Ecosystem" [--json /tmp/result.json]
"""

from __future__ import annotations

import argparse
import csv
import json
import re
from collections import Counter
from dataclasses import dataclass, replace
from pathlib import Path

import numpy as np
from scipy.optimize import linprog

DOC = Path(__file__).resolve().parent
ROOT = DOC.parents[1]
SPEC = ROOT / "spec/registry"
HEAT = {"craft": 0, "none": 0, "low": 64, "medium": 160, "high": 352}
WATER = "minecraft:water"
ACID = "sulfuric_acid"


def rows(path, sep="\t"):
    with path.open(encoding="utf-8-sig") as f:
        return list(csv.DictReader(f, delimiter=sep))


def parts(field):
    return [] if field in {"", "-"} else field.split(",")


def key(item):
    return item.removeprefix("mhera:")


TAGS = {}
for line in (SPEC / "processing-tags.tsv").read_text().splitlines()[1:]:
    tag, _, names = line.partition("\t")
    if not names:
        continue
    TAGS["#" + tag] = key(names.split(",")[0])
TAGS.update(
    {
        "#forge:sand": "minecraft:sand",
        "#forge:gravel": "minecraft:gravel",
        "#forge:cobblestone": "minecraft:cobblestone",
        "#forge:fertilizers": "fertilizer",
        "#forge:dusts/redstone": "minecraft:redstone",
        "#forge:gunpowder": "minecraft:gunpowder",
    }
)


def material(tokens):
    counts = Counter()
    for tok in tokens:
        name, count = tok.rsplit("@", 1)
        counts[TAGS.get(name, key(name))] += int(count)
    return counts


@dataclass
class Flow:
    name: str
    delta: Counter
    fe: float
    hu: float = 0
    base: int = 0
    ticks: int = 0
    tier: str = "none"
    mods: tuple = ()

    def cost(self, mode):
        if self.base and mode != "normal":
            # A shared 8 FE/t motor drives two lanes. The last case bounds even
            # sub-tick multi-operation upgrades by dropping the motor entirely.
            motor = {"single": 8, "pair": 4, "floor": 0}[mode]
            return (motor + HEAT[self.tier]) * self.ticks
        return self.fe


def flow(name, inputs, outputs, fe=0, hu=0, mods=(), **kw):
    delta = Counter(outputs)
    delta.subtract(inputs)
    return Flow(name, delta, fe, hu, mods=tuple(mods), **kw)


def reaction(name, fi, ii, fo, io, t, p, tier, mods=()):
    assert max(len(fi), len(fo)) <= 3 and max(len(ii), len(io)) <= 6
    assert all(0 < int(x.split("@")[-1]) <= 8000 for x in fi + fo)
    assert all(0 < int(x.split("@")[-1]) <= 64 for x in ii + io)
    assert (fi or ii) and (fo or io)
    return flow(
        name,
        material(fi + ii),
        material(fo + io),
        t * (p + HEAT[tier]),
        mods=mods,
        base=p,
        ticks=t,
        tier=tier,
    )


def plan():
    catalog = {}
    for row in rows(DOC / "recipes.tsv"):
        code, title, tier, t, p, mods, fi, ii, fo, io, stem = row.values()
        assert code not in catalog and (tier == "craft" or int(t) > 0 and int(p) > 0)
        catalog[code] = reaction(code, *map(parts, (fi, ii, fo, io)), int(t), int(p), tier, parts(mods))
    return catalog


def chemistry(era):
    """Read the registry and check all versioned reaction power rows."""
    recs = {}
    for row in rows(SPEC / "chemical-reaction-recipes.tsv"):
        name, fi, ii, fo, io, t, p, tier, mods = row.values()
        recs[name] = reaction(name, *map(parts, (fi, ii, fo, io)), int(t), int(p), tier, parts(mods))
    src = next((era / "Ecolera/src/common").rglob("EceraChemicalRecipes.java")).read_text()
    for block in src.split("new RecipeSpec(")[1:]:
        rid = re.search(r'"(ecera:chemical_reaction/[^"]+)"', block)[1]
        body = block.split('"' + rid + '",')[1].split("),\n                new")[0]
        body = body.replace('ns + "', '"#forge:').replace("in(gravel,", 'in("#forge:gravel",')
        items = []
        for part in body.split("List.of(")[1:5]:
            items.append(
                [
                    k + "@" + q
                    for k, q in re.findall(
                        r'(?:f|in|out)\("([^"]+)", (\d+)\)', part.split("List.of(")[0]
                    )
                ]
            )
        m = re.search(r'\),\s+(\d+),\s+(\d+)(?:,\s+"(\w+)")?\)', body)
        recs[rid] = reaction(rid, *items, int(m[1]), int(m[2]), m[3] or "none", ["ecera"])
    assert sum(k.startswith("ecera:") for k in recs) == 15
    for path in (era / "Cultivera/src/datagen/chemical_reaction").glob("*.json"):
        r = json.loads(path.read_text())
        name = "cvera:chemical_reaction/" + path.stem

        def read(group):
            return [
                str(x.get("fluid") or x.get("item") or "#" + x["tag"])
                + "@"
                + str(x.get("amount", x.get("count", 1)))
                for x in r.get(group, [])
            ]

        recs[name] = reaction(
            name,
            *map(read, ("fluid_inputs", "item_inputs", "fluid_outputs", "item_outputs")),
            r["duration"],
            r["fe_per_tick"],
            r.get("heat_tier", "none"),
            ["cvera"],
        )
    # Advera's three bridge recipes and the four generated optional recipes.
    optional = [
        (
            "avera",
            "unstable_mana",
            "avera:inorganic_mana@500,avera:organic_mana@500,minecraft:lava@500",
            "avera:unstable_mana@1000",
            "avera",
        ),
        (
            "avera",
            "healing_hot_spring",
            "hot_water@1000,sulfur_dust@2,avera:divine_crystal_dust@1",
            "avera:healing_hot_spring@1000",
            "avera",
        ),
        (
            "avera",
            "enchanted_gravitite",
            "sodium_hydroxide@1000,gravitite_shard@1,ambrosium_dust@1",
            "aether:enchanted_gravitite@2",
            "avera",
        ),
        (
            "mhera",
            "alkali_mana_slag_leaching",
            "sodium_hydroxide@250,avera:inorganic_mana@200,slag@2,stone_dust@2,sulfur_dust@1",
            "lapis_dust@3,silicon_dioxide_dust@1",
            "avera",
        ),
        (
            "mhera",
            "hot_spring_coolant",
            "avera:healing_hot_spring@500,distilled_water@500,lapis_dust@2",
            "coolant@1000",
            "avera",
        ),
        (
            "mhera",
            "natural_gas_unstable_mana",
            "avera:inorganic_mana@500,avera:organic_mana@500,ecera:natural_gas@500",
            "avera:unstable_mana@1200,hot_water@250",
            "avera,ecera",
        ),
        (
            "mhera",
            "chloralkali_mana_sunnarium",
            "chlorine@500,avera:inorganic_mana@500,heavy_water@500,avera:divine_crystal_dust@2,minecraft:glowstone_dust@2,energium_dust@1",
            "hot_water@500,ecera:sunnarium_part@1",
            "avera,ecera",
        ),
    ]
    table = {r["id"]: r for r in rows(ROOT / "src/test/chemical-fe.tsv")}
    for ns, stem, ins, outs, mods in optional:
        name = ns + ":chemical_reaction/" + stem
        row = table[name]
        tier = {0: "none", 64: "low", 160: "medium", 352: "high"}[int(row["heating_fe_per_tick"])]
        recs[name] = flow(
            name,
            material(parts(ins)),
            material(parts(outs)),
            int(row["fe_total"]),
            mods=parts(mods),
            base=int(row["fe_per_tick"]),
            ticks=int(row["ticks"]),
            tier=tier,
        )
    assert len(table) == 104
    assert recs.keys() == table.keys(), recs.keys() ^ table.keys()
    for k, r in recs.items():
        assert r.fe == int(table[k]["fe_total"]) and r.cost("single") == int(
            table[k]["magnetic_fe_total"]
        ), k
    return list(recs.values())


def edges(era):
    """Steady-state FE and HU required (negative means produced)."""
    out = []

    def add(n, ins, outs, fe=0, hu=0, mod=""):
        out.append(flow(n, material(parts(ins)), material(parts(outs)), fe, hu, parts(mod)))

    # Fixed recipes mirror the version at the top of the report. Inputs to the
    # analysis are selected by relevance, not all recipes in an installed pack.
    for r in rows(SPEC / "workshop-recipes.tsv"):
        machine, name, ins, outs, params = r.values()
        if "*" in ins + outs:
            continue
        if machine in {"macerator", "compressor", "extractor"}:
            if "empty_cell_to_air_cell" in name or "_cell" in ins + outs:
                continue
            add(name, ins, outs, 2400)
        elif machine in {"centrifuge", "ore_washer"} and "compat_" not in name:
            if machine == "ore_washer":
                add(name, ins + ",minecraft:water@" + str(json.loads(params)["amount"]), outs, 32000)
            else:
                add(name, ins, outs, 97996)
        elif machine == "blast_furnace":
            add(name, ins, outs, 0, json.loads(params)["duration"])
        elif machine == "metal_former_rolling" or machine == "metal_former_extruding":
            add(name, ins, outs, 8000)
    assert not any(r.name.endswith("ingots_steel_to_iron_dust") for r in out)
    add("resmelt", "steel_dust@1", "steel_ingot@1", 1200)
    add("block_cut", "steel_block@1", "steel_plate@9", 0)
    add("unpack", "steel_block@1", "steel_ingot@9", 0)
    add("compress", "", "air@1000", 2400)
    add("water_split", "minecraft:water@40", "hydrogen@40,oxygen@20", 25600)
    for salt in ["brine", "sodium_chloride_solution"]:
        add("split_" + salt, salt + "@200", "sodium_hydroxide@200,chlorine@100,hydrogen@100", 25600)
    add("can_biomass", "bio_chaff@1,minecraft:water@1000", "biomass@1000", 400)
    add("ferment", "biomass@500", "biogas@10000,fertilizer@1", 0, 20000)
    add("coal_coking", "minecraft:coal@1", "coke@1,creosote@500")
    add("log_coking", "minecraft:oak_log@1", "minecraft:charcoal@1,creosote@250")
    add("clay", "minecraft:clay_ball@4", "minecraft:clay@1")
    for m in ["copper", "iron"]:
        add("smelt_" + m, m + "_dust@1", "minecraft:" + m + "_ingot@1", 1200)
        add("purified_" + m, "purified_" + m + "@1", "minecraft:" + m + "_ingot@1", 1200)
    add("sugar", "minecraft:sugar_cane@1", "minecraft:sugar@1")
    add("melon_seeds", "minecraft:melon_slice@1", "minecraft:melon_seeds@1")
    add("melon", "minecraft:melon_slice@9", "minecraft:melon@1")
    add("pumpkin_seeds", "minecraft:pumpkin@1", "minecraft:pumpkin_seeds@4")
    add("rubber", "resin@1", "rubber@1", 1200)
    for crop in ["wheat", "sugar_cane", "cactus", "wheat_seeds"]:
        add("ball_" + crop, "minecraft:" + crop + "@8", "plant_ball@1")
    for shape in ["exposed", "weathered", "oxidized"]:
        add("weather_" + shape, "minecraft:copper_block@1", "minecraft:" + shape + "_copper@1")
    add("mix_fertilizer", "scrap@1,minecraft:bone_meal@1", "fertilizer@2")
    add("extra_fertilizer", "scrap@2,fertilizer@1", "fertilizer@2")
    # Maximum steady yield. Each mB may only be spent once.
    add("resistor", "", "", 21, -10)
    add("stirling", "", "", -17, 10)
    add("kinetic", "minecraft:water@1", "hot_water@1", -12, 6)
    add("heat_exchanger", "hot_water@4", "minecraft:water@4", 0, -1)
    add("boil", "distilled_water@1", "steam@100", 0, 110)
    add("superheat", "distilled_water@1", "superheated_steam@100", 0, 300)
    add("steam_turbine", "steam@1000", "distilled_water@1", -2000)
    add("high_turbine", "superheated_steam@1000", "distilled_water@1,steam@900", -4000)
    add("condenser", "steam@1000", "distilled_water@1", 8)
    add("repressurize", "superheated_steam@100", "steam@200", 64)
    for fuel, fe, hu, mod in [
        ("biogas", 64, 40, ""),
        ("creosote", 32, 20, ""),
        ("minecraft:charcoal", 16000, 8000, ""),
        ("coke", 32000, 16000, ""),
        ("minecraft:coal", 16000, 8000, ""),
        ("ecera:water_gas", 40, 25, "ecera"),
        ("ecera:natural_gas", 40, 40, "ecera"),
        ("hydrogen", 24, 0, "ecera"),
        ("ethanol", 96, 0, ""),
        ("avera:inorganic_mana", 320, 0, "avera"),
        ("avera:organic_mana", 400, 0, "avera"),
    ]:
        add("burn_" + fuel, fuel + "@1", "", -fe, 0, mod)
        if hu:
            add("heat_" + fuel, fuel + "@1", "ashes@1" if fuel == "minecraft:coal" else "", 0, -hu, mod)
    add("gasification", "coal_dust@1,minecraft:water@100", "ecera:water_gas@1000", 4000, 0, "ecera")
    for gas, mb in [("water_gas", 1200), ("natural_gas", 300)]:
        for feed in ["iron_dust", "minecraft:iron_ingot", "crushed_iron"]:
            add(
                gas + "_" + feed,
                feed + "@1,ecera:" + gas + "@" + str(mb),
                "steel_ingot@1,slag@1",
                0,
                mb,
                "ecera",
            )
    for nutrient in ["minecraft:bone_meal", "fertilizer", "minecraft:rotten_flesh"]:
        add(
            "incubate_" + nutrient,
            nutrient + "@1,minecraft:water@100",
            "ecera:culture_medium@100",
            800,
            0,
            "ecera",
        )
    add("food_ferment", "minecraft:apple@1,ecera:culture_medium@50", "biogas@120", 800, 0, "ecera")
    add(
        "mana_split",
        "avera:organic_mana@200",
        "avera:inorganic_mana@80,hydrogen@100,oxygen@50",
        25600,
        0,
        "avera",
    )
    add("mana_ferment", "avera:organic_mana@400", "biogas@1600,fertilizer@1", 0, 4000, "avera")
    for r in rows(era / "Cultivera/src/datagen/catalog/samples.csv", ","):
        if r["id"].startswith("minecraft:"):
            add(
                "grow_" + r["id"],
                "minecraft:water@250",
                r["id"] + "@1",
                int(r["fe_per_tick"]) * 300,
                0,
                "cvera",
            )
    return out


def scan(flows, mode):
    """LP searches nonnegative production vectors for energy or matter surplus.

    Net expensive stocks must not decline. Air compression is paid. Water
    and solar distillate are the only free external flows. Permit FE purchases
    in the second test only. Volumes and FE use scaled rows for conditioning.
    """
    items = sorted(set().union(*(r.delta.keys() for r in flows)) - {WATER, "distilled_water"})
    M = np.array(
        [[r.delta.get(k, 0) for r in flows] for k in items]
        + [[-r.hu for r in flows], [-r.cost(mode) for r in flows]],
        dtype=float,
    )
    N = M / np.maximum(abs(M).max(axis=1, keepdims=True), 1)
    # Distinguish water electrolysis and legitimate cultivation from extraction
    # of metals, sulfur, fuels, salts and reagents without a material feed.
    baskets = {
        "metal": [
            "slag",
            "small_gold_dust",
            "iron_dust",
            "copper_dust",
            "steel_ingot",
            *(["steel_dust"] if "steel_dust" in items else []),
            "coal_dust",
            "mineral_salt",
            "sulfur_dust",
            "small_sulfur_dust",
        ],
        "acid": [
            ACID,
            "sulfur_dioxide",
            "sulfur_trioxide",
            "sodium_sulfate_dust",
            "sodium_silicate_solution",
            "hydrochloric_acid",
            "gypsum_dust",
            "hydrolysate",
            "sodium_hydroxide",
            "chlorine",
            "sodium_chloride_solution",
        ],
    }

    def solve(objective, buy=False):
        active = N[:-1] if buy else N
        limit = np.vstack([-active, np.ones(len(flows))])
        b = np.zeros(len(limit))
        b[-1] = 1
        res = linprog(
            -objective,
            A_ub=limit,
            b_ub=b,
            method="highs",
            options={"primal_feasibility_tolerance": 1e-9, "dual_feasibility_tolerance": 1e-9},
        )
        assert res.success, res.message
        if -res.fun < 1e-8:
            return {}
        assert (active @ res.x).min() >= -2e-8
        # Normalize a witness to one execution of its least frequent step.
        unit = min(res.x[res.x > 1e-9])
        return {x.name: round(res.x[j] / unit, 8) for j, x in enumerate(flows) if res.x[j] > 1e-9}

    report = {"power": solve(N[-1]), "free_goods": solve(N[:-2].sum(axis=0))}
    baskets["sulfuric"] = [ACID]
    for label, basket in baskets.items():
        report[label] = solve(N[[i for i, k in enumerate(items) if k in basket]].sum(axis=0), True)
    return report


def ledgers():
    """Expand each route to its actual net starting materials. Leave unrelated
    raw materials at the gate and retain, but never monetize, coproducts."""
    recipes = plan()
    extras = [
        flow("air", {}, {"air": 1000}, 2400),
        flow("oxygen", {WATER: 40}, {"oxygen": 20, "hydrogen": 40}, 25600),
        flow("sulfur", {"minecraft:gunpowder": 1}, {"sulfur_dust": 1}, 2400),
        flow(
            "alkali",
            {"mineral_salt": 2, WATER: 500},
            {"sodium_hydroxide": 500, "hydrogen": 250, "chlorine": 250},
            65280,
        ),
    ]
    by_name = {**recipes, **{r.name: r for r in extras}}
    src = {
        "air": "air",
        "oxygen": "oxygen",
        "sulfur_dust": "sulfur",
        "sodium_hydroxide": "alkali",
        "sulfur_dioxide": "A1",
        "sulfur_trioxide": "A3",
        ACID: "A6",
        "silicon_dioxide_dust": "B3",
        "gypsum_dust": "C4",
        "construction_foam": "C5",
        "hydrochloric_acid": "D1",
        "sodium_silicate_solution": "E1",
        "precipitated_silica": "E2",
        "reinforced_rubber": "E3",
        "hydrolysate": "F2",
        "kelp_extract": "G1",
        "ecera:culture_medium": "F4",
    }

    def expand(steps):
        net = Counter()
        costs = Counter()
        for name, count in steps.items():
            r = by_name[name]
            net.update({k: v * count for k, v in r.delta.items()})
            costs.update({mode: r.cost(mode) * count for mode in ("normal", "single", "pair")})
        for k in list(net):
            if net[k] < 0 and k in src:
                supplier = src[k]
                supply = expand({supplier: -net[k] / by_name[supplier].delta[k]})
                net.update(supply["net"])
                costs.update(supply["costs"])
        return dict(net={k: round(v, 6) for k, v in net.items() if abs(v) > 1e-7}, costs=dict(costs))

    lines = {k: expand({k: 1}) for k in recipes}
    # The alkali and chlorine come from the same brine batch. Only hydrogen remains.
    assert lines["G2"]["net"] == {
        "minecraft:dried_kelp": -8, "minecraft:gunpowder": -0.5, "mineral_salt": -0.8,
        WATER: -200, "distilled_water": -100, "hydrogen": 100, "iodine": 4,
    }
    assert lines["G2"]["costs"]["normal"] == 61_112
    routes = {}
    for a in ("A1", "A2"):
        for b in ("A3", "A4"):
            for c in ("A5", "A6", "A7"):
                tag = "/".join([a, b, c])
                measures = expand({a: 5, b: 5, c: 5})
                assert measures["net"][ACID] == 1000 and measures["net"]["minecraft:gunpowder"] == -5
                assert not (
                    {"sulfur_dioxide", "sulfur_trioxide", "sulfur_dust"} & measures["net"].keys()
                )
                routes[tag] = measures
    assert recipes["A6"].delta[ACID] == recipes["A5"].delta[ACID] == 200
    for k, r in recipes.items():
        if k.startswith("A"):
            assert (
                sum(r.delta[i] for i in ("sulfur_dioxide", "sulfur_trioxide", ACID))
                == -200 * r.delta["sulfur_dust"]
            )
        if k in ("D1", "D3", "E2", "C3", "C4"):
            assert -r.delta[ACID] == 200 * r.delta["sodium_sulfate_dust"] + 100 * r.delta["gypsum_dust"]
        if k[0] in "EF" and k != "F7":
            assert not any(x in lines[k]["net"] for x in ("sodium_hydroxide", ACID) if r.delta[x] < 0)
    diff = recipes["C7"].delta.copy()
    diff.update(recipes["C8"].delta)
    assert not any(diff.values())
    for k in ("C2", "E4", "E5", "B4", "B5", "B6"):
        assert sum(x for x in recipes[k].delta.values() if x > 0) == (8 if k.startswith("B") else 1)
    for k in ("F2", "F3", "F4", "F5", "F6"):
        assert lines[k]["net"]["plant_ball"] < 0
    return {"lines": lines, "routes": routes}


def witnesses(flows):
    """Integer batch witnesses, with no LP rounding or byproduct sale."""
    index = {r.name.split("chemical_reaction/")[-1]: r for r in flows}

    def total(steps):
        material_net = Counter()
        energy = 0
        heat = 0
        for name, times in steps.items():
            edge = index[name]
            material_net.update({k: v * times for k, v in edge.delta.items()})
            energy += edge.fe * times
            heat += edge.hu * times
        return {"FE": -energy, "HU": -heat, "net": {k: v for k, v in material_net.items() if v}}

    iron = "macerator/ingots_steel_to_iron_dust"
    spin = "centrifuge/slag_to_small_gold_dust"
    gas = total(
        {
            "water_gas_iron_dust": 1,
            iron: 1,
            spin: 1,
            "gasification": 5,
            "burn_ecera:water_gas": 3800,
            "resistor": 120,
        }
    )
    assert gas == {"FE": 29084, "HU": 0, "net": {WATER: -500, "small_gold_dust": 1}}, gas
    acid = total(
        {
            "water_gas_iron_dust": 30,
            "blast_furnace/dusts_iron_air_to_steel_ingot": 2,
            iron: 32,
            spin: 32,
            "gasification": 152,
            "resistor": 4400,
            "compress": 12,
            "water_split": 35,
            "fischer_tropsch_creosote": 2,
            "hydrodesulfurization_coking": 4,
            "burn_ecera:water_gas": 114000,
            "burn_coke": 16,
            "A1": 4,
            "A4": 4,
            "A5": 4,
        }
    )
    assert acid == {
        "FE": 35728,
        "HU": 0,
        "net": {
            WATER: -16600,
            "distilled_water": -800,
            "oxygen": 300,
            ACID: 800,
            "hot_water": 1000,
            "small_gold_dust": 32,
        },
    }, acid
    potato = total(
        {
            "grow_minecraft:potato": 24,
            "macerator/potato_to_bio_chaff": 3,
            "can_biomass": 3,
            "ferment": 6,
            "heat_biogas": 60000,
            "superheat": 7600,
            "high_turbine": 760,
            "steam_turbine": 684,
        }
    )
    assert potato == {
        "FE": 252400,
        "HU": 0,
        "net": {WATER: -9000, "distilled_water": -6156, "fertilizer": 6},
    }, potato
    gunpowder = total({"wet_gunpowder": 1, "extractor/gunpowder_to_sulfur_dust": 3})
    assert gunpowder["net"]["sulfur_dust"] == 2 and gunpowder["FE"] == -11040
    return dict(gas=gas, acid=acid, potato=potato, gunpowder=gunpowder)


def steel_recycling():
    routes = [
        flow("grind_steel", {"steel_ingot": 1}, {"steel_dust": 1}, 2400),
        flow("grind_plate", {"steel_plate": 1}, {"steel_dust": 1}, 2400),
        flow("grind_dense", {"dense_steel_plate": 1}, {"steel_dust": 9}, 2400),
        flow("grind_cases", {"steel_casing": 2}, {"steel_dust": 1}, 2400),
        flow("resmelt", {"steel_dust": 1}, {"steel_ingot": 1}, 1200),
        flow("block_cut", {"steel_block": 1}, {"steel_plate": 9}),
        flow("unpack", {"steel_block": 1}, {"steel_ingot": 9}),
    ]
    weights = {"steel_ingot": 2, "steel_plate": 2, "dense_steel_plate": 18,
               "steel_casing": 1, "steel_block": 18, "steel_dust": 2}
    for r in routes:
        assert sum(weights[k] * n for k, n in r.delta.items()) == 0
    return routes


def uses(catalog):
    proposed = (
        "sulfur_dioxide sulfur_trioxide sulfuric_acid hydrochloric_acid "
        "sodium_silicate_solution hydrolysate gypsum_dust gypsum_block gypsum_board "
        "sodium_sulfate_dust precipitated_silica reinforced_rubber boiler_descaler steel_dust kelp_extract"
    ).split()
    routes = list(catalog.values()) + steel_recycling()
    assert [r.name for r in catalog.values() if r.mods] == ["F4", "F6"]
    assert all(r.mods == ("ecera",) for r in catalog.values() if r.mods)
    outputs = {}
    for k in proposed:
        sources = [r.name for r in routes if r.delta.get(k, 0) > 0 and not r.mods]
        consumers = [r.name for r in routes if r.delta.get(k, 0) < 0 and not r.mods]
        assert sources
        outputs[k] = dict(sources=sources, consumers=consumers)
    assert {k for k, v in outputs.items() if not v["consumers"]} == {"gypsum_board", "boiler_descaler"}
    return outputs


def audit(era):
    catalog = plan()
    current = chemistry(era) + edges(era)
    # Check the registry inputs and outputs separately, including 800 mB circulating stock.
    registry = {row["id"]: row for row in rows(SPEC / "chemical-reaction-recipes.tsv")}
    added = {}
    for row in rows(DOC / "recipes.tsv"):
        code, title, tier, t, p, mods, fi, ii, fo, io, stem = row.values()
        if tier == "craft":
            continue
        rid = "mhera:chemical_reaction/" + stem
        data = registry[rid]
        for field, ref in zip(("fluid_inputs", "item_inputs", "fluid_outputs", "item_outputs"),
                              (fi, ii, fo, io)):
            assert material(parts(data[field])) == material(parts(ref)), (code, field)
        r = next(r for r in current if r.name == rid)
        assert replace(r, name=code) == catalog[code], code
        added[rid] = code
    assert len(added) == 38
    steel = [r for r in current if r.name.endswith("_to_steel_dust")
             or r.name in ("resmelt", "block_cut", "unpack")]
    assert len(steel) == 7
    for expected in steel_recycling():
        assert sum(r.delta == expected.delta and r.fe == expected.fe for r in steel) == 1
    assert not any(r.delta.get("iron_dust", 0) > 0 and
                   any(k.startswith("steel_") and v < 0 for k,v in r.delta.items()) for r in current)
    # Reconstruct the previous two exploits for regression comparisons only.
    rates = {**dict.fromkeys(("carrot", "beetroot", "potato"), 672),
             **dict.fromkeys(("beetroot_seeds", "melon_seeds", "pumpkin_seeds", "melon_slice"), 336),
             "pumpkin": 1344}
    costs = {"grow_minecraft:" + k: 300 * v for k, v in rates.items()}
    assert {r.name: r.fe for r in current if r.name in costs} == costs
    old = [replace(r, fe=costs[r.name] * 6 // 7) if r.name in costs else r
           for r in current if r.name not in added and r not in steel]
    old.append(flow("macerator/ingots_steel_to_iron_dust", {"steel_ingot":1}, {"iron_dust":1}, 2400))
    released = current + [r for r in catalog.values() if r.tier == "craft"]
    sugar = next(r for r in old if r.name == "mhera:chemical_reaction/sugar_fermentation")
    assert sugar.delta == {"minecraft:sugar": -8, WATER: -1000, "ethanol": 160}
    assert 160 * 96 - sugar.fe == 3840
    checks = []
    for name, mods in [
        ("主模组", []),
        ("环保", ["ecera"]),
        ("农厨", ["cvera"]),
        ("冒险", ["avera"]),
        ("环保和农厨", ["ecera", "cvera"]),
        ("环保和冒险", ["ecera", "avera"]),
        ("农厨和冒险", ["cvera", "avera"]),
        ("全联动", ["ecera", "cvera", "avera"]),
    ]:
        for fix in ["旧版", "叠加", "改用钢粉", "两项修订"]:
            if fix == "两项修订":
                recipes = released
            else:
                recipes = old + ([] if fix == "旧版" else list(catalog.values()))
                if fix == "改用钢粉":
                    recipes = [r for r in recipes if not r.name.endswith("ingots_steel_to_iron_dust")]
                    recipes.extend(steel)
            recipes = [r for r in recipes if set(r.mods) <= set(mods)]
            for mode in ["normal", "pair", "floor"]:
                row = scan(recipes, mode)
                checks.append(dict(group=name, stage=fix, mode=mode, count=len(recipes), **row))
    examples = witnesses(old + list(catalog.values()))
    examples["new_potato_fe"] = examples["potato"]["FE"] - 24 * 300 * (rates["potato"] - 576)
    assert examples["new_potato_fe"] == -438800
    assert sum(bool(r["sulfuric"]) for r in checks if r["stage"] == "叠加") == 18
    assert sum(bool(r["power"]) for r in checks if r["stage"] == "改用钢粉") == 12
    return checks, examples


if __name__ == "__main__":
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--era", type=Path, required=True)
    p.add_argument("--json", type=Path)
    args = p.parse_args()
    results = ledgers()
    results["uses"] = uses(plan())
    checks, results["examples"] = audit(args.era)
    print(results["examples"])
    results["checks"] = checks
    issues = ("power", "free_goods", "metal", "acid", "sulfuric")
    assert len(checks) == 96
    failed = [
        (r["group"], r["mode"], k) for r in checks if r["stage"] == "两项修订" for k in issues if r[k]
    ]
    for k, v in results["lines"].items():
        print(k, "FE", round(v["costs"]["normal"], 2), dict(v["net"]))
    for k, v in results["routes"].items():
        print(k, "FE", v["costs"], dict(v["net"]))
    for r in checks:
        print(
            *(r[k] for k in ("group", "stage", "mode", "count")),
            *[k for k in ("power", "free_goods", "metal", "acid", "sulfuric") if r[k]],
        )
    if args.json:
        args.json.write_text(json.dumps(results, ensure_ascii=False, indent=2), encoding="utf-8")
    if failed:
        raise SystemExit(f"两项修订后仍存在循环风险 {failed}")
