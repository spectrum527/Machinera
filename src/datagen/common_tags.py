"""Emit standard ecosystem common tags (c: on NeoForge, forge: on Forge 1.19.2) for Machinera items, blocks, and fluids."""

import csv

_DYE_COLORS = (
    "black", "blue", "brown", "cyan", "gray", "green", "light_blue", "light_gray",
    "lime", "magenta", "orange", "pink", "purple", "red", "white", "yellow",
)

_AUX_ITEM_MODELS = frozenset({
    "re_battery_1", "re_battery_2", "re_battery_3", "re_battery_4", "nano_saber_active", "quantum_saber_active",
    "quantum_helmet_charged", "quantum_chestplate_charged", "quantum_leggings_charged", "quantum_boots_charged",
})

_FLUID_NAMES = (
    "sulfur_dioxide", "sulfur_trioxide", "sulfuric_acid", "hydrochloric_acid", "sodium_silicate_solution", "hydrolysate",
    "deuterium", "tritium", "superheavy_water", "fusion_fuel",
    "air", "biogas", "biomass", "brine", "chlorine", "construction_foam", "coolant", "creosote",
    "distilled_water", "ethanol", "fertilizer_slurry", "heavy_water", "hot_coolant", "hot_water", "hydrogen",
    "organic_herbicide", "oxygen", "pahoehoe_lava", "sodium_chlorate_solution",
    "sodium_chloride_solution", "sodium_hydroxide", "steam", "superheated_steam", "uu_matter",
)

# Vanilla materials that map directly to vanilla #minecraft:* tags on all loaders.
_VANILLA_TAG_MAPPINGS = {
    "minecraft:dirt": "#minecraft:dirt",
}

