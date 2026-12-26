"""Emit resources for registered industrial families using the artist's face and icon inventory."""
from cell_recipes import expand_liquid_choices
from common_tags import common_tag_for, common_tag_for_set

import csv
import json
from pathlib import Path

# Rotate the pail and its contents together. Keep the generated item grip and scale.
INVERTED_BUCKET_DISPLAY = {
    "gui": {"rotation": [0, 0, 180]},
    "ground": {"rotation": [0, 0, 180], "translation": [0, 2, 0], "scale": [0.5] * 3},
    "fixed": {"rotation": [0, 180, 180]},
    "head": {"rotation": [0, 180, 180], "translation": [0, 13, 7]},
    "thirdperson_righthand": {"rotation": [0, 0, 180], "translation": [0, 3, 1], "scale": [0.55] * 3},
    "firstperson_righthand": {"rotation": [0, -90, -155], "translation": [1.13, 3.2, 1.13], "scale": [0.68] * 3},
}


def quantum_saber_models(path, modern, write, checked, model):
    active = path+"_active"
    # Local +Y follows the blade. Mirror both hand rotations around the same grip.
    display = {
        f"{view}_{hand}hand": {"rotation": [0, -90 * side, angle * side],
                              "translation": translation, "scale": [scale] * 3}
        for hand, side in (("right", 1), ("left", -1))
        for view, angle, translation, scale in (
            ("firstperson", -17, [-0.4, 4.8, -0.55], 0.65),
            ("thirdperson", -18, [0, 5.4, 2.85], 0.96),
        )
    }
    display.update({
        "ground": {"rotation": [0, 0, -75], "translation": [0, 3, 0], "scale": [0.55] * 3},
        "fixed": {"rotation": [0, 0, -45], "scale": [0.76] * 3},
        "head": {"translation": [0, 13, 0], "scale": [0.7] * 3},
    })
    def saber_model(lit):
        icon = active if lit else path
        gui = {"rotation": [0, 0, -45], "translation": [-1, -1, 0] if lit else [6, 6, 0],
               "scale": [0.83 if lit else 1.36] * 3}
        result = {"textures": {"particle": checked(f"items/tool/electric/{icon}")}, "display": {**display, "gui": gui}}
        if not modern:
            result["parent"] = "builtin/entity"
        return result

    base = saber_model(False)
    model(f"item/{active}", saber_model(True))
    if modern:
        def special(icon):
            return {"type": "minecraft:special", "base": f"mhera:item/{icon}",
                    "model": {"type": "mhera:quantum_saber"}}
        definition = {"type": "minecraft:condition", "property": "minecraft:has_component",
                      "component": "mhera:saber_active", "on_true": special(active), "on_false": special(path)}
        write("assets/mhera/items/" + path, {"model": definition})
    else:
        base["overrides"] = [{"predicate": {"mhera:saber_active": 1}, "model": f"mhera:item/{active}"}]
    model("item/" + path, base)


def sprite_model(name, texture, handheld):
    parent = "minecraft:item/handheld" if handheld else "minecraft:item/generated"
    result = {"parent": parent, "textures": {"layer0": texture}}
    if name == "rubber_bark_blade":
        result["display"] = {
            "firstperson_" + hand: {
                "rotation": [0, -90 * sign, 25 * sign],
                "translation": [-0.8, 3.7, 0.2], "scale": [0.48] * 3,
            }
            for hand, sign in (("righthand", 1), ("lefthand", -1))
        }
    if name in ("wrench", "electric_wrench", "forge_hammer"):
        # The grips run down the middle of these sprites. Bring both jaws or
        # striking faces inside the viewport and seat the straight grip in hand.
        display = {}
        for hand, sign in (("righthand", 1), ("lefthand", -1)):
            display["firstperson_" + hand] = {
                "rotation": [0, -85 * sign, 12 * sign],
                "translation": [-1.75, 4.5, -0.75], "scale": [0.52, 0.52, 0.52],
            }
            display["thirdperson_" + hand] = {
                "rotation": [0, -90 * sign, 10 * sign],
                "translation": [0, 4, 0.5], "scale": [0.8, 0.8, 0.8],
            }
        result["display"] = display
    return result


