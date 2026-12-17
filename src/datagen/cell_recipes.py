"""Crafting data for basic and universal cells, with native content and remainder checks."""

import csv
from common_tags import common_tag_for


WATER_CELLS = ["mhera:basic_water_cell", "mhera:water_cell", "mhera:empty_cell", "mhera:fluid_cell"]
LAVA_CELLS = ["mhera:basic_lava_cell", "mhera:lava_cell", "mhera:empty_cell", "mhera:fluid_cell"]
COOLANT_CELLS = ["mhera:coolant_cell", "mhera:fluid_cell"]
CHEMICAL_SHELLS = {"mhera:bio_cell", "mhera:hydrated_coal_cell", "mhera:near_depleted_uranium"}
WATER_REAGENTS = {"mhera:coal_fuel_dust", "mhera:heavy_water_bucket"}
RECOVERABLE = (
    "water_cell", "lava_cell", "air_cell", "biogas_cell",
    "biomass_cell", "construction_foam_cell", "coolant_cell", "creosote_cell",
    "deuterium_cell", "tritium_cell", "superheavy_water_cell", "fusion_fuel_cell",
    "distilled_water_cell", "ethanol_cell", "fertilizer_slurry_cell", "heavy_water_cell", "hot_coolant_cell",
    "hot_water_cell", "hydrogen_cell", "organic_herbicide_cell", "oxygen_cell",
    "pahoehoe_lava_cell", "sodium_chlorate_solution_cell", "sodium_chloride_solution_cell",
    "steam_cell", "superheated_steam_cell", "uu_matter_cell",
    "brine_cell", "sodium_hydroxide_cell", "chlorine_cell",
    "sulfur_dioxide_cell", "sulfur_trioxide_cell", "sulfuric_acid_cell",
    "hydrochloric_acid_cell", "sodium_silicate_solution_cell", "hydrolysate_cell",
    "electrolyzed_water_cell",
    "hydration_cell", "bio_cell", "hydrated_coal_cell", "biofuel_cell", "coalfuel_cell",
)
FLUID_TANKS = ("tank", "bronze_tank", "iron_tank", "steel_tank", "iridium_tank")


def cell_recipe(recipe, modern):
    """Attach the cell rules to the vanilla layouts that use liquid or an empty shell."""
    if recipe.get("type") not in ("minecraft:crafting_shaped", "minecraft:crafting_shapeless"):
        return recipe
    result = recipe["result"]
    output = result.get("id", result.get("item"))
    replacements = {}
    rule = recipe.get("cell_use")
    if output in CHEMICAL_SHELLS:
        replacements["mhera:empty_cell"] = "mhera:fluid_cell"
    if output in ("mhera:water_cell", "mhera:lava_cell") and rule is None:
        replacements["mhera:empty_cell"] = "mhera:fluid_cell"
        rule = "fill"
    if output in WATER_REAGENTS:
        replacements["mhera:water_cell"] = "#mhera:crafting/water_cells"
        rule = "water"
    elif output == "mhera:heatpack":
        replacements["mhera:lava_cell"] = "#mhera:crafting/lava_cells"
        rule = "lava"
    elif output == "mhera:hydration_cell" and rule is None:
        replacements["mhera:water_cell"] = "#mhera:crafting/universal_water_cells"
        rule = "bind_water"
    elif output == "mhera:reactor_coolant_cell":
        rule = "coolant"

    def ingredient(entry):
        nonlocal rule
        name = entry if isinstance(entry, str) else entry.get("item")
        if name is None:
            return entry
        name = replacements.get(name, name)
        if rule is None and name in ("mhera:empty_cell", "mhera:fluid_cell"):
            rule = "empty"
        if modern:
            return name
        return {"tag": name[1:]} if name.startswith("#") else {"item": name}

    if "key" in recipe:
        recipe["key"] = {symbol: ingredient(value) for symbol, value in recipe["key"].items()}
    else:
        recipe["ingredients"] = [ingredient(value) for value in recipe["ingredients"]]
    if rule is not None:
        recipe["type"] = recipe["type"].replace("minecraft:crafting_", "mhera:cell_")
        recipe["cell_use"] = rule
    return recipe


def expand_liquid_choices(choices):
    """The measured recipe book lists older cell IDs; named cells carry the same fluids."""
    for bucket, cells in (
        ("minecraft:water_bucket", WATER_CELLS),
        ("minecraft:lava_bucket", LAVA_CELLS),
        ("mhera:coolant_bucket", COOLANT_CELLS),
    ):
        if bucket in choices and "mhera:fluid_cell" in choices:
            return list(dict.fromkeys([*choices, *cells]))
    return choices


def generate_cell_recipes(repo, forge, modern, write):
    recipe_dir = "recipes" if forge else "recipe"
    tags = "items" if forge else "item"
    ns = "forge" if forge else "c"
    for name, values in {
        "water_cells": WATER_CELLS, "lava_cells": LAVA_CELLS,
        "universal_water_cells": ["mhera:fluid_cell", "mhera:water_cell"],
    }.items():
        write(f"data/mhera/tags/{tags}/crafting/{name}", {"replace": False, "values": values})

    def to_ingredient(entry):
        if modern:
            return entry
        return {"tag": entry[1:]} if entry.startswith("#") else {"item": entry}

    def craft(name, inputs, result, use, preview_fluid=None):
        ingredients = [to_ingredient(entry) for entry in inputs]
        recipe = {
            "type": "mhera:cell_shapeless", "cell_use": use, "ingredients": ingredients, "result": result,
        }
        if preview_fluid:
            recipe["cell_preview_fluid"] = preview_fluid
        write(f"data/mhera/{recipe_dir}/cells/{name}", recipe)

    def stack(path):
        return {"item" if forge else "id": "mhera:" + path, "count": 1}

    for liquid in ("water", "lava"):
        bucket_input = common_tag_for("minecraft:" + liquid + "_bucket", forge)
        craft("basic_" + liquid, ["mhera:empty_cell", bucket_input],
              stack("basic_" + liquid + "_cell"), "fill")
    with (repo / "spec/registry/industrial-fluids.tsv").open(encoding="utf-8") as source:
        for definition in csv.DictReader(source, delimiter="\t"):
            fluid = definition["path"]
            craft("fill_" + fluid, ["mhera:fluid_cell", f"#{ns}:buckets/{fluid}"], stack(fluid + "_cell"), "fill")
    for path in ("empty_cell", "basic_water_cell", "basic_lava_cell", "fluid_cell", *RECOVERABLE):
        shell = "empty_cell" if path in ("empty_cell", "basic_water_cell", "basic_lava_cell") else "fluid_cell"
        craft("recover_" + path, ["mhera:" + path], stack(shell), "recover")
    for path in FLUID_TANKS:
        write(f"data/mhera/{recipe_dir}/tanks/empty_{path}", {
            "type": "mhera:cell_shapeless",
            "cell_use": "empty_tank",
            "ingredients": [to_ingredient("mhera:" + path)],
            "result": stack(path),
        })