# Standard materials mapped to identical tag paths under both #forge:* (1.19.2) and #c:* (1.21.1/26.x).
_SHARED_COMMON_ITEM_TAGS = {
    # Ingots
    "minecraft:iron_ingot": "ingots/iron",
    "minecraft:gold_ingot": "ingots/gold",
    "minecraft:copper_ingot": "ingots/copper",
    "mhera:tin_ingot": "ingots/tin",
    "mhera:bronze_ingot": "ingots/bronze",
    "mhera:steel_ingot": "ingots/steel",
    "mhera:refined_iron_ingot": "ingots/refined_iron",
    "mhera:lead_ingot": "ingots/lead",
    "mhera:silver_ingot": "ingots/silver",
    "mhera:uranium_ingot": "ingots/uranium",
    "mhera:mixed_metal_ingot": "ingots/mixed_metal",
    # Plates & Dense Plates
    "mhera:alloy": "plates/advanced_alloy",
    "mhera:bronze_plate": "plates/bronze",
    "mhera:carbon_plate": "plates/carbon",
    "mhera:copper_plate": "plates/copper",
    "mhera:gold_plate": "plates/gold",
    "mhera:iron_plate": "plates/iron",
    "mhera:lapis_plate": "plates/lapis",
    "mhera:lead_plate": "plates/lead",
    "mhera:obsidian_plate": "plates/obsidian",
    "mhera:steel_plate": "plates/steel",
    "mhera:tin_plate": "plates/tin",
    "mhera:dense_bronze_plate": "dense_plates/bronze",
    "mhera:dense_copper_plate": "dense_plates/copper",
    "mhera:dense_gold_plate": "dense_plates/gold",
    "mhera:dense_iron_plate": "dense_plates/iron",
    "mhera:dense_lapis_plate": "dense_plates/lapis",
    "mhera:dense_lead_plate": "dense_plates/lead",
    "mhera:dense_obsidian_plate": "dense_plates/obsidian",
    "mhera:dense_steel_plate": "dense_plates/steel",
    "mhera:dense_tin_plate": "dense_plates/tin",
    # Item Casings
    "mhera:bronze_casing": "item_casings/bronze",
    "mhera:copper_casing": "item_casings/copper",
    "mhera:gold_casing": "item_casings/gold",
    "mhera:iron_casing": "item_casings/iron",
    "mhera:lead_casing": "item_casings/lead",
    "mhera:steel_casing": "item_casings/steel",
    "mhera:tin_casing": "item_casings/tin",
    # Circuits
    "mhera:circuit": "circuits/basic",
    "mhera:advanced_circuit": "circuits/advanced",
    # Dusts
    "minecraft:redstone": "dusts/redstone",
    "minecraft:glowstone_dust": "dusts/glowstone",
    "mhera:ashes": "dusts/ash",
    "mhera:bronze_dust": "dusts/bronze",
    "mhera:clay_dust": "dusts/clay",
    "mhera:coal_dust": "dusts/coal",
    "mhera:coal_fuel_dust": "dusts/coal_fuel",
    "mhera:copper_dust": "dusts/copper",
    "mhera:diamond_dust": "dusts/diamond",
    "mhera:emerald_dust": "dusts/emerald",
    "mhera:ender_pearl_dust": "dusts/ender_pearl",
    "mhera:energium_dust": "dusts/energium",
    "mhera:gold_dust": "dusts/gold",
    "mhera:iron_dust": "dusts/iron",
    "mhera:lapis_dust": "dusts/lapis",
    "mhera:lead_dust": "dusts/lead",
    "mhera:lithium_dust": "dusts/lithium",
    "mhera:mineral_salt": "dusts/salt",
    "mhera:netherrack_dust": "dusts/netherrack",
    "mhera:obsidian_dust": "dusts/obsidian",
    "mhera:silicon_dioxide_dust": "dusts/silicon_dioxide",
    "mhera:silver_dust": "dusts/silver",
    "mhera:stone_dust": "dusts/stone",
    "mhera:steel_dust": "dusts/steel",
    "mhera:sulfur_dust": "dusts/sulfur",
    "mhera:tin_dust": "dusts/tin",
    # Small / Tiny Dusts (small_dusts/* also includes #tiny_dusts/*)
    "mhera:small_bronze_dust": "small_dusts/bronze",
    "mhera:small_copper_dust": "small_dusts/copper",
    "mhera:small_diamond_dust": "small_dusts/diamond",
    "mhera:small_emerald_dust": "small_dusts/emerald",
    "mhera:small_gold_dust": "small_dusts/gold",
    "mhera:small_iron_dust": "small_dusts/iron",
    "mhera:small_lapis_dust": "small_dusts/lapis",
    "mhera:small_lead_dust": "small_dusts/lead",
    "mhera:small_lithium_dust": "small_dusts/lithium",
    "mhera:small_obsidian_dust": "small_dusts/obsidian",
    "mhera:small_silver_dust": "small_dusts/silver",
    "mhera:small_sulfur_dust": "small_dusts/sulfur",
    "mhera:small_tin_dust": "small_dusts/tin",
    # Raw Materials (raw_materials/* also includes #raw_ores/* for Machinera metals)
    "minecraft:raw_copper": "raw_materials/copper",
    "minecraft:raw_gold": "raw_materials/gold",
    "minecraft:raw_iron": "raw_materials/iron",
    "mhera:raw_tin": "raw_materials/tin",
    "mhera:raw_lead": "raw_materials/lead",
    "mhera:raw_uranium": "raw_materials/uranium",
    # Crushed & Purified Ores
    "mhera:crushed_copper": "crushed_raw_materials/copper",
    "mhera:crushed_gold": "crushed_raw_materials/gold",
    "mhera:crushed_iron": "crushed_raw_materials/iron",
    "mhera:crushed_lead": "crushed_raw_materials/lead",
    "mhera:crushed_osmium": "crushed_raw_materials/osmium",
    "mhera:purified_osmium": "purified_ores/osmium",
    "mhera:osmium_dust": "dusts/osmium",
    "mhera:small_osmium_dust": "small_dusts/osmium",
    "mhera:crushed_nickel": "crushed_raw_materials/nickel",
    "mhera:purified_nickel": "purified_ores/nickel",
    "mhera:nickel_dust": "dusts/nickel",
    "mhera:small_nickel_dust": "small_dusts/nickel",
    "mhera:crushed_zinc": "crushed_raw_materials/zinc",
    "mhera:purified_zinc": "purified_ores/zinc",
    "mhera:zinc_dust": "dusts/zinc",
    "mhera:small_zinc_dust": "small_dusts/zinc",
    "mhera:crushed_silver": "crushed_raw_materials/silver",
    "mhera:crushed_tin": "crushed_raw_materials/tin",
    "mhera:crushed_uranium": "crushed_raw_materials/uranium",
    "mhera:purified_copper": "purified_ores/copper",
    "mhera:purified_gold": "purified_ores/gold",
    "mhera:purified_iron": "purified_ores/iron",
    "mhera:purified_lead": "purified_ores/lead",
    "mhera:purified_silver": "purified_ores/silver",
    "mhera:purified_tin": "purified_ores/tin",
    "mhera:purified_uranium": "purified_ores/uranium",
    # Ores
    "mhera:tin_ore": "ores/tin",
    "mhera:lead_ore": "ores/lead",
    "mhera:uranium_ore": "ores/uranium",
    "mhera:iridium_ore": "ores/iridium",
    # Storage Blocks (Forge storage_blocks/* also includes #blocks/* for Machinera blocks)
    "minecraft:iron_block": "storage_blocks/iron",
    "minecraft:gold_block": "storage_blocks/gold",
    "minecraft:copper_block": "storage_blocks/copper",
    "minecraft:coal_block": "storage_blocks/coal",
    "minecraft:lapis_block": "storage_blocks/lapis",
    "minecraft:redstone_block": "storage_blocks/redstone",
    "mhera:tin_block": "storage_blocks/tin",
    "mhera:bronze_block": "storage_blocks/bronze",
    "mhera:lead_block": "storage_blocks/lead",
    "mhera:silver_block": "storage_blocks/silver",
    "mhera:steel_block": "storage_blocks/steel",
    "mhera:uranium_block": "storage_blocks/uranium",
    "mhera:mineral_salt_block": "storage_blocks/salt",
    "mhera:raw_tin_block": "storage_blocks/raw_tin",
    "mhera:raw_lead_block": "storage_blocks/raw_lead",
    "mhera:raw_uranium_block": "storage_blocks/raw_uranium",
    # Gems, Nuggets, Rubber, Coke, Slag, Buckets, Crops & Vanilla Commons
    "minecraft:diamond": "gems/diamond",
    "minecraft:emerald": "gems/emerald",
    "minecraft:lapis_lazuli": "gems/lapis",
    "minecraft:quartz": "gems/quartz",
    "mhera:iridium_shard": "nuggets/iridium",
    "mhera:rubber": "rubbers",
    "mhera:coke": "coal_coke",
    "mhera:slag": "slag",
    "minecraft:stick": "rods/wooden",
    "minecraft:chest": "chests/wooden",
    "minecraft:glass_pane": "glass_panes",
    "minecraft:ender_pearl": "ender_pearls",
    "minecraft:wheat": "crops/wheat",
    "minecraft:wheat_seeds": "seeds/wheat",
    "minecraft:brown_mushroom": "mushrooms",
    **{f"mhera:{fluid}_bucket": f"buckets/{fluid}" for fluid in _FLUID_NAMES},
    **{f"minecraft:{color}_dye": f"dyes/{color}" for color in _DYE_COLORS},
}

# Vanilla materials whose standard common tag name differs between Forge 1.19.2 and NeoForge 1.21.1+.
_LOADER_DIFF_ITEM_TAGS = {
    "minecraft:glass": ("forge:glass", "c:glass_blocks"),
    "minecraft:obsidian": ("forge:obsidian", "c:obsidians"),
    "minecraft:cobblestone": ("forge:cobblestone", "c:cobblestones"),
    "minecraft:stone": ("forge:stone", "c:stones"),
    "minecraft:sand": ("forge:sand", "c:sands"),
    "minecraft:shears": ("forge:shears", "c:tools/shear"),
    "minecraft:brick": ("forge:ingots/brick", "c:bricks/normal"),
    "minecraft:slime_ball": ("forge:slimeballs", "c:slime_balls"),
    "minecraft:gravel": ("forge:gravel", "c:gravels"),
    "minecraft:leather": ("forge:leather", "c:leathers"),
    "minecraft:string": ("forge:string", "c:strings"),
}