def transparent_tank_model(side_tex, top_tex, bottom_tex):
    """3D cutout block model for fluid storage tanks with recessed viewing panes on all 4 sides."""
    return {
        "parent": "minecraft:block/block",
        "render_type": "minecraft:cutout",
        "textures": {
            "particle": side_tex,
            "side": side_tex,
            "top": top_tex,
            "bottom": bottom_tex,
        },
        "elements": [
            {
                "from": [0, 0, 0],
                "to": [16, 2, 16],
                "faces": {
                    "down": {"texture": "#bottom", "uv": [0, 0, 16, 16], "cullface": "down"},
                    "up": {"texture": "#bottom", "uv": [0, 0, 16, 16]},
                    "north": {"texture": "#side", "uv": [0, 14, 16, 16]},
                    "south": {"texture": "#side", "uv": [0, 14, 16, 16]},
                    "west": {"texture": "#side", "uv": [0, 14, 16, 16]},
                    "east": {"texture": "#side", "uv": [0, 14, 16, 16]},
                },
            },
            {
                "from": [0, 14, 0],
                "to": [16, 16, 16],
                "faces": {
                    "up": {"texture": "#top", "uv": [0, 0, 16, 16], "cullface": "up"},
                    "down": {"texture": "#top", "uv": [0, 0, 16, 16]},
                    "north": {"texture": "#side", "uv": [0, 0, 16, 2]},
                    "south": {"texture": "#side", "uv": [0, 0, 16, 2]},
                    "west": {"texture": "#side", "uv": [0, 0, 16, 2]},
                    "east": {"texture": "#side", "uv": [0, 0, 16, 2]},
                },
            },
            {
                "from": [0, 2, 0],
                "to": [2, 14, 2],
                "faces": {
                    "north": {"texture": "#side", "uv": [14, 2, 16, 14]},
                    "south": {"texture": "#side", "uv": [0, 2, 2, 14]},
                    "west": {"texture": "#side", "uv": [0, 2, 2, 14]},
                    "east": {"texture": "#side", "uv": [14, 2, 16, 14]},
                },
            },
            {
                "from": [14, 2, 0],
                "to": [16, 14, 2],
                "faces": {
                    "north": {"texture": "#side", "uv": [0, 2, 2, 14]},
                    "south": {"texture": "#side", "uv": [14, 2, 16, 14]},
                    "west": {"texture": "#side", "uv": [0, 2, 2, 14]},
                    "east": {"texture": "#side", "uv": [14, 2, 16, 14]},
                },
            },
            {
                "from": [0, 2, 14],
                "to": [2, 14, 16],
                "faces": {
                    "north": {"texture": "#side", "uv": [14, 2, 16, 14]},
                    "south": {"texture": "#side", "uv": [0, 2, 2, 14]},
                    "west": {"texture": "#side", "uv": [14, 2, 16, 14]},
                    "east": {"texture": "#side", "uv": [0, 2, 2, 14]},
                },
            },
            {
                "from": [14, 2, 14],
                "to": [16, 14, 16],
                "faces": {
                    "north": {"texture": "#side", "uv": [0, 2, 2, 14]},
                    "south": {"texture": "#side", "uv": [14, 2, 16, 14]},
                    "west": {"texture": "#side", "uv": [14, 2, 16, 14]},
                    "east": {"texture": "#side", "uv": [0, 2, 2, 14]},
                },
            },
            {
                "from": [2, 2, 0.5],
                "to": [14, 14, 15.5],
                "faces": {
                    "north": {"texture": "#side", "uv": [2, 2, 14, 14]},
                    "south": {"texture": "#side", "uv": [2, 2, 14, 14]},
                },
            },
            {
                "from": [0.5, 2, 2],
                "to": [15.5, 14, 14],
                "faces": {
                    "west": {"texture": "#side", "uv": [2, 2, 14, 14]},
                    "east": {"texture": "#side", "uv": [2, 2, 14, 14]},
                },
            },
        ],
    }