# Vanilla materials with built-in standard #c:* tags on NeoForge 1.21.1+ but no built-in #forge:* tag on Forge 1.19.2.
_NEO_ONLY_COMMON_ITEM_TAGS = {
    "minecraft:bone_meal": "c:fertilizers",
    "minecraft:furnace": "c:player_workstations/furnaces",
    "minecraft:crafting_table": "c:player_workstations/crafting_tables",
    "minecraft:bucket": "c:buckets/empty",
    "minecraft:water_bucket": "c:buckets/water",
    "minecraft:lava_bucket": "c:buckets/lava",
    "minecraft:milk_bucket": "c:buckets/milk",
}

# Stateful / energy-network / heat-network / multiblock / container / owner-locked blocks
# that must not be relocated in-place by external mover mods.
_RELOCATION_NOT_SUPPORTED_BLOCKS = (
    # Base & extended energy machines, storage, cables
    "iron_furnace", "generator", "batbox", "macerator", "electric_furnace", "compressor", "extractor",
    "cesu", "mfe", "mfsu", "uhv_storage",
    "copper_cable", "insulated_copper_cable", "tin_cable", "insulated_tin_cable",
    "gold_cable", "insulated_gold_cable", "double_insulated_gold_cable",
    "iron_cable", "insulated_iron_cable", "double_insulated_iron_cable", "triple_insulated_iron_cable",
    "glass_fibre_cable", "uhv_cable", "high_speed_detector_cable", "high_speed_splitter_cable", "detector_cable", "splitter_cable",
    "copper_foam_cable", "insulated_copper_foam_cable", "tin_foam_cable", "insulated_tin_foam_cable",
    "gold_foam_cable", "insulated_gold_foam_cable", "double_insulated_gold_foam_cable",
    "iron_foam_cable", "insulated_iron_foam_cable", "double_insulated_iron_foam_cable",
    "triple_insulated_iron_foam_cable", "glass_fibre_foam_cable", "uhv_foam_cable", "high_speed_detector_foam_cable", "high_speed_splitter_foam_cable", "detector_foam_cable", "splitter_foam_cable",
    # Logistics tanks & pipes
    "bronze_tank", "iron_tank", "steel_tank", "iridium_tank",
    "bronze_item_pipe_tiny", "bronze_item_pipe_small", "bronze_item_pipe_medium", "bronze_item_pipe_large",
    "bronze_fluid_pipe_tiny", "bronze_fluid_pipe_small", "bronze_fluid_pipe_medium", "bronze_fluid_pipe_large",
    "steel_item_pipe_tiny", "steel_item_pipe_small", "steel_item_pipe_medium", "steel_item_pipe_large",
    "steel_fluid_pipe_tiny", "steel_fluid_pipe_small", "steel_fluid_pipe_medium", "steel_fluid_pipe_large",
    *(f"{device}_{size}" for device in ("restrictive_item_pipe", "diversion_item_pipe", "item_sorter")
      for size in ("tiny", "small", "medium", "large")),
    # Chargepads
    "batbox_chargepad", "cesu_chargepad", "mfe_chargepad", "mfsu_chargepad", "uhv_storage_chargepad",
    # Power, nuclear, transformers, teleporter & trading
    "nuclear_reactor", "reactor_chamber", "solar_generator", "water_generator", "geo_generator",
    "rt_generator", "creative_generator", "lv_transformer", "mv_transformer", "hv_transformer", "ev_transformer",
    "wind_generator", "rci_lzh", "rci_rsh", "trade_o_mat", "energy_o_mat",
    "teleporter", "tesla_coil", "magnetizer", "reactor_vessel", "reactor_redstone_port",
    "reactor_fluid_port", "reactor_access_hatch", "nuke", "classic_nuke",
    # Storage boxes & personal safe
    "wooden_storage_box", "iron_storage_box", "bronze_storage_box", "steel_storage_box",
    "iridium_storage_box", "personal_chest", "industrial_workbench",
    # Workshop processing, fluid, kinetic, UU & coke kiln multiblock
    "metal_former", "ore_washing_plant", "centrifuge", "blast_furnace", "induction_furnace", "alloy_furnace",
    "recycler", "block_cutter", "canner", "chemical_reaction_pool", "heated_chemical_reaction_pool", "electric_heat_generator", "solid_heat_generator",
    "classic_canner", "fluid_bottler", "fluid_distributor", "fluid_recycler", "fluid_regulator", "fluid_spreader", "pump",
    "stirling_generator", "electrolyzer", "fluid_heat_generator", "rt_heat_generator",
    "fermenter", "steam_generator", "condenser", "steam_kinetic_generator", "kinetic_generator",
    "electric_kinetic_generator", "manual_kinetic_generator", "stirling_kinetic_generator",
    "wind_kinetic_generator", "water_kinetic_generator", "kinetic_transmitter", "semifluid_generator", "steam_repressurizer",
    "classic_electrolyzer", "mass_fabricator", "classic_mass_fabricator", "matter_generator",
    "uu_scanner", "pattern_storage", "replicator", "solid_canner", "solar_distiller",
    "liquid_heat_exchanger", "weighted_fluid_distributor", "tank", "coke_kiln",
    "uu_assembly_bench", "coke_kiln_grate", "coke_kiln_hatch",
    # World machines
    "crop_harvester", "cropmatron", "miner", "advanced_miner", "terraformer",
    "batch_crafter", "item_buffer", "sorting_machine", "weighted_item_distributor", "chunk_loader",
)