def generate(repo, out, target, write):
    source = Path(__file__).resolve().parent
    forge = target.startswith("forge-")
    modern = target.startswith("neoforge-26.")
    assets = repo / "assets/mhera/textures"
    with (repo / "assets/REGISTRY-ART-CATALOG.csv").open(encoding="utf-8") as stream:
        art = {row["registry_id"].split(":")[1]: row for row in csv.DictReader(stream)}
    with (source / "machine-surfaces.tsv").open(encoding="utf-8") as stream:
        textures = {(row.pop("id"), row.pop("state")): row for row in csv.DictReader(stream, delimiter="\t")}
    blocks, items = {}, {}
    for file in sorted((source / "families").glob("*.json")):
        family = json.loads(file.read_text())
        if "targets" in family and target not in family["targets"]:
            continue
        blocks.update(family.get("blocks", {}))
        items.update(family.get("items", {}))
    def checked(path):
        if not (assets / (path + ".png")).is_file():
            raise ValueError(f"Missing registered item or face sprite: {path}")
        return "mhera:" + path

    def model(name, data):
        write("assets/mhera/models/" + name, data)

    def item_definition(name):
        if modern:
            write("assets/mhera/items/" + name, {"model": {"type": "minecraft:model", "model": "mhera:item/" + name}})

    for name, entry in items.items():
        if entry.get("customModel"):
            continue
        if name == "quantum_saber":
            quantum_saber_models(name, modern, write, checked, model)
            continue
        sprite = entry.get("texture")
        if not sprite:
            choices = art[name]["user_redraw_png_paths"].split(" | ")
            icons = [p.split("/textures/")[1][:-4] for p in choices if "/textures/items/" in p]
            sprite = next((p for p in icons if p.rsplit("/", 1)[-1] in (name, name + "_0")), None)
            if not sprite and icons:
                sprite = icons[0]
        if not sprite:
            raise ValueError(f"Choose an artwork path for {name}")
        item_model = sprite_model(name, checked(sprite), entry.get("handheld"))
        if shell := entry.get("shell"):
            item_model["textures"] = {"layer0": checked(shell), "layer1": checked(sprite)}
        parent = item_model["parent"]
        if name in ("quantum_helmet", "quantum_chestplate", "quantum_leggings", "quantum_boots"):
            charged = "mhera:item/" + name + "_charged"
            model("item/" + name + "_charged", {"parent": parent, "textures": {
                "layer0": checked(sprite), "layer1": checked(sprite + "_overlay")}})
            if modern:
                write("assets/mhera/items/" + name, {"model": {
                    "type": "minecraft:condition", "property": "mhera:quantum_charged",
                    "on_true": {"type": "minecraft:model", "model": charged},
                    "on_false": {"type": "minecraft:model", "model": "mhera:item/" + name}}})
            else:
                item_model["overrides"] = [{"predicate": {"mhera:quantum_charged": 1}, "model": charged}]
        elif name == "nano_saber":
            active = "mhera:item/nano_saber_active"
            model("item/nano_saber_active", {"parent": parent, "textures": {
                "layer0": checked("items/tool/electric/nano_saber/active_1")}})
            if modern:
                write("assets/mhera/items/nano_saber", {"model": {
                    "type": "minecraft:condition", "property": "minecraft:has_component",
                    "component": "mhera:saber_active",
                    "on_true": {"type": "minecraft:model", "model": active},
                    "on_false": {"type": "minecraft:model", "model": "mhera:item/nano_saber"}}})
            else:
                item_model["overrides"] = [{"predicate": {"mhera:saber_active": 1}, "model": active}]
        else:
            item_definition(name)
        model("item/" + name, item_model)

    rot = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270},
           "up": {"x": 270}, "down": {"x": 90}}
    if "jetpack_attachment_plate" in items:
        path = "recipes" if forge else "recipe"
        write("data/mhera/" + path + "/jetpack_attachment",
              {"type": "mhera:jetpack_attachment", "category": "equipment"})
    if "scrap_box" in items:
        path = "loot_tables" if forge else "loot_table"
        table = json.loads((source / "scrap-box-loot.json").read_text())
        write("data/mhera/" + path + "/gameplay/scrap_box", table)
    for name, entry in blocks.items():
        if entry.get("customModel"):
            continue
        normal = entry.get("faces") or textures.get((name, "off"))
        if not normal and entry.get("texture"):
            normal = dict.fromkeys(("down","up","north","south","west","east"), entry["texture"])
        if not normal:
            raise ValueError(f"Missing authored block faces for {name}")
        lit = dict(normal)
        lit.update(entry.get("activeFaces") or textures.get((name, "on"), {}))
        variants = {}
        facing = entry.get("facing", "none")
        directions = {key: val for key, val in rot.items() if facing in ("six", "all") or key not in ("up","down")}
        for active in (False, True) if entry.get("active") else (False,):
            model_name = name + ("_active" if active else "")
            faces = {side: checked(path) for side, path in (lit if active else normal).items()}
            if entry.get("transparentTank"):
                model("block/" + model_name, transparent_tank_model(faces["north"], faces["up"], faces["down"]))
            else:
                faces["particle"] = faces["north"]
                model("block/" + model_name, {"parent":"minecraft:block/cube", "textures":faces})
            for side, rotation in (directions.items() if facing != "none" else [("", {})]):
                props = (["facing=" + side] if side else []) + (["active=" + str(active).lower()] if entry.get("active") else [])
                variants[",".join(props)] = {"model": "mhera:block/" + model_name, **rotation}
        if name == "coke_kiln":
            pieces = [{"when": dict(term.split("=") for term in state.split(",")), "apply": part}
                      for state, part in variants.items()]
            for side, rotation in directions.items():
                pieces.append({"when": {"facing": side, "formed": "true"},
                               "apply": {"model": "mhera:block/coke_kiln_frame", **rotation}})
            write("assets/mhera/blockstates/" + name, {"multipart": pieces})
        else:
            write("assets/mhera/blockstates/" + name, {"variants": variants})
        if entry.get("worldBlockOnly"):
            continue
        model("item/" + name, {"parent": "mhera:block/" + name})
        item_definition(name)
        path = "loot_tables" if forge else "loot_table"
        drop = entry.get("drop", name)
        loot = {"type":"minecraft:item","name":"mhera:" + drop}
        if name in ("lv_transformer","mv_transformer","hv_transformer","ev_transformer"):
            if forge:
                loot["functions"]=[{"function":"minecraft:copy_nbt","source":"block_entity","ops":[
                    {"source":"refund_fe","target":"BlockEntityTag.refund_fe","op":"replace"}]}]
            else:
                loot["functions"]=[{"function":"minecraft:copy_components","source":"block_entity",
                                     "include":["minecraft:custom_data","minecraft:max_stack_size"]}]
        if entry.get("portable"):
            if forge:
                ops = [{"source":"Items","target":"BlockEntityTag.Items","op":"replace"}]
                if entry.get("ownerLocked"):
                    ops.append({"source":"owner","target":"BlockEntityTag.owner","op":"replace"})
                loot["functions"] = [{"function":"minecraft:copy_nbt","source":"block_entity", "ops":ops}]
            else:
                components = ["minecraft:container"]
                if entry.get("ownerLocked"):
                    components.append("minecraft:custom_data")
                loot["functions"] = [{"function":"minecraft:copy_components","source":"block_entity",
                                      "include":components}]
        write("data/mhera/" + path + "/blocks/" + name, {"type":"minecraft:block",
              "pools":[{"rolls":1, "conditions":[{"condition":"minecraft:survives_explosion"}],
                        "entries":[loot]}]})

    with (repo / "spec/registry/industrial-fluids.tsv").open() as stream:
        fluids = list(csv.DictReader(stream, delimiter="\t"))
    for fluid in fluids:
        name = fluid["path"]
        still = checked(fluid["still_texture"])
        write("assets/mhera/blockstates/" + name, {"variants":{"":{"model":"mhera:block/" + name}}})
        model("block/" + name, {"parent":"minecraft:block/block", "textures":{"particle":still}})
        bucket = name + "_bucket"
        # Older resource packs target items/bucket for ten fluids. Both
        # directories supply only the surface drawn inside the vanilla pail.
        sprite = "items/bucket/" + name
        if not (assets / (sprite + ".png")).is_file():
            sprite = "items/bucket_contents/" + name
        layers = {"layer0": "minecraft:item/bucket", "layer1": checked(sprite)}
        bucket_model = {"parent": "minecraft:item/generated", "textures": layers}
        # The loader also assigns zero density to air, oxygen and chlorine.
        if int(fluid["density"]) < 0 or name in ("hydrogen", "biogas", "tritium", "deuterium", "fusion_fuel"):
            bucket_model["display"] = INVERTED_BUCKET_DISPLAY
        model("item/" + bucket, bucket_model)
        item_definition(bucket)

    registered = {file.stem for file in (out / "assets/mhera/models/item").glob("*.json")}
    eligible = set(items) | {name for name, entry in blocks.items() if not entry.get("worldBlockOnly")}
    # Base registrars provide their own models and some recipes. Include observed routes for
    # registered base outputs that have no recipe at all, while preserving existing routes.
    directory = out / "data/mhera" / ("recipes" if forge else "recipe")
    existing_outputs = set()
    for file in directory.rglob("*.json"):
        value = json.loads(file.read_text()).get("result")
        if isinstance(value, dict):
            value = value.get("id", value.get("item"))
        if isinstance(value, str) and value.startswith("mhera:"):
            existing_outputs.add(value.removeprefix("mhera:"))
    eligible.update(registered - existing_outputs)
    if eligible:
        _crafting(repo, registered, eligible, forge, modern, write)


def _crafting(repo, registered, eligible, forge, modern, write):
    """Only publish reference-book recipes whose mandatory slots have game items on this target."""
    reference = repo / "spec/registry"
    book = json.loads((reference / "repair-recipe-book.json").read_text())
    with (reference / "repair-smelting.tsv").open() as stream:
        time = {row["recipe"]:row for row in csv.DictReader(stream, delimiter="\t")}
    root = "recipes" if forge else "recipe"
    tags = "items" if forge else "item"
    for key, (kind, width, height, result, count, indices) in book["recipes"].items():
        if key == "mhera:shaped/heat_exchanger_from_gold":
            continue
        if not result.startswith("mhera:") or result.removeprefix("mhera:") not in eligible:
            continue
        options = [expand_liquid_choices(book["ingredientSets"][i]) for i in indices]
        if kind == "smelting" and len(options) == 1 and options[0] in (
            ["mhera:deepslate_tin_ore"], ["mhera:deepslate_lead_ore"], ["mhera:deepslate_uranium_ore"]
        ):
            continue
        # Keep the published recipe IDs and shapes while changing the equipment progression.
        if result == "mhera:jetpack":
            replacements = {"mhera:iron_casing": "mhera:steel_casing",
                            "mhera:circuit": "mhera:advanced_circuit"}
            options = [[replacements.get(item, item) for item in slot] for slot in options]
        if result == "mhera:quantum_chestplate":
            options = [["mhera:energy_pack"] if slot == ["mhera:electric_jetpack"] else slot
                       for slot in options]
        if result == "mhera:fluid_cell":
            # The reference aliases both cell recipes to the same pane. A full glass center
            # leaves both manufacturing routes reachable in the same native recipe book.
            options = [["minecraft:glass"] if choices == ["minecraft:glass_pane"] else choices
                       for choices in options]
        named = {}
        symbols = []
        ingredients = []
        valid = True
        for i, choices in zip(indices, options):
            available = [id for id in choices if id.startswith("minecraft:") or id.removeprefix("mhera:") in registered]
            if choices and not available:
                valid = False
                break
            if not available:
                symbols.append(" ")
                continue
            if len(available) > 1:
                standard_tag = common_tag_for_set(available, forge)
                if standard_tag:
                    ingredient = standard_tag if modern else {"tag": standard_tag[1:]}
                else:
                    tag = "book/ingredient_" + str(i)
                    mapped_values = list(dict.fromkeys(common_tag_for(item_id, forge) for item_id in available))
                    write("data/mhera/tags/" + tags + "/" + tag, {"replace": False,
                          "values": [{"id": entry, "required": False} for entry in mapped_values]})
                    ingredient = "#mhera:" + tag if modern else {"tag": "mhera:" + tag}
            else:
                id = available[0]
                if not forge:
                    id = {"minecraft:grass": "minecraft:short_grass", "minecraft:scute": "minecraft:turtle_scute"}.get(id, id)
                if result == "mhera:rubber_boots" and id == "minecraft:white_wool":
                    mapped = "#minecraft:wool"
                elif result == "mhera:batch_crafter" and id == "mhera:wrench":
                    mapped = "#forge:tools/wrench" if forge else "#c:tools/wrench"
                else:
                    mapped = common_tag_for(id, forge)
                if mapped.startswith("#"):
                    ingredient = mapped if modern else {"tag": mapped[1:]}
                else:
                    ingredient = mapped if modern else {"item": mapped}
            if i not in named:
                named[i] = (chr(ord("A") + len(named)), ingredient)
            symbols.append(named[i][0])
            ingredients.append(ingredient)
        if not valid:
            continue
        result_value = {"item" if forge else "id":result, "count":count}
        if kind == "smelting":
            if key not in time:
                continue
            numerics = time[key]
            data = {"type":"minecraft:smelting", "ingredient":ingredients[0],
                    "result":result if forge else result_value, "experience":float(numerics["xp"]),
                    "cookingtime":int(numerics["duration_ticks"])}
        elif width and height:
            # The reference recipe book includes all nine cells for some narrower patterns.
            stride = 3 if len(symbols) == 9 else width
            occupied = [i for i, symbol in enumerate(symbols) if symbol != " "]
            if not occupied:
                continue
            left = min(i % stride for i in occupied)
            right = max(i % stride for i in occupied)
            top = min(i // stride for i in occupied)
            bottom = max(i // stride for i in occupied)
            pattern = ["".join(symbols[row * stride + left:row * stride + right + 1])
                       for row in range(top, bottom + 1)]
            data = {"type":"minecraft:crafting_shaped", "key":dict(named.values()),
                    "pattern":pattern,
                    "result":result_value}
        else:
            data = {"type":"minecraft:crafting_shapeless", "ingredients":ingredients, "result":result_value}
        write("data/mhera/" + root + "/industry/" + key.split(":")[1], data)