def common_tag_for(item_id, forge):
    """Map a single material item ID to its loader-native common tag (#forge:* or #c:*), or keep direct."""
    if not item_id or item_id.startswith("#"):
        return item_id
    if item_id in _VANILLA_TAG_MAPPINGS:
        return _VANILLA_TAG_MAPPINGS[item_id]
    if item_id in _LOADER_DIFF_ITEM_TAGS:
        return "#" + _LOADER_DIFF_ITEM_TAGS[item_id][0 if forge else 1]
    if not forge and item_id in _NEO_ONLY_COMMON_ITEM_TAGS:
        return "#" + _NEO_ONLY_COMMON_ITEM_TAGS[item_id]
    tag_path = _SHARED_COMMON_ITEM_TAGS.get(item_id)
    if tag_path:
        return ("#forge:" if forge else "#c:") + tag_path
    return item_id


def vanilla_common_tag_members(forge):
    """Yield vanilla members of loader-provided item tags used by the generated recipes."""
    for mapping in (_SHARED_COMMON_ITEM_TAGS, _LOADER_DIFF_ITEM_TAGS, _NEO_ONLY_COMMON_ITEM_TAGS):
        for item in mapping:
            if item.startswith("minecraft:"):
                tag = common_tag_for(item, forge)
                if tag.startswith("#"):
                    yield tag[1:], item


def common_tag_for_set(choices, forge):
    """Map known multi-item recipe-book ingredient sets to standard vanilla or common tags."""
    items = set(choices)
    ns = "forge" if forge else "c"
    if items == {"mhera:industrial_diamond", "minecraft:diamond"}:
        return f"#{ns}:gems/diamond"
    if items == {"minecraft:chest", "minecraft:trapped_chest"}:
        return f"#{ns}:chests/wooden"
    if items == {"mhera:rubber_log", "mhera:rubber_wood", "mhera:stripped_rubber_log", "mhera:stripped_rubber_wood"}:
        return "#mhera:rubber_logs"
    if "minecraft:oak_planks" in items and "minecraft:spruce_planks" in items:
        return "#minecraft:planks"
    if "minecraft:oak_log" in items and "minecraft:spruce_log" in items:
        return "#minecraft:logs"
    if "minecraft:white_wool" in items and "minecraft:black_wool" in items and len(items) == 16:
        return "#minecraft:wool"
    if "minecraft:white_carpet" in items and "minecraft:black_carpet" in items and len(items) == 16:
        return "#minecraft:wool_carpets"
    if "minecraft:oak_trapdoor" in items and "minecraft:iron_trapdoor" in items:
        return "#minecraft:trapdoors"
    return None


def generate(repo, out, forge, modern, write):
    ns = "forge" if forge else "c"
    item_dir = "tags/items" if forge else "tags/item"
    block_dir = "tags/blocks" if forge else "tags/block"
    fluid_dir = "tags/fluids" if forge else "tags/fluid"

    registered_items = {
        file.stem for file in (out / "assets/mhera/models/item").glob("*.json")
    } - _AUX_ITEM_MODELS
    registered_blocks = {
        file.stem for file in (out / "assets/mhera/blockstates").glob("*.json")
    }

    def available_entry(kind_dir, entry):
        target = entry["id"] if isinstance(entry, dict) else entry
        required = entry.get("required", True) if isinstance(entry, dict) else True
        if not required or target.startswith("#") or not target.startswith("mhera:"):
            return True
        path = target.removeprefix("mhera:")
        if kind_dir == item_dir:
            return path in registered_items
        if kind_dir == block_dir:
            return path in registered_blocks
        return True

    def filter_values(kind_dir, values):
        seen = set()
        result = []
        for entry in values:
            if not available_entry(kind_dir, entry):
                continue
            key = (entry["id"], entry.get("required", True)) if isinstance(entry, dict) else entry
            if key not in seen:
                seen.add(key)
                result.append(entry)
        return result

    def emit(kind_dir, tag_path, values, namespace=None, allow_empty=False):
        filtered = filter_values(kind_dir, values)
        if not filtered and not allow_empty:
            return False
        target_ns = namespace or ns
        write(f"data/{target_ns}/{kind_dir}/{tag_path}", {"replace": False, "values": filtered})
        return True

    def emit_group(kind_dir, parent, mapping, namespace=None):
        target_ns = namespace or ns
        emitted = []
        for name, values in mapping.items():
            if emit(kind_dir, f"{parent}/{name}", values, namespace=target_ns):
                emitted.append(f"#{target_ns}:{parent}/{name}")
        if emitted:
            emit(kind_dir, parent, emitted, namespace=target_ns)
        return emitted

    # ---- Ingots ----
    emit_group(item_dir, "ingots", {
        "tin": ["mhera:tin_ingot"],
        "bronze": ["mhera:bronze_ingot"],
        "steel": ["mhera:steel_ingot"],
        "refined_iron": ["mhera:refined_iron_ingot"],
        "lead": ["mhera:lead_ingot"],
        "silver": ["mhera:silver_ingot"],
        "uranium": ["mhera:uranium_ingot"],
        "mixed_metal": ["mhera:mixed_metal_ingot"],
    })

    # ---- Dusts ----
    emit_group(item_dir, "dusts", {
        "ash": ["mhera:ashes"],
        "bronze": ["mhera:bronze_dust"],
        "clay": ["mhera:clay_dust"],
        "coal": ["mhera:coal_dust"],
        "coal_fuel": ["mhera:coal_fuel_dust"],
        "copper": ["mhera:copper_dust"],
        "diamond": ["mhera:diamond_dust"],
        "emerald": ["mhera:emerald_dust"],
        "ender_pearl": ["mhera:ender_pearl_dust"],
        "energium": ["mhera:energium_dust"],
        "gold": ["mhera:gold_dust"],
        "iron": ["mhera:iron_dust"],
        "lapis": ["mhera:lapis_dust"],
        "lead": ["mhera:lead_dust"],
        "lithium": ["mhera:lithium_dust"],
        "netherrack": ["mhera:netherrack_dust"],
        "obsidian": ["mhera:obsidian_dust"],
        "salt": ["mhera:mineral_salt"],
        "silicon_dioxide": ["mhera:silicon_dioxide_dust"],
        "silver": ["mhera:silver_dust"],
        **{name: [f"mhera:{name}_dust"] for name in ("osmium", "nickel", "zinc")},
        "stone": ["mhera:stone_dust"],
        "steel": ["mhera:steel_dust"],
        "sulfur": ["mhera:sulfur_dust"],
        "tin": ["mhera:tin_dust"],
    })

    # ---- Small / Tiny Dusts ----
    small_dusts = [
        "bronze", "copper", "diamond", "emerald", "gold", "iron",
        "lapis", "lead", "lithium", "obsidian", "silver", "sulfur", "tin", "osmium", "nickel", "zinc",
    ]
    emitted_tiny, emitted_small = [], []
    for name in small_dusts:
        item_id = f"mhera:small_{name}_dust"
        if emit(item_dir, f"tiny_dusts/{name}", [item_id]):
            emitted_tiny.append(f"#{ns}:tiny_dusts/{name}")
            if emit(item_dir, f"small_dusts/{name}", [item_id, {"id": f"#{ns}:tiny_dusts/{name}", "required": False}]):
                emitted_small.append(f"#{ns}:small_dusts/{name}")
    if emitted_tiny:
        emit(item_dir, "tiny_dusts", emitted_tiny)
    if emitted_small:
        emit(item_dir, "small_dusts", emitted_small)

    # ---- Plates & Dense Plates ----
    emit_group(item_dir, "plates", {
        "advanced_alloy": ["mhera:alloy"],
        "bronze": ["mhera:bronze_plate"],
        "carbon": ["mhera:carbon_plate"],
        "copper": ["mhera:copper_plate"],
        "gold": ["mhera:gold_plate"],
        "iron": ["mhera:iron_plate"],
        "lapis": ["mhera:lapis_plate"],
        "lead": ["mhera:lead_plate"],
        "obsidian": ["mhera:obsidian_plate"],
        "steel": ["mhera:steel_plate"],
        "tin": ["mhera:tin_plate"],
    })

    dense_plates = ["bronze", "copper", "gold", "iron", "lapis", "lead", "obsidian", "steel", "tin"]
    emit_group(item_dir, "dense_plates", {name: [f"mhera:dense_{name}_plate"] for name in dense_plates})

    # ---- Item Casings ----
    casings = ["bronze", "copper", "gold", "iron", "lead", "steel", "tin"]
    emit_group(item_dir, "item_casings", {name: [f"mhera:{name}_casing"] for name in casings})

    # ---- Circuits & Batteries ----
    emit_group(item_dir, "circuits", {
        "basic": ["mhera:circuit"],
        "advanced": ["mhera:advanced_circuit"],
    })
    emit(item_dir, "batteries", [
        "mhera:re_battery", "mhera:advanced_re_battery", "mhera:single_use_battery",
        "mhera:energy_crystal", "mhera:lapotron_crystal",
        "mhera:lead_acid_battery", "mhera:lithium_iron_phosphate_battery", "mhera:ternary_lithium_battery",
        "mhera:charging_re_battery", "mhera:advanced_charging_re_battery",
        "mhera:charging_energy_crystal", "mhera:charging_lapotron_crystal",
    ])

    # ---- Cables (strictly cables/*; never wires/copper per A37) ----
    cables = {
        "copper": ["mhera:copper_cable", "mhera:insulated_copper_cable"],
        "tin": ["mhera:tin_cable", "mhera:insulated_tin_cable"],
        "gold": ["mhera:gold_cable", "mhera:insulated_gold_cable", "mhera:double_insulated_gold_cable"],
        "iron": [
            "mhera:iron_cable", "mhera:insulated_iron_cable",
            "mhera:double_insulated_iron_cable", "mhera:triple_insulated_iron_cable",
        ],
        "glass_fibre": ["mhera:glass_fibre_cable"],
        "detector": ["mhera:detector_cable"],
        "splitter": ["mhera:splitter_cable"],
    }
    emit_group(item_dir, "cables", cables)
    emit_group(block_dir, "cables", cables)

    # ---- Raw Materials / Raw Ores / Crushed & Purified Ores ----
    raw_metals = ["tin", "lead", "uranium"]
    emitted_raw_ores, emitted_raw_mats = [], []
    for name in raw_metals:
        item_id = f"mhera:raw_{name}"
        if emit(item_dir, f"raw_ores/{name}", [item_id]):
            emitted_raw_ores.append(f"#{ns}:raw_ores/{name}")
            if emit(item_dir, f"raw_materials/{name}", [item_id, {"id": f"#{ns}:raw_ores/{name}", "required": False}]):
                emitted_raw_mats.append(f"#{ns}:raw_materials/{name}")
    if emitted_raw_mats:
        emit(item_dir, "raw_materials", emitted_raw_mats)
    if emitted_raw_ores:
        emit(item_dir, "raw_ores", emitted_raw_ores)

    processed_metals = ["copper", "gold", "iron", "lead", "silver", "tin", "uranium"]
    optional_metals = ("osmium", "nickel", "zinc")
    processed_metals.extend(optional_metals)
    emit_group(item_dir, "crushed_raw_materials", {
        name: [f"mhera:crushed_{name}"] + (
            [{"id": f"create:crushed_raw_{name}", "required": False}] if name in optional_metals else []
        ) for name in processed_metals
    })
    emit_group(item_dir, "purified_ores", {name: [f"mhera:purified_{name}"] for name in processed_metals})

    # ---- Ores (Blocks & Items) ----
    ores = {
        "tin": ["mhera:tin_ore", "mhera:deepslate_tin_ore"],
        "lead": ["mhera:lead_ore", "mhera:deepslate_lead_ore"],
        "uranium": ["mhera:uranium_ore", "mhera:deepslate_uranium_ore"],
    }
    stone_ores = [f"mhera:{m}_ore" for m in ores]
    deepslate_ores = [f"mhera:deepslate_{m}_ore" for m in ores]
    emitted_block_ores = emit_group(block_dir, "ores", ores)
    emitted_item_ores = []
    for name, blocks in ores.items():
        if emit(item_dir, f"ores/{name}", blocks):
            emitted_item_ores.append(f"#{ns}:ores/{name}")
    if emit(item_dir, "ores/iridium", ["mhera:iridium_ore"]):
        emitted_item_ores.append(f"#{ns}:ores/iridium")
    if emitted_item_ores:
        emit(item_dir, "ores", emitted_item_ores)
    emit(block_dir, "ores_in_ground/stone", stone_ores)
    emit(item_dir, "ores_in_ground/stone", stone_ores)
    emit(block_dir, "ores_in_ground/deepslate", deepslate_ores)
    emit(item_dir, "ores_in_ground/deepslate", deepslate_ores)
    singular_ores = stone_ores + deepslate_ores
    if emitted_block_ores:
        emit(block_dir, "ore_rates/singular", singular_ores)
        emit(item_dir, "ore_rates/singular", singular_ores)

    # ---- Storage Blocks (Blocks & Items) ----
    storage_blocks = {
        "tin": ["mhera:tin_block"],
        "bronze": ["mhera:bronze_block"],
        "lead": ["mhera:lead_block"],
        "silver": ["mhera:silver_block"],
        "steel": ["mhera:steel_block"],
        "uranium": ["mhera:uranium_block"],
        "salt": ["mhera:mineral_salt_block"],
        "raw_tin": ["mhera:raw_tin_block"],
        "raw_lead": ["mhera:raw_lead_block"],
        "raw_uranium": ["mhera:raw_uranium_block"],
    }
    emitted_forge_blk, emitted_forge_itm = [], []
    emitted_sb_blk, emitted_sb_itm = [], []
    for name, blocks in storage_blocks.items():
        if forge:
            if emit(block_dir, f"blocks/{name}", blocks):
                emitted_forge_blk.append(f"#forge:blocks/{name}")
                if emit(block_dir, f"storage_blocks/{name}", blocks + [{"id": f"#forge:blocks/{name}", "required": False}]):
                    emitted_sb_blk.append(f"#forge:storage_blocks/{name}")
            if emit(item_dir, f"blocks/{name}", blocks):
                emitted_forge_itm.append(f"#forge:blocks/{name}")
                if emit(item_dir, f"storage_blocks/{name}", blocks + [{"id": f"#forge:blocks/{name}", "required": False}]):
                    emitted_sb_itm.append(f"#forge:storage_blocks/{name}")
        else:
            if emit(block_dir, f"storage_blocks/{name}", blocks):
                emitted_sb_blk.append(f"#c:storage_blocks/{name}")
            if emit(item_dir, f"storage_blocks/{name}", blocks):
                emitted_sb_itm.append(f"#c:storage_blocks/{name}")
    if forge:
        if emitted_forge_blk:
            emit(block_dir, "blocks", emitted_forge_blk)
        if emitted_forge_itm:
            emit(item_dir, "blocks", emitted_forge_itm)
    if emitted_sb_blk:
        emit(block_dir, "storage_blocks", emitted_sb_blk)
    if emitted_sb_itm:
        emit(item_dir, "storage_blocks", emitted_sb_itm)

    # ---- Misc Materials, Fuels, Crops, Drinks, Foods ----
    if emit(item_dir, "fuels/coal_coke", ["mhera:coke"]):
        emit(item_dir, "fuels", [f"#{ns}:fuels/coal_coke"])
        emit(item_dir, "coal_coke", ["mhera:coke", {"id": f"#{ns}:fuels/coal_coke", "required": False}])
    if emit(item_dir, "rubber", ["mhera:rubber"]):
        emit(item_dir, "rubbers", ["mhera:rubber", {"id": f"#{ns}:rubber", "required": False}])
    emit_group(item_dir, "gems", {"diamond": ["mhera:industrial_diamond"]})
    emit_group(item_dir, "nuggets", {"iridium": ["mhera:iridium_shard"]})
    emit(item_dir, "slag", ["mhera:slag"])
    emit(item_dir, "salts", ["mhera:mineral_salt", {"id": f"#{ns}:dusts/salt", "required": False}])
    emit(item_dir, "fertilizers", ["mhera:fertilizer"])

    emit_group(item_dir, "crops", {
        "terra_wart": ["mhera:terra_wart"],
        "milk_wart": ["mhera:milk_wart"],
        "oil_berry": ["mhera:oil_berry"],
        "bobs_yer_uncle_ranks_berry": ["mhera:bobs_yer_uncle_ranks_berry"],
    })
    foods_values = ["mhera:filled_tin_can"]
    if emit(item_dir, "foods/berry", ["mhera:bobs_yer_uncle_ranks_berry"]):
        foods_values.append(f"#{ns}:foods/berry")
    emit(item_dir, "foods", foods_values)

    # ---- Tools, Armors & Vanilla Tool / Armor / Enchantable Tags ----
    pickaxes = ["mhera:bronze_pickaxe", "mhera:drill", "mhera:diamond_drill", "mhera:iridium_drill"]
    axes = ["mhera:bronze_axe", "mhera:chainsaw"]
    shovels = ["mhera:bronze_shovel"]
    hoes = ["mhera:bronze_hoe"]
    swords = ["mhera:bronze_sword", "mhera:nano_saber", "mhera:quantum_saber"]
    wrenches = ["mhera:wrench", "mhera:electric_wrench"]
    other_tools = [
        "mhera:mining_laser", "mhera:forge_hammer", "mhera:cutter", "mhera:crowbar",
        "mhera:treetap", "mhera:rubber_bark_blade", "mhera:electric_treetap", "mhera:meter", "mhera:wind_meter",
        "mhera:scanner", "mhera:advanced_scanner", "mhera:cropnalyzer", "mhera:obscurator", "mhera:foam_sprayer",
        "mhera:high_pressure_flamethrower", "mhera:chemical_sprayer",
    ]
    mining_tools = pickaxes + axes + shovels + hoes
    melee_weapons = swords + axes

    head_armor = [
        "mhera:bronze_helmet", "mhera:hazmat_helmet", "mhera:solar_helmet",
        "mhera:night_vision_goggles", "mhera:nano_helmet", "mhera:quantum_helmet",
    ]
    chest_armor = [
        "mhera:bronze_chestplate", "mhera:hazmat_chestplate", "mhera:alloy_chestplate",
        "mhera:nano_chestplate", "mhera:quantum_chestplate",
        "mhera:batpack", "mhera:advanced_batpack", "mhera:energy_pack",
        "mhera:compressed_gas_jetpack", "mhera:jetpack", "mhera:high_voltage_electric_jetpack", "mhera:electric_jetpack", "mhera:cf_pack",
    ]
    leg_armor = [
        "mhera:bronze_leggings", "mhera:hazmat_leggings", "mhera:nano_leggings", "mhera:quantum_leggings",
    ]
    foot_armor = [
        "mhera:bronze_boots", "mhera:rubber_boots", "mhera:static_boots", "mhera:nano_boots", "mhera:quantum_boots",
    ]
    all_armors = head_armor + chest_armor + leg_armor + foot_armor
    all_tools = mining_tools + swords + wrenches + other_tools

    # Vanilla tool & armor tags (all 4 targets)
    emit(item_dir, "pickaxes", pickaxes, namespace="minecraft")
    emit(item_dir, "axes", axes, namespace="minecraft")
    emit(item_dir, "shovels", shovels, namespace="minecraft")
    emit(item_dir, "hoes", hoes, namespace="minecraft")
    emit(item_dir, "swords", swords, namespace="minecraft")
    emit(item_dir, "head_armor", head_armor, namespace="minecraft")
    emit(item_dir, "chest_armor", chest_armor, namespace="minecraft")
    emit(item_dir, "leg_armor", leg_armor, namespace="minecraft")
    emit(item_dir, "foot_armor", foot_armor, namespace="minecraft")

    # Vanilla 1.21+/26.x enchantable tags (never emitted on 1.19.2)
    if not forge:
        durability_items = [
            "mhera:bronze_pickaxe", "mhera:bronze_axe", "mhera:bronze_shovel", "mhera:bronze_hoe", "mhera:bronze_sword",
            "mhera:bronze_helmet", "mhera:bronze_chestplate", "mhera:bronze_leggings", "mhera:bronze_boots",
            "mhera:hazmat_helmet", "mhera:hazmat_chestplate", "mhera:hazmat_leggings", "mhera:rubber_boots",
            "mhera:solar_helmet", "mhera:static_boots", "mhera:alloy_chestplate",
            "mhera:forge_hammer", "mhera:cutter", "mhera:wrench", "mhera:crowbar", "mhera:treetap", "mhera:rubber_bark_blade",
        ]
        emit(item_dir, "enchantable/mining", mining_tools, namespace="minecraft")
        emit(item_dir, "enchantable/mining_loot", mining_tools, namespace="minecraft")
        emit(item_dir, "enchantable/durability", durability_items, namespace="minecraft")
        emit(item_dir, "enchantable/weapon", melee_weapons, namespace="minecraft")
        emit(item_dir, "enchantable/sharp_weapon", melee_weapons, namespace="minecraft")
        emit(item_dir, "enchantable/fire_aspect", swords, namespace="minecraft")
        if modern:
            emit(item_dir, "enchantable/melee_weapon", swords, namespace="minecraft")
            emit(item_dir, "enchantable/sweeping", swords, namespace="minecraft")
        else:
            emit(item_dir, "enchantable/sword", swords, namespace="minecraft")
        emit(item_dir, "enchantable/head_armor", head_armor, namespace="minecraft")
        emit(item_dir, "enchantable/chest_armor", chest_armor, namespace="minecraft")
        emit(item_dir, "enchantable/leg_armor", leg_armor, namespace="minecraft")
        emit(item_dir, "enchantable/foot_armor", foot_armor, namespace="minecraft")
        emit(item_dir, "enchantable/armor", all_armors, namespace="minecraft")
        emit(item_dir, "enchantable/equippable", all_armors, namespace="minecraft")
        emit(item_dir, "enchantable/vanishing", all_tools + all_armors, namespace="minecraft")

    # Common tool & armor tags
    tool_parent_values = []
    for tool_ns in ("c", "forge"):
        if emit(item_dir, "tools/wrench", wrenches, namespace=tool_ns):
            emit(item_dir, "tools/wrenches", [f"#{tool_ns}:tools/wrench"], namespace=tool_ns)
            emit(item_dir, "wrenches", [f"#{tool_ns}:tools/wrench"], namespace=tool_ns)
            if tool_ns == ns:
                tool_parent_values.append(f"#{ns}:tools/wrench")
    emit(item_dir, "external_configurators", [{"id": "mekanism:configurator", "required": False}], namespace="mhera")
    if forge:
        for sub, members in (
            ("pickaxes", pickaxes), ("axes", axes), ("shovels", shovels),
            ("hoes", hoes), ("swords", swords),
        ):
            if emit(item_dir, f"tools/{sub}", members):
                tool_parent_values.append(f"#forge:tools/{sub}")
        emit(item_dir, "tools", tool_parent_values + other_tools)
        emit_group(item_dir, "armors", {
            "helmets": head_armor,
            "chestplates": chest_armor,
            "leggings": leg_armor,
            "boots": foot_armor,
        })
    else:
        if emit(item_dir, "tools/mining_tool", mining_tools):
            tool_parent_values.append("#c:tools/mining_tool")
        if emit(item_dir, "tools/melee_weapon", melee_weapons):
            tool_parent_values.append("#c:tools/melee_weapon")
        emit(item_dir, "tools", tool_parent_values + other_tools)
        emit(item_dir, "armors", all_armors)

    # ---- Rubber Wood Common Tags & Boat Tag ----
    emit_group(block_dir, "fences", {"wooden": ["mhera:rubber_fence"]})
    emit_group(item_dir, "fences", {"wooden": ["mhera:rubber_fence"]})
    emit_group(block_dir, "fence_gates", {"wooden": ["mhera:rubber_fence_gate"]})
    emit_group(item_dir, "fence_gates", {"wooden": ["mhera:rubber_fence_gate"]})
    if not forge:
        emit(block_dir, "stripped_logs", ["mhera:stripped_rubber_log"])
        emit(item_dir, "stripped_logs", ["mhera:stripped_rubber_log"])
        emit(block_dir, "stripped_woods", ["mhera:stripped_rubber_wood"])
        emit(item_dir, "stripped_woods", ["mhera:stripped_rubber_wood"])
    emit(item_dir, "boats", ["mhera:rubber_boat"], namespace="minecraft")

    # ---- Relocation Protection (Blocks) ----
    emit(block_dir, "relocation_not_supported", [f"mhera:{b}" for b in _RELOCATION_NOT_SUPPORTED_BLOCKS])

    # ---- Machinera Own Semantic Tags ----
    # One slot per metal, accepting either ingots or full dusts. Keep the three
    # bronze recipes disjoint even with all three tin suppliers installed.
    for metal in ("copper", "tin", "bronze", "iron", "gold", "silver", "lead", "nickel"):
        emit(item_dir, f"alloying/{metal}", [
            {"id": f"#{ns}:{form}/{metal}", "required": False}
            for form in ("ingots", "dusts")
        ], namespace="mhera")
    for supplier, items in {
        "mhera": ("tin_ingot", "tin_dust"),
        "mekanism": ("ingot_tin", "dust_tin"),
        "thermal": ("tin_ingot", "tin_dust"),
    }.items():
        emit(item_dir, f"alloying/{supplier}_tin", [
            {"id": f"{supplier}:{item}", "required": False} for item in items
        ], namespace="mhera")
    emit(item_dir, "alloying/ender_pearl", [
        "minecraft:ender_pearl", {"id": f"#{ns}:ender_pearls", "required": False},
        {"id": f"#{ns}:dusts/ender_pearl", "required": False},
    ], namespace="mhera")
    emit(item_dir, "iron_chains", ["minecraft:iron_chain" if modern else "minecraft:chain"], namespace="mhera")
    rubber_logs = ["mhera:rubber_log", "mhera:rubber_wood", "mhera:stripped_rubber_log", "mhera:stripped_rubber_wood"]
    emit(block_dir, "rubber_logs", rubber_logs, namespace="mhera")
    emit(item_dir, "rubber_logs", rubber_logs, namespace="mhera")
    emit(item_dir, "bronze_ingots", [
        "mhera:bronze_ingot", {"id": f"#{ns}:ingots/bronze", "required": False},
    ], namespace="mhera")
    emit(item_dir, "alloys", [
        "mhera:alloy", {"id": f"#{ns}:plates/advanced_alloy", "required": False},
    ], namespace="mhera", allow_empty=True)
    emit(item_dir, "recycler_blacklist", [], namespace="mhera", allow_empty=True)
    emit(block_dir, "cable_connectable", [], namespace="mhera", allow_empty=True)

    armor_pieces = ("helmet", "chestplate", "leggings", "boots")
    alkali_corrodible_armor = [
        *(f"minecraft:leather_{piece}" for piece in armor_pieces),
        "minecraft:leather_horse_armor",
        *(
            {"id": f"twilightforest:{prefix}_{piece}", "required": False}
            for prefix in ("arctic", "yeti")
            for piece in armor_pieces
        ),
        *(
            {"id": f"iceandfire:{prefix}_{variant}_{piece}", "required": False}
            for prefix in ("armor_troll", "troll_leather")
            for variant in ("forest", "frost", "mountain")
            for piece in armor_pieces
        ),
        *(
            {"id": f"iceandfire:sheep_{piece}", "required": False}
            for piece in armor_pieces
        ),
        {"id": "aether:leather_gloves", "required": False},
    ]
    emit(item_dir, "alkali_corrodible_armor", alkali_corrodible_armor, namespace="mhera")

    # Keep the optional armor IDs and the common matcher in sync. Copper armor
    # does not exist on every Minecraft version, and no adventure mod is required.
    with (repo / "spec/registry/acid-corrodible-armor.tsv").open(encoding="utf-8") as stream:
        acid_armor = [
            {"id": row["id"], "required": False}
            for row in csv.DictReader(stream, delimiter="\t")
        ]
    emit(item_dir, "acid_corrodible_armor", acid_armor, namespace="mhera")

    # ---- Fluids (including dual-published c:/forge: interop fluids) & Fluid Buckets ----
    emitted_buckets = []
    with (repo / "spec/registry/industrial-fluids.tsv").open(encoding="utf-8") as stream:
        for row in csv.DictReader(stream, delimiter="\t"):
            fluid = row["path"]
            emit(fluid_dir, fluid, [f"mhera:{fluid}", f"mhera:flowing_{fluid}"])
            if fluid in ("steam", "superheated_steam", "biogas", "creosote", "ethanol"):
                other_ns = "c" if forge else "forge"
                emit(fluid_dir, fluid, [f"mhera:{fluid}", f"mhera:flowing_{fluid}"], namespace=other_ns)
            if emit(item_dir, f"buckets/{fluid}", [f"mhera:{fluid}_bucket"]):
                emitted_buckets.append(f"#{ns}:buckets/{fluid}")
    if emitted_buckets:
        emit(item_dir, "buckets", emitted_buckets)
