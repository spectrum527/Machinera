#!/usr/bin/env python3
"""Generate the first playable Machinera resource/data pack for a specific game version.

Models reference the authored textures in assets/. Machine families, the measured
repair recipe book, Classic crafting layouts and loot data are versioned inputs.
The output pack is specific to the selected game and loader.
"""
from cell_recipes import cell_recipe, generate_cell_recipes
from common_tags import common_tag_for, generate as generate_common_tags
from industrial_families import generate as generate_families, sprite_model, transparent_tank_model

from world_resources import generate as generate_world
from gameplay_advancements import generate as generate_advancements

import argparse
import csv
import json
import tempfile
from generated_pack import publish
from pathlib import Path

parser = argparse.ArgumentParser()
parser.add_argument('--target', required=True, choices=('forge-1.19.2', 'forge-1.20.1', 'neoforge-1.21.1', 'neoforge-26.1.2', 'neoforge-26.2'))
parser.add_argument('--output', required=True, type=Path)
parser.add_argument('--logistics', action='store_true', help='Include the separately registered pipe/tank batch')
parser.add_argument('--extended-energy', action='store_true', help='Include the registered storage and cable expansion')
parser.add_argument('--materials', action='store_true', help='Include the registered passive materials')
args = parser.parse_args()
forge = args.target.startswith('forge-')
legacy_1192 = args.target == 'forge-1.19.2'
newest = args.target in ('neoforge-26.1.2', 'neoforge-26.2')
extended_energy = args.extended_energy or args.logistics
materials_enabled = args.materials or args.logistics
destination = args.output.resolve()
if destination == Path("/") or len(destination.parts) < 3:
    raise SystemExit("Choose a dedicated resource output directory")
destination.parent.mkdir(parents=True, exist_ok=True)
workspace = tempfile.TemporaryDirectory(prefix=".mhera-pack-", dir=destination.parent)
out = Path(workspace.name)

seen_recipes = set()
blasting_emitted = set()
REDUNDANT_DEEPSLATE_ORES = frozenset({
    'mhera:deepslate_tin_ore', 'mhera:deepslate_lead_ore', 'mhera:deepslate_uranium_ore',
})

def _recipe_signature(value):
    rtype = value.get('type')
    res = value.get('result')
    out_id = res.get('id', res.get('item')) if isinstance(res, dict) else res
    cnt = res.get('count', 1) if isinstance(res, dict) else 1
    if rtype == 'minecraft:crafting_shaped':
        grid = tuple(
            '|'.join(json.dumps(value['key'].get(ch, ''), sort_keys=True) for ch in row)
            for row in value['pattern']
        )
        return (rtype, out_id, cnt, grid)
    if rtype == 'minecraft:crafting_shapeless':
        ings = tuple(sorted(json.dumps(x, sort_keys=True) for x in value['ingredients']))
        return (rtype, out_id, cnt, ings)
    if rtype in ('minecraft:smelting', 'minecraft:blasting'):
        return (rtype, out_id, cnt, json.dumps(value['ingredient'], sort_keys=True))
    return None

def _blasting_eligible(value):
    if value.get('type') != 'minecraft:smelting':
        return False
    res = value.get('result')
    out_id = res.get('id', res.get('item')) if isinstance(res, dict) else res
    return isinstance(out_id, str) and (
        out_id.endswith('_ingot') or out_id.split(':')[-1].startswith('ingot_')
    )

def write(path, value):
    is_recipe = path.startswith(("data/mhera/recipes/", "data/mhera/recipe/"))
    if is_recipe:
        value = cell_recipe(value, newest)
        sig = _recipe_signature(value)
        if sig is not None:
            if sig in seen_recipes:
                return
            seen_recipes.add(sig)
    file = out / (path + '.json')
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    if is_recipe and _blasting_eligible(value):
        blast_stem = path.rsplit('/', 1)[-1]
        if blast_stem not in blasting_emitted:
            blasting_emitted.add(blast_stem)
            blast_recipe = dict(value)
            blast_recipe['type'] = 'minecraft:blasting'
            blast_recipe['cookingtime'] = 100
            family = 'ore_compat/' if '/ore_compat/' in path else ''
            write(f"data/mhera/{'recipes' if forge else 'recipe'}/blasting/{family}{blast_stem}", blast_recipe)

def asset(path, value): write('assets/mhera/' + path, value)
def data(path, value): write('data/mhera/' + path, value)
def mod(name): return 'mhera:' + name
def tex(name): return mod(name)

def block_model(name, value): asset('models/block/' + name, value)
def item_model(name, value): asset('models/item/' + name, value)
def blockstate(name, value): asset('blockstates/' + name, value)
def item_definition(name):
    if newest:
        asset('items/' + name, {'model': {'type': 'minecraft:model', 'model': mod('item/' + name)}})

def item_sprite(name, texture, tool=False):
    item_model(name, sprite_model(name, tex(texture), tool))
    item_definition(name)

def block_item(name, model=None):
    item_model(name, {'parent': mod('block/' + (model or name))})
    item_definition(name)

def cube_model(name, texture):
    block_model(name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': tex(texture)}})
    blockstate(name, {'variants': {'': {'model': mod('block/' + name)}}})
    block_item(name)

for name, texture in {
    'machine': 'blocks/resource/machine',
    'tin_ore': 'blocks/resource/ore/tin_ore',
    'deepslate_tin_ore': 'blocks/resource/ore/deepslate_tin_ore',
}.items(): cube_model(name, texture)
block_model('rubber_leaves', {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:cutout_mipped',
    'textures': {'all': tex('blocks/resource/rubber_leaves')}})
# Vary the leaf clusters across broad crowns without rotating the item in inventory.
blockstate('rubber_leaves', {'variants': {'': [
    {'model':mod('block/rubber_leaves'), 'x':x, 'y':y}
    for x, y in ((0, 0), (90, 90), (180, 0), (270, 90))
]}})
block_item('rubber_leaves')
block_model('rubber_sapling', {'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout', 'textures': {'cross': tex('blocks/resource/rubber_sapling')}})
blockstate('rubber_sapling', {'variants': {'': {'model': mod('block/rubber_sapling')}}})
item_sprite('rubber_sapling', 'blocks/resource/rubber_sapling')

# Each operating machine has its own real front/side/top art. Facing=north is unrotated.
machines = {
    'generator': ('blocks/generator/electric/generator', 'leftrightback', False),
    'iron_furnace': ('blocks/machine/processing/basic/iron_furnace', 'leftrightback', False),
    'macerator': ('blocks/machine/processing/basic/macerator', 'leftrightback', True),
    'electric_furnace': ('blocks/machine/processing/basic/electric_furnace', 'leftrightback', False),
    'compressor': ('blocks/machine/processing/basic/compressor', 'leftrightback', False),
    'extractor': ('blocks/machine/processing/basic/extractor', 'leftright', False),
}
rotations = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
for name, (base, sides, active_top) in machines.items():
    variants = {}
    for active in (False, True):
        model = name + ('_active' if active else '')
        textures = {'north': tex(base + '_front' + ('_active' if active else '')),
                    'south': tex(base + ('_back' if name == 'extractor' else '_' + sides)),
                    'west': tex(base + '_' + sides + ('_active' if active and name == 'extractor' else '')),
                    'east': tex(base + '_' + sides + ('_active' if active and name == 'extractor' else '')),
                    'up': tex(base + '_top' + ('_active' if active and active_top else '')),
                    'down': tex(base + '_bottom'), 'particle': tex(base + '_' + sides)}
        block_model(model, {'parent': 'minecraft:block/cube', 'textures': textures})
        for facing, degrees in rotations.items():
            entry = {'model': mod('block/' + model)}
            if degrees: entry['y'] = degrees
            variants[f'active={str(active).lower()},facing={facing}'] = entry
    blockstate(name, {'variants': variants})
    block_item(name)
base = 'blocks/wiring/storage/batbox_'
block_model('batbox', {'parent': 'minecraft:block/cube', 'textures': {
    'north': tex(base + 'front'), 'south': tex(base + 'back'), 'west': tex(base + 'leftright'),
    'east': tex(base + 'leftright'), 'up': tex(base + 'top'), 'down': tex(base + 'bottom'),
    'particle': tex(base + 'leftright')}})
variants = {}
for facing, degrees in rotations.items():
    v = {'model': mod('block/batbox')}
    if degrees: v['y'] = degrees
    variants['facing=' + facing] = v
variants['facing=up'] = {'model': mod('block/batbox'), 'x': 270}
variants['facing=down'] = {'model': mod('block/batbox'), 'x': 90}
blockstate('batbox', {'variants': variants})
block_item('batbox')
if extended_energy:
    for name in ('cesu','mfe','mfsu','uhv_storage'):
        base='blocks/wiring/storage/'+name+'_'
        side=base+('leftrightback' if name in ('mfsu','uhv_storage') else 'leftright')
        block_model(name, {'parent':'minecraft:block/cube','textures':{
            'north':tex(base+'front'), 'south':tex(side if name in ('mfsu','uhv_storage') else base+'back'),
            'west':tex(side),'east':tex(side),'up':tex(base+'bottomtop'),
            'down':tex(base+'bottomtop'),'particle':tex(side)}})
        variants={}
        for facing,degrees in rotations.items():
            v={'model':mod('block/'+name)}
            if degrees:v['y']=degrees
            variants['facing='+facing]=v
        variants['facing=up']={'model':mod('block/'+name),'x':270}
        variants['facing=down']={'model':mod('block/'+name),'x':90}
        blockstate(name,{'variants':variants});block_item(name)

# Multipart cable geometry: independent centre and six arms match native connections.
directions = ('north','south','west','east','down','up')
dye_order = ('white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray',
             'light_gray', 'cyan', 'purple', 'blue', 'brown', 'green', 'red','black')
cables = [
    ('copper_cable', 'copper_cable_0', 'copper_cable_0', 6, False),
    ('insulated_copper_cable', 'copper_cable_1_black', 'copper_cable_1', 5, False),
    ('tin_cable', 'tin_cable_0', 'tin_cable_0', 6, False),
    ('insulated_tin_cable', 'tin_cable_1_black', 'tin_cable_1', 5, False),
]
if extended_energy:
    cables += [
        ('gold_cable','gold_cable_0','gold_cable_0',6.5,False),
        ('insulated_gold_cable','gold_cable_1_black','gold_cable_1',5.5,False),
        ('double_insulated_gold_cable','gold_cable_2_black','gold_cable_2',4.5,False),
        ('iron_cable','iron_cable_0','iron_cable_0',5,False),
        ('insulated_iron_cable','iron_cable_1_black','iron_cable_1',4,False),
        ('double_insulated_iron_cable','iron_cable_2_black','iron_cable_2',3,False),
        ('triple_insulated_iron_cable','iron_cable_3_black','iron_cable_3',2,False),
        ('uhv_cable','uhv_cable_0_white','uhv_cable',5,False),
        ('high_speed_detector_cable','high_speed_detector_cable_0','high_speed_detector_cable',4,True),
        ('high_speed_splitter_cable','high_speed_splitter_cable_0','high_speed_splitter_cable',4,True),
        ('glass_fibre_cable','glass_cable_0_white' ,'glass_cable',6,False),
        ('detector_cable','detector_cable_0','detector_cable',4,True),
        ('splitter_cable','splitter_cable_0','splitter_cable',4,True),
    ]
for name, world_tex, icon, lo, has_active in cables:
    paintable = 'insulated_' in name or name in ('glass_fibre_cable','uhv_cable')
    hi=16-lo
    ends={'north':([lo,lo,0],[hi,hi,lo]),'south':([lo,lo,hi],[hi,hi,16]),
          'west':([0,lo,lo],[lo,hi,hi]),'east':([hi,lo,lo],[16,hi,hi]),
          'down':([lo,0,lo],[hi,lo,hi]),'up':([lo,hi,lo],[hi,16,hi])}
    def cable_part(part, start, end, active=False):
        faces = {face: {'texture': '#cable'} for face in ('down','up','north','south','west','east')}
        model=name+'_'+part+('_active' if active else '')
        texture=world_tex+('_active' if active else '')
        block_model(model, {'parent': 'minecraft:block/block', 'textures': {
            'particle': tex('blocks/wiring/cable/' + texture), 'cable': tex('blocks/wiring/cable/' + texture)},
            'elements': [{'from': start, 'to': end, 'faces': faces}]})
    parts=[]
    for active in ((False,True) if has_active else (False,)):
        suffix='_active' if active else ''
        cable_part('core',[lo,lo,lo],[hi,hi,hi],active)
        core={'apply':{'model':mod('block/'+name+'_core'+suffix)}}
        if has_active:core['when']={'active':str(active).lower()}
        if paintable:core['when']={'color':'0'}
        parts.append(core)
        for direction,(start,end) in ends.items():
            cable_part(direction,start,end,active)
            condition={direction:'true'}
            if has_active:condition['active']=str(active).lower()
            if paintable:condition['color']='0'
            parts.append({'when':condition,'apply':{'model':mod('block/'+name+'_'+direction+suffix)}})
    if paintable:
        texture_base = world_tex.rsplit('_', 1)[0]
        for color, dye in enumerate(dye_order, 1):
            texture = tex('blocks/wiring/cable/' + texture_base + '_' + dye)
            for part in ('core', *ends):
                parent = name + '_' + part
                model = parent + '_' + dye
                block_model(model, {'parent': mod('block/' + parent),
                                     'textures': {'particle': texture, 'cable': texture}})
                condition = {'color': str(color)}
                if part != 'core': condition[part] = 'true'
                parts.append({'when': condition, 'apply': {'model': mod('block/' + model)}})
    blockstate(name, {'multipart': parts})
    item_sprite(name, 'items/cable/' + icon)

for name, texture in {
    'raw_tin':'resource/raw/tin', 'tin_ingot':'resource/ingot/tin', 'resin':'resource/resin',
    'rubber':'crafting/rubber', 'iron_plate':'resource/plate/iron', 'copper_plate':'resource/plate/copper',
    'tin_plate':'resource/plate/tin', 'tin_casing':'resource/casing/tin', 'circuit':'crafting/circuit',
    're_battery':'battery/re_battery_0', 'crushed_tin':'resource/crushed/tin', 'crushed_copper':'resource/crushed/copper',
    'bronze_dust':'resource/dust/bronze', 'bronze_ingot':'resource/ingot/bronze', 'coal_dust':'resource/dust/coal',
    'iron_dust':'resource/dust/iron', 'bronze_helmet':'armor/bronze_helmet',
    'bronze_chestplate':'armor/bronze_chestplate', 'bronze_leggings':'armor/bronze_leggings', 'bronze_boots':'armor/bronze_boots',
}.items(): item_sprite(name, 'items/' + texture)
if forge:
    # Forge registers mhera:charge as the stack's 0..1 EU fraction.
    for level in range(1, 5):
        item_sprite('re_battery_' + str(level), 'items/battery/re_battery_' + str(level))
    item_model('re_battery', {'parent': 'minecraft:item/generated',
        'textures': {'layer0': tex('items/battery/re_battery_0')},
        'overrides': [{'predicate': {'mhera:charge': level / 4},
                       'model': mod('item/re_battery_' + str(level))} for level in range(1, 5)]})
for name in ('treetap','rubber_bark_blade','forge_hammer','cutter','bronze_pickaxe'):
    item_sprite(name, 'items/tool/' + name, True)
if materials_enabled:
    with (Path(__file__).parent / 'material-assets.tsv').open(encoding='utf-8',newline='') as f:
        for material in csv.DictReader(f,delimiter='\t'):
            item_sprite(material['id'].removeprefix('mhera:'), material['texture'])
if newest:
    asset('equipment/bronze', {'layers': {'humanoid': [{'texture': 'mhera:bronze'}],
        'humanoid_leggings': [{'texture': 'mhera:bronze'}]}})

if args.logistics:
    for name, texture in {
        'bronze_plate':'resource/plate/bronze', 'bronze_casing':'resource/casing/bronze',
        'steel_plate':'resource/plate/steel', 'steel_casing':'resource/casing/steel',
        'steel_ingot':'resource/ingot/steel', 'gold_plate':'resource/plate/gold',
        'gold_casing':'resource/casing/gold', 'empty_cell':'cell/empty_cell',
    }.items(): item_sprite(name, 'items/' + texture)
    for name in ('wrench','crowbar'):
        item_sprite(name, 'items/tool/' + name, True)
    for name in ('pipe_extraction_nozzle', 'pipe_injection_nozzle'):
        item_sprite(name, 'items/cover/' + name)
    for tier in ('lv','mv'):
        name = 'pump_cover_' + tier
        item_model(name, {'parent':'minecraft:item/generated', 'textures': {
            'layer0':tex('items/cover/pump_background'),
            'layer1':tex('items/cover/pump_foreground_' + tier)}})
        item_definition(name)
    for name in ('bronze_tank','iron_tank','steel_tank','iridium_tank'):
        block_model(name, transparent_tank_model(
            tex(f'blocks/{name}_side'),
            tex(f'blocks/{name}_cap'),
            tex(f'blocks/{name}_cap')))
        blockstate(name, {'variants':{'':{'model':mod('block/' + name)}}})
        block_item(name)
    # Special steel fittings share the same bore and arms, with distinct raised corner bands.
    devices = {'restrictive_item_pipe': ('yellow', 'minecraft:iron_bars'),
               'diversion_item_pipe': ('red', 'minecraft:repeater'),
               'item_sorter': ('cyan', 'mhera:circuit')}
    special_pipes = {}
    opposite_face = {'north':'south', 'south':'north', 'west':'east', 'east':'west', 'down':'up', 'up':'down'}
    for material in ('bronze','steel'):
        for kind in ('item','fluid'):
            textures = {
                'particle': tex(f'blocks/transport/{material}/{kind}_pipe_core'),
                'core': tex(f'blocks/transport/{material}/{kind}_pipe_core'),
                'arm': tex(f'blocks/transport/{material}/{kind}_pipe_arm'),
                'end': tex(f'blocks/transport/{material}/{kind}_pipe_end'),
            }
            for size, lo in [('tiny',6),('small',5),('medium',4),('large',3)]:
                hi = 16 - lo
                stem = f'transport/{material}_{kind}_{size}'
                def core_face(face):
                    return {
                        'from': [lo, lo, lo], 'to': [hi, hi, hi],
                        'faces': {face: {'texture': '#core', 'uv': [0, 0, 16, 16]}}
                    }
                def arm_element(direction, start, end, include_end=False):
                    inner = opposite_face[direction]
                    faces = {}
                    for face in ('down','up','north','south','west','east'):
                        if face == inner:
                            continue
                        if face == direction:
                            if include_end:
                                faces[face] = {'texture': '#end', 'uv': [0, 0, 16, 16]}
                            continue
                        entry = {'texture': '#arm', 'uv': [0, 0, 16, 16]}
                        if (direction in ('north','south') and face in ('up','down')) or direction in ('up','down'):
                            entry['rotation'] = 90
                        faces[face] = entry
                    return {'from': start, 'to': end, 'faces': faces}
                arm_bounds = {
                    'north': ([lo, lo, 0], [hi, hi, lo]),
                    'south': ([lo, lo, hi], [hi, hi, 16]),
                    'west':  ([0, lo, lo], [lo, hi, hi]),
                    'east':  ([hi, lo, lo], [16, hi, hi]),
                    'down':  ([lo, 0, lo], [hi, lo, hi]),
                    'up':    ([lo, hi, lo], [hi, 16, hi]),
                }
                for direction in directions:
                    block_model(f'{stem}_core_{direction}', {
                        'parent': 'minecraft:block/block',
                        'render_type': 'minecraft:cutout',
                        'textures': textures,
                        'elements': [core_face(direction)],
                    })
                    start, end = arm_bounds[direction]
                    block_model(f'{stem}_{direction}', {
                        'parent': 'minecraft:block/block',
                        'render_type': 'minecraft:cutout',
                        'textures': textures,
                        'elements': [arm_element(direction, start, end)],
                    })
                inv_elements = [
                    {
                        'from': [lo, lo, lo], 'to': [hi, hi, hi],
                        'faces': {
                            f: {'texture': '#core', 'uv': [0, 0, 16, 16]}
                            for f in ('up','down','north','south')
                        },
                    },
                    arm_element('west', *arm_bounds['west'], include_end=True),
                    arm_element('east', *arm_bounds['east'], include_end=True),
                ]
                block_model(f'{stem}_inventory', {
                    'parent': 'minecraft:block/block',
                    'render_type': 'minecraft:cutout',
                    'textures': textures,
                    'elements': inv_elements,
                })
                name = f'{material}_{kind}_pipe_{size}'
                parts = []
                for direction in directions:
                    parts.append({'when': {direction: 'false'}, 'apply': {'model': mod(f'block/{stem}_core_{direction}')}})
                    parts.append({'when': {direction: 'true'}, 'apply': {'model': mod(f'block/{stem}_{direction}')}})
                blockstate(name, {'multipart': parts})
                block_item(name, f'{stem}_inventory')
                if material == 'steel' and kind == 'item':
                    for device, (accent, component) in devices.items():
                        variant = f'{device}_{size}'
                        special_pipes[variant] = [mod(name), component]
                        marks = []
                        def band(start, end, texture):
                            marks.append({'from':start, 'to':end, 'faces':{
                                face:{'texture':texture,'uv':[0,0,16,16]} for face in directions}})
                        # One amber stop band, two red bands, or a cyan selector with a dark inset.
                        outer = lo - .32
                        for axis in range(3):
                            offsets = [-1.2, .45] if device == 'diversion_item_pipe' else [-.65]
                            for offset in offsets:
                                for corner in (outer, 16-outer-.72):
                                    start = [outer, outer, outer]
                                    end = [16-outer, 16-outer, 16-outer]
                                    start[axis], end[axis] = 8+offset, 8+offset+(.75 if len(offsets)>1 else 1.3)
                                    start[(axis+1)%3], end[(axis+1)%3] = corner, corner+.72
                                    band(start, end, '#accent')
                        if device == 'item_sorter':
                            band([lo-.45,hi-.25,lo-.45],[hi+.45,hi+.55,hi+.45],'#panel')
                            for j, key in enumerate(('#accent','#lamp','#accent')):
                                band([6.35+j*1.25,hi+.55,7.35],[7.15+j*1.25,hi+.68,8.65],key)
                        variant_tex = dict(textures, accent=f'minecraft:block/{accent}_concrete',
                                           panel='minecraft:block/black_concrete',lamp='minecraft:block/lime_concrete')
                        base = {'parent':'minecraft:block/block','render_type':'minecraft:cutout','textures':variant_tex}
                        block_model(variant, dict(base, elements=marks))
                        block_model(variant+'_inventory', dict(base, elements=inv_elements+marks))
                        blockstate(variant, {'multipart':parts+[{'apply':{'model':mod('block/'+variant)}}]})
                        block_item(variant, variant+'_inventory')

# All recipe declarations use the same layouts as the observed 39-item slice.
# Tool remainder is implemented by the native item classes on each platform.
R = {
 'treetap':([' P ','PPP','P  '], {'P':'#minecraft:planks'},1),
 'rubber_bark_blade':([' P','S '], {'P':'mhera:iron_plate','S':'minecraft:stick'},1),
 'forge_hammer':(['II ','ISS','II '], {'I':'minecraft:iron_ingot','S':'minecraft:stick'},1),
 'cutter':(['P P',' P ','I I'], {'P':'mhera:iron_plate','I':'minecraft:iron_ingot'},1),
 'circuit':(['CCC','RPR','CCC'], {'C':'mhera:insulated_copper_cable','R':'minecraft:redstone','P':'mhera:iron_plate'},1),
 'machine':(['PPP','P P','PPP'], {'P':'mhera:iron_plate'},1),
 're_battery':([' C ','TRT','TRT'], {'C':'mhera:insulated_tin_cable','T':'mhera:tin_casing','R':'minecraft:redstone'},1),
 'iron_furnace':([' P ','P P','PFP'], {'P':'mhera:iron_plate','F':'minecraft:furnace'},1),
 'generator':([' B ','PPP',' F '], {'B':'mhera:re_battery','P':'mhera:iron_plate','F':'mhera:iron_furnace'},1),
 'batbox':(['PCP','BBB','PPP'], {'P':'#minecraft:planks','C':'mhera:insulated_tin_cable','B':'mhera:re_battery'},1),
 'macerator':(['FFF','CMC',' E '], {'F':'minecraft:flint','C':'minecraft:cobblestone','M':'mhera:machine','E':'mhera:circuit'},1),
 'electric_furnace':([' C ','RFR'], {'C':'mhera:circuit','R':'minecraft:redstone','F':'mhera:iron_furnace'},1),
 'compressor':(['S S','SMS','SCS'], {'S':'minecraft:stone','M':'mhera:machine','C':'mhera:circuit'},1),
 'extractor':(['TMT','TCT'], {'T':'mhera:treetap','M':'mhera:machine','C':'mhera:circuit'},1),
 'bronze_pickaxe':(['BBB',' S ',' S '], {'B':'mhera:bronze_ingot','S':'minecraft:stick'},1),
 'bronze_helmet':(['BBB','B B'], {'B':'mhera:bronze_ingot'},1),
 'bronze_chestplate':(['B B','BBB','BBB'], {'B':'mhera:bronze_ingot'},1),
 'bronze_leggings':(['BBB','B B','B B'], {'B':'mhera:bronze_ingot'},1),
 'bronze_boots':(['B B','B B'], {'B':'mhera:bronze_ingot'},1),
}
shapeless = {
 'iron_plate':(['minecraft:iron_ingot','mhera:forge_hammer'],1),
 'copper_plate':(['minecraft:copper_ingot','mhera:forge_hammer'],1),
 'tin_plate':(['mhera:tin_ingot','mhera:forge_hammer'],1),
 'tin_casing':(['mhera:tin_plate','mhera:forge_hammer'],2),
 'copper_cable':(['mhera:copper_plate','mhera:cutter'],2),
 'tin_cable':(['mhera:tin_plate','mhera:cutter'],3),
 'insulated_copper_cable':(['mhera:rubber','mhera:copper_cable'],1),
 'insulated_tin_cable':(['mhera:rubber','mhera:tin_cable'],1),
 'bronze_dust':(['mhera:tin_dust'] + ['mhera:copper_dust'] * 3,4),
}
if extended_energy:
    shapeless['insulated_iron_cable']=(['mhera:rubber','mhera:iron_cable'],1)
    shapeless['double_insulated_iron_cable']=(['mhera:rubber','mhera:insulated_iron_cable'],1)
    shapeless['triple_insulated_iron_cable']=(['mhera:rubber','mhera:double_insulated_iron_cable'],1)
    R['detector_cable']=([' C ','RIR',' R '],{'C':'mhera:circuit','R':'minecraft:redstone',
        'I':'mhera:triple_insulated_iron_cable'},1)
    R['splitter_cable']=([' R ','ILI',' R '],{'R':'minecraft:redstone','I':'mhera:triple_insulated_iron_cable',
        'L':'minecraft:lever'},1)
if args.logistics:
    for material in ('bronze','steel'):
        for size,count in [('tiny',6),('small',3),('medium',2),('large',1)]:
            fluid=f'{material}_fluid_pipe_{size}'
            item=f'{material}_item_pipe_{size}'
            component=f'mhera:{material}_' + ('casing' if size in ('tiny','small') else 'plate')
            pattern=['PPP','   ','PPP'] if size in ('tiny','medium') else ['P P','P P','P P']
            R[fluid]=(pattern,{'P':component},count)
            shapeless[item]=([mod(fluid),'minecraft:hopper'],1)
    for variant, ingredients in special_pipes.items():
        shapeless[variant] = (ingredients, 1)
    # Bronze is confirmed by the live recipe book; steel requires a separate
    # production route and must not acquire an invented hammer shortcut.
    shapeless['bronze_plate']=(['mhera:bronze_ingot','mhera:forge_hammer'],1)
    shapeless['bronze_casing']=(['mhera:bronze_plate','mhera:forge_hammer'],2)
    shapeless['gold_plate']=(['minecraft:gold_ingot','mhera:forge_hammer'],1)
    shapeless['gold_casing']=(['mhera:gold_plate','mhera:forge_hammer'],2)
    shapeless['gold_cable']=(['mhera:gold_plate','mhera:cutter'],4)
    shapeless['insulated_gold_cable']=(['mhera:rubber','mhera:gold_cable'],1)
    shapeless['double_insulated_gold_cable']=(['mhera:rubber','mhera:insulated_gold_cable'],1)
    R['wrench']=(['B B','BBB',' B '],{'B':'mhera:bronze_ingot'},1)
    R['wrench_down']=([' B ','BBB','B B'],{'B':'mhera:bronze_ingot'},1)
    R['crowbar']=([' DB','DBD','BD '],{'D':'minecraft:red_dye','B':'mhera:bronze_ingot'},1)
    R['empty_cell']=(['TGT'],{'T':'mhera:tin_casing','G':'minecraft:glass_pane'},4)
    for material in ('bronze','iron','steel'):
        R[material+'_tank']=(['PCP','C C','PCP'],{'P':f'mhera:{material}_plate','C':'mhera:empty_cell'},1)
    for mode, actuator in (('extraction', 'piston'), ('injection', 'dropper')):
        shapeless['pipe_' + mode + '_nozzle'] = (
            ['mhera:bronze_casing', 'mhera:bronze_casing', 'mhera:bronze_fluid_pipe_tiny', 'minecraft:' + actuator], 1)
    shapeless['pump_cover_lv']=(['mhera:bronze_fluid_pipe_medium','minecraft:piston','mhera:insulated_copper_cable'],1)
    shapeless['pump_cover_mv']=(['mhera:steel_fluid_pipe_medium','minecraft:piston','mhera:insulated_gold_cable'],1)
    R['compressed_gas_jetpack'] = (['ICI', 'TFT', 'R R'], {
        'I': mod('iron_casing'), 'C': mod('circuit'), 'T': mod('tin_casing'),
        'F': mod('fluid_cell'), 'R': mod('rubber')}, 1)
    # Add-ons can supply more casing materials without registering a second saber.
    data(('tags/items/' if forge else 'tags/item/') + 'quantum_saber_casings',
         {'replace': False, 'values': ['mhera:iridium']})
    R['quantum_saber'] = ([' C ', 'ISI'], {
        'C': mod('lapotron_crystal'), 'S': mod('nano_saber'), 'I': '#mhera:quantum_saber_casings'}, 1)
    R['high_voltage_electric_jetpack'] = (['AEA', 'AJA'], {
        'A': mod('alloy'), 'E': mod('energy_crystal'), 'J': mod('electric_jetpack')}, 1)
    R['lead_acid_battery'] = (['PCP', 'BSB', 'PRP'], {
        'P': mod('lead_plate'), 'C': mod('double_insulated_gold_cable'),
        'B': mod('advanced_re_battery'), 'S': mod('sulfur_dust'), 'R': mod('rubber')}, 1)
    R['lithium_iron_phosphate_battery'] = (['GCG', 'ILI', 'PDP'], {
        'G': mod('carbon_plate'), 'C': mod('advanced_circuit'), 'I': mod('iron_plate'),
        'L': mod('lapotron_crystal'), 'P': 'minecraft:bone_meal', 'D': mod('lithium_dust')}, 1)
    R['ternary_lithium_battery'] = (['GCG', 'DLD', 'PIP'], {
        'G': mod('carbon_plate'), 'C': mod('advanced_circuit'), 'D': mod('lithium_dust'),
        'L': mod('lithium_iron_phosphate_battery'), 'P': mod('gold_plate'), 'I': mod('iridium_shard')}, 1)
    R['uhv_storage'] = (['PCP', 'TST', 'GAG'], {
        'P': mod('lithium_iron_phosphate_battery'), 'C': mod('uhv_cable'),
        'T': mod('ternary_lithium_battery'), 'S': mod('mfsu'),
        'G': mod('carbon_plate'), 'A': mod('advanced_circuit')}, 1)
    R['uhv_storage_chargepad'] = (['PCP', 'WSW'], {
        'P': 'minecraft:heavy_weighted_pressure_plate', 'C': mod('advanced_circuit'),
        'W': mod('coil'), 'S': mod('uhv_storage')}, 1)
# Independent recipes keep replacements affordable without consuming lower tiers.
R['uhv_cable'] = (['GGG', 'CIC', 'GGG'], {'G': mod('glass_fibre_cable'), 'C': mod('carbon_plate'), 'I': mod('iridium_shard')}, 6)
for cable in ('detector_cable','splitter_cable'):
    shapeless['high_speed_'+cable] = ([mod(cable),mod('uhv_cable')],1)
recipe_dir = 'recipes/' if forge else 'recipe/'
def ingredient(name):
    name = common_tag_for(name, forge)
    if newest: return name
    return {('tag' if name.startswith('#') else 'item'): name.removeprefix('#')}
def result(name,count=1):
    return {('item' if forge else 'id'): mod(name), 'count': count}
for name, (pattern, keys, count) in R.items():
    data(recipe_dir + name, {'type': 'minecraft:crafting_shaped', 'pattern': pattern,
        'key': {k: ingredient(v) for k,v in keys.items()},
        'result': result('wrench' if name == 'wrench_down' else name,count)})
for name, (inputs,count) in shapeless.items():
    data(recipe_dir + name, {'type':'minecraft:crafting_shapeless', 'ingredients':[ingredient(x) for x in inputs], 'result': result(name,count)})
# Gypsum is reversible only as an intact storage block. Use exact items for
# reinforced insulation, preserving the normal rubber recipes.
for name, source, product, count in (
    ('gypsum_block', ['gypsum_dust'] * 4, 'gypsum_block', 1),
    ('gypsum_dust_from_block', ['gypsum_block'], 'gypsum_dust', 4),
    ('gypsum_board', ['gypsum_dust', 'minecraft:paper'] * 2, 'gypsum_board', 2),
    ('reinforced_copper_cable', ['reinforced_rubber', 'copper_cable'], 'insulated_copper_cable', 1),
    ('reinforced_tin_cable', ['reinforced_rubber', 'tin_cable'], 'insulated_tin_cable', 1),
):
    data(recipe_dir + name, {'type': 'minecraft:crafting_shapeless',
        'ingredients': [ingredient(x if ':' in x else mod(x)) for x in source],
        'result': result(product, count)})
base_smelting=[('steel_dust','steel_ingot',0.0),('raw_tin','tin_ingot',0.5),('resin','rubber',0.3),('bronze_dust','bronze_ingot',0.0)]
for source, product, xp in base_smelting:
    data(recipe_dir + product + '_from_' + source, {'type':'minecraft:smelting', 'ingredient':ingredient(mod(source)),
        'result': mod(product) if forge else {'id': mod(product)}, 'experience':xp, 'cookingtime':200})
if materials_enabled:
    # Conditioned fallback for known providers. The loader replaces this reserved family
    # with one concrete tag winner, including modpack-defined ingot IDs.
    for metal, ingots in {
            'osmium': ('mekanism:ingot_osmium',),
            'nickel': ('thermal:nickel_ingot',),
            'zinc': ('create:zinc_ingot',),
    }.items():
        condition_ns = 'forge' if forge else 'neoforge'
        present = []
        for ingot in ingots:
            exists = ({'type': 'neoforge:registered', 'registry': 'minecraft:item', 'value': ingot}
                      if newest else {'type': condition_ns + ':item_exists', 'item': ingot})
            conditions = [exists, {'type': condition_ns + ':not', 'value': {
                'type': condition_ns + ':tag_empty',
                'tag': ('forge' if forge else 'c') + ':ingots/' + metal,
            }}] + [{'type': condition_ns + ':not', 'value': earlier} for earlier in present]
            present.append(exists)
            for source in ('crushed_' + metal, 'purified_' + metal, metal + '_dust'):
                data(recipe_dir + 'ore_compat/' + source, {
                    'type': 'minecraft:smelting',
                    ('conditions' if forge else 'neoforge:conditions'): conditions,
                    'ingredient': ingredient(mod(source)),
                    'result': ingot if forge else {'id': ingot},
                    'experience': 0.0, 'cookingtime': 200,
                })
    observed = json.loads((Path(__file__).parent / 'observed-material-recipes.json').read_text(encoding='utf-8'))
    current_names = set(R) | set(shapeless)
    for entry in observed['recipes']:
        source_name=entry['source_id'].split('/',1)[1]
        if source_name in current_names:
            continue
        output=entry['output']
        if entry['kind']=='smelting' and (
                entry['ingredient'] in REDUNDANT_DEEPSLATE_ORES
                or any(entry['ingredient']==mod(source) and output==mod(product)
                       for source,product,_ in base_smelting)):
            continue
        stack={('item' if forge else 'id'):output,'count':entry['count']}
        if entry['kind']=='shaped':
            alphabet=iter('ABCDEFGHI')
            symbols={}
            pattern=[]
            for row in entry['shape']:
                line=''
                for item in row:
                    if item is None:line+=' '
                    else:
                        if item not in symbols:symbols[item]=next(alphabet)
                        line+=symbols[item]
                pattern.append(line)
            recipe={'type':'minecraft:crafting_shaped','pattern':pattern,
                    'key':{symbol:ingredient(item) for item,symbol in symbols.items()},'result':stack}
        elif entry['kind']=='shapeless':
            recipe={'type':'minecraft:crafting_shapeless','ingredients':[ingredient(x) for x in entry['ingredients']],
                    'result':stack}
        else:
            recipe={'type':'minecraft:smelting','ingredient':ingredient(entry['ingredient']),
                    'result':output if forge else {'id':output},'experience':entry['xp'],
                    'cookingtime':entry['duration_ticks']}
        data(recipe_dir+'observed/'+source_name,recipe)

# Native loot tables and tool tags; the platform block implementation controls harvest requirements.
loot_dir = 'loot_tables/blocks/' if forge else 'loot_table/blocks/'
tag_dir = 'tags/blocks/' if forge else 'tags/block/'
survives = {'condition':'minecraft:survives_explosion'}
def self_drop(name):
    data(loot_dir + name, {'type':'minecraft:block','pools':[{'rolls':1,'conditions':[survives],
        'entries':[{'type':'minecraft:item','name':mod(name)}]}]})
for name in ('rubber_log','rubber_sapling','machine','iron_furnace','generator','batbox','macerator',
             'electric_furnace','compressor','extractor','copper_cable','insulated_copper_cable','tin_cable','insulated_tin_cable'):
    self_drop(name)
if extended_energy:
    for name in ('cesu','mfe','mfsu','uhv_storage'):
        self_drop(name)
    for name,_,_,_,_ in cables[4:]:
        self_drop(name)
if args.logistics:
    for name in special_pipes:
        self_drop(name)
    for name in ('bronze_tank','iron_tank','steel_tank','iridium_tank'):
        self_drop(name)
    for material in ('bronze','steel'):
        for kind in ('item','fluid'):
            for size in ('tiny','small','medium','large'):
                self_drop(f'{material}_{kind}_pipe_{size}')
# Ordinary macerator mining recovers the casing; the wrench path is handled by the block.
data(loot_dir + 'macerator', {'type':'minecraft:block','pools':[{'rolls':1,'conditions':[survives],
    'entries':[{'type':'minecraft:item','name':mod('machine')}]}]})
if forge:
    silk_pred = {'enchantments':[{'enchantment':'minecraft:silk_touch','levels':{'min':1}}]}
else:
    silk_pred = {'predicates':{'minecraft:enchantments':[{'enchantments':'minecraft:silk_touch','levels':{'min':1}}]}}
silk = {'condition':'minecraft:match_tool','predicate':silk_pred}
for name in ('tin_ore','deepslate_tin_ore'):
    data(loot_dir + name, {'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:alternatives','children':[
        {'type':'minecraft:item','name':mod(name),'conditions':[silk]},
        {'type':'minecraft:item','name':mod('raw_tin'),'functions':[{'function':'minecraft:apply_bonus',
            'enchantment':'minecraft:fortune','formula':'minecraft:ore_drops'}, {'function':'minecraft:explosion_decay'}]}]}]}]})
shears = {'condition':'minecraft:match_tool','predicate':{'tag':'forge:shears'} if forge else {'items':'#c:tools/shear'}}
data(loot_dir + 'rubber_leaves', {'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:alternatives','children':[
    {'type':'minecraft:item','name':mod('rubber_leaves'),'conditions':[{'condition':'minecraft:alternative' if legacy_1192 else 'minecraft:any_of','terms':[shears,silk]}]},
    {'type':'minecraft:item','name':mod('rubber_sapling'),'conditions':[survives,{'condition':'minecraft:table_bonus',
      'enchantment':'minecraft:fortune','chances':[1/35, 1/28, 1/21, 1/14, 1/7]}]}]}]}]})
def minecraft_tag(path, values):
    write('data/minecraft/' + tag_dir + path, {'replace':False,'values':[mod(x) for x in values]})
pickaxe = ['tin_ore','deepslate_tin_ore','machine','iron_furnace','generator','batbox','macerator',
    'electric_furnace','compressor','extractor','copper_cable','insulated_copper_cable','tin_cable','insulated_tin_cable']
if extended_energy:
    pickaxe += ['cesu','mfe','mfsu','uhv_storage','uhv_storage_chargepad'] + [name for name,_,_,_,_ in cables[4:]]
if args.logistics:
    pickaxe.extend(special_pipes)
    pickaxe += ['bronze_tank','iron_tank','steel_tank','iridium_tank']
    pickaxe += [f'{material}_{kind}_pipe_{size}' for material in ('bronze','steel')
                for kind in ('item','fluid') for size in ('tiny','small','medium','large')]
pickaxe += ['iron_storage_box','bronze_storage_box','steel_storage_box','iridium_storage_box','personal_chest','fluid_recycler','fluid_spreader','kinetic_transmitter','tank']

minecraft_tag('mineable/pickaxe', pickaxe)
minecraft_tag('needs_stone_tool', ('tin_ore','deepslate_tin_ore'))
minecraft_tag('mineable/axe', ('rubber_log','wooden_storage_box'))
minecraft_tag('logs', ('rubber_log',))
minecraft_tag('leaves', ('rubber_leaves',))

# Vanilla tree and ore definitions; loader biome modifier adds them to real worlds.
ore = {'type':'minecraft:ore','config':{'size':8,'discard_chance_on_air_exposure':0.0,'targets':[
 {'target':{'predicate_type':'minecraft:tag_match','tag':'minecraft:stone_ore_replaceables'},'state':{'Name':mod('tin_ore')}},
 {'target':{'predicate_type':'minecraft:tag_match','tag':'minecraft:deepslate_ore_replaceables'},'state':{'Name':mod('deepslate_tin_ore')}}]}}
data('worldgen/configured_feature/tin_ore', ore)
data('worldgen/placed_feature/tin_ore', {'feature':mod('tin_ore'),'placement':[
 {'type':'minecraft:count','count':12},{'type':'minecraft:in_square'}, {'type':'minecraft:height_range',
 'height':{'type':'minecraft:uniform','min_inclusive':{'absolute':-24},'max_inclusive':{'absolute':64}}}, {'type':'minecraft:biome'}]})
def state(name, **properties): return {'Name':mod(name),'Properties':properties}
wood_states = [{'data':state('rubber_log',axis='y',resin_hole=hole), 'weight':6 if hole=='none' else 1}
               for hole in ('none','wet_north','wet_east','wet_south','wet_west')]
tree_config = {
 'decorators':[], 'foliage_placer':{'type':'minecraft:fancy_foliage_placer','height':4,'offset':4,'radius':2},
 'foliage_provider':{'type':'minecraft:simple_state_provider','state':state('rubber_leaves',distance='7',persistent='false',waterlogged='false')},
 'ignore_vines':True, 'minimum_size':{'type':'minecraft:two_layers_feature_size','limit':1,'lower_size':0,'upper_size':1},
 'trunk_placer':{'type':'minecraft:fancy_trunk_placer','base_height':7,'height_rand_a':3,'height_rand_b':1},
 'trunk_provider':{'type':'minecraft:weighted_state_provider','entries':wood_states}}
if newest:
    tree_config['below_trunk_provider']={'type':'minecraft:simple_state_provider','state':{'Name':'minecraft:dirt'}}
else:
    tree_config['dirt_provider']={'type':'minecraft:simple_state_provider','state':{'Name':'minecraft:dirt'}}
    tree_config['force_dirt']=False
data('worldgen/configured_feature/rubber_tree', {'type':'minecraft:tree','config':tree_config})
rubber_ground = {'type': 'minecraft:any_of', 'predicates': [
    {'type': 'minecraft:would_survive', 'state': state('rubber_sapling', stage='0')},
    {'type': 'minecraft:all_of', 'predicates': [
        {'type': 'minecraft:matching_blocks', 'offset': [0, -1, 0], 'blocks': ['minecraft:snow_block']},
        {'type': 'minecraft:matching_block_tag', 'offset': [0, -2, 0], 'tag': 'minecraft:dirt'},
    ]},
]}
loader='forge' if forge else 'neoforge'
def add_feature(name, biomes, step):
    data(loader + '/biome_modifier/add_' + name, {'type':loader + ':add_features',
         'biomes':biomes, 'features':mod(name), 'step':step})

add_feature('tin_ore', '#minecraft:is_overworld', 'underground_ores')

# Biome modifiers run after vanilla trees and undergrowth. Look through leaves, but
# keep fluids and trunks as obstructions so the soil test rejects submerged sites.
def rubber_trees(name, tag, biomes, chance=1):
    placement = [] if chance == 1 else [{'type':'minecraft:rarity_filter', 'chance':chance}]
    placement.extend([
        {'type':'minecraft:in_square'},
        {'type':'minecraft:heightmap', 'heightmap':'MOTION_BLOCKING_NO_LEAVES'},
        {'type':'minecraft:biome'},
        {'type':'minecraft:block_predicate_filter', 'predicate':rubber_ground},
    ])
    data('worldgen/placed_feature/' + name, {'feature':mod('rubber_tree'), 'placement':placement})
    data('tags/worldgen/biome/' + tag, {'replace':False, 'values':biomes})
    add_feature(name, '#' + mod(tag), 'vegetal_decoration')

rubber_trees('rubber_tree', 'has_rubber_trees', [
    '#minecraft:is_forest', '#minecraft:is_jungle', 'minecraft:windswept_forest',
    {'id':'minecraft:cherry_grove', 'required':False},
])
rubber_trees('rubber_tree_sparse', 'has_sparse_rubber_trees', [
    'minecraft:plains', 'minecraft:sunflower_plains', 'minecraft:snowy_plains', 'minecraft:ice_spikes',
], chance=12)

repo = Path(__file__).resolve().parents[2]
# The game stitches Machinera sprite names only when its atlas definition explicitly includes them.
# Minecraft 1.19.3+ (including Forge 1.20.1) requires directory sources for plural blocks/ and items/.
# Since Minecraft 26 the item atlas is separate; block models used in inventories keep block sprites.
if not legacy_1192:
    blocks = {"type":"minecraft:directory", "source":"blocks", "prefix":"blocks/"}
    items = {"type":"minecraft:directory", "source":"items", "prefix":"items/"}
    write("assets/minecraft/atlases/blocks", {"sources":[blocks] if newest else [blocks, items]})
    if newest:
        write("assets/minecraft/atlases/items", {"sources":[items]})

# Curios 5.x on Forge 1.20.1 uses data-driven entity slot bindings alongside plural item tags.
if args.target == 'forge-1.20.1':
    write("data/curios/tags/items/back", {
        "replace": False,
        "values": [
            "mhera:batpack",
            "mhera:advanced_batpack",
            "mhera:energy_pack",
            "mhera:electric_jetpack",
            "mhera:compressed_gas_jetpack", "mhera:jetpack", "mhera:high_voltage_electric_jetpack",
        ],
    })
    write("data/mhera/curios/entities/back", {
        "entities": ["minecraft:player"],
        "slots": ["back"],
    })

generate_world(repo, out, args.target, write)
generate_advancements(repo, args.target, write)
generate_families(repo, out, args.target, write)
if not materials_enabled:
    # Supply the base bronze recipe's dust tags without enabling optional industrial recipes.
    for metal in ('copper', 'tin'):
        item_sprite(f'{metal}_dust', f'items/resource/dust/{metal}')
generate_common_tags(repo, out, forge, newest, write)

# Vanilla's slow_bouncy tag also contains stone, bricks and other unrelated blocks.
if args.target == 'neoforge-26.2':
    data('tags/item/sulfur_blocks', {'replace': False, 'values': ['minecraft:sulfur']})
    data('tags/item/potent_sulfur_blocks', {'replace': False, 'values': ['minecraft:potent_sulfur']})
    data('mhera_recipes/extractor/sulfur_to_sulfur_dust', {
        'input': {'tag': 'mhera:sulfur_blocks', 'count': 4},
        'output': {'item': 'mhera:sulfur_dust', 'count': 1},
    })
    data('mhera_recipes/centrifuge/potent_sulfur_to_sulfur_dust', {
        'input': {'tag': 'mhera:potent_sulfur_blocks', 'count': 1},
        'outputs': [
            {'item': 'mhera:sulfur_dust', 'count': 1},
            {'item': 'minecraft:gunpowder', 'count': 1},
        ],
    })

# The original Classic game profile has distinct machine IDs that coexist with Experimental.
classic = json.loads((repo / "spec/registry/classic-playable-recipes.json").read_text())
for entry in classic["recipes"]:
    if "pattern" in entry:
        recipe = {"type": "minecraft:crafting_shaped", "pattern": entry["pattern"],
                  "key": {k: ingredient(v) for k, v in entry["key"].items()}}
    else:
        recipe = {"type": "minecraft:crafting_shapeless",
                  "ingredients": [ingredient(v) for v in entry["ingredients"]]}
    recipe["result"] = result(entry["output"], entry["count"])
    data(recipe_dir + "classic/" + entry["output"], recipe)

# One solid UU replaces part of a component recipe. Keep each shortcut separate from
# the ordinary recipe so a data pack can override either one independently.
uu_shortcuts = {
    'circuit': ['mhera:iron_plate', 'minecraft:redstone', 'minecraft:redstone'],
    'advanced_circuit': ['mhera:circuit', 'minecraft:glowstone_dust', 'minecraft:glowstone_dust'],
    'electric_motor': ['mhera:coil', 'minecraft:iron_ingot'],
    'carbon_mesh': ['mhera:carbon_fibre'],
    'raw_crystal_memory': ['mhera:silicon_dioxide_dust', 'mhera:silicon_dioxide_dust', 'mhera:obsidian_dust'],
}
for output, parts in uu_shortcuts.items():
    data(recipe_dir + 'uu/' + output, {
        'type': 'minecraft:crafting_shapeless',
        'ingredients': [ingredient(part) for part in ['mhera:uu_matter', *parts]],
        'result': result(output),
    })

if args.logistics:
    generate_cell_recipes(repo, forge, newest, write)

# Workshop machines and dedicated upgrades
workshop_crafting = {
    'alloy_furnace': (
        ['PHP', 'CFC', 'PMP'],
        {'P': mod('copper_plate'), 'H': 'minecraft:hopper', 'C': mod('coil'),
         'F': mod('electric_furnace'), 'M': mod('advanced_machine')},
        1,
    ),
    'chemical_reaction_pool': (
        ['GTG', 'CMC', 'PWP'],
        {'G': 'minecraft:glass', 'T': mod('tank'), 'C': mod('circuit'),
         'M': mod('machine'), 'P': mod('iron_plate'), 'W': mod('insulated_copper_cable')},
        1,
    ),
    'heated_chemical_reaction_pool': (
        ['HCH', 'APA', 'BEB'],
        {'H': mod('heat_conductor'), 'C': mod('coil'), 'A': mod('advanced_circuit'),
         'P': mod('chemical_reaction_pool'), 'B': mod('copper_plate'),
         'E': mod('electric_heat_generator')},
        1,
    ),
    'fluid_tank_expansion_upgrade': (
        ['PTP', 'ECE', 'PPP'],
        {'P': mod('tin_plate'), 'T': mod('iron_tank'),
         'E': mod('empty_cell'), 'C': mod('circuit')},
        1,
    ),
    'item_tray_upgrade': (
        ['PBP', 'RCR', 'PPP'],
        {'P': mod('iron_plate'), 'B': mod('iron_storage_box'),
         'R': 'minecraft:piston', 'C': mod('circuit')},
        1,
    ),
    'rapid_reaction_upgrade': (
        ['PHP', 'MAM', 'PHP'],
        {'P': mod('copper_plate'), 'H': mod('heat_conductor'),
         'M': mod('electric_motor'), 'A': mod('advanced_circuit')},
        1,
    ),
    'magnetic_stirring_upgrade': (
        ['FLF', 'RCR', 'FLF'],
        {'F': mod('iron_fence'), 'L': mod('coil'),
         'R': 'minecraft:redstone', 'C': mod('circuit')},
        1,
    ),
    'kinetic_transmitter': (
        ['CSC', 'SMS', 'CSC'],
        {'C': mod('iron_casing'), 'S': mod('iron_shaft'), 'M': mod('machine')},
        1,
    ),
}
for cname, (pattern, keys, count) in workshop_crafting.items():
    data(recipe_dir + cname, {
        'type': 'minecraft:crafting_shaped',
        'pattern': pattern,
        'key': {k: ingredient(v) for k, v in keys.items()},
        'result': result(cname, count),
    })

# Emit datapack JSON definitions for all Chemical Reaction Pool recipes (data/mhera/chemical_reaction/*.json)
_CHEM_TAG_NEO = {
    'forge:cobblestone': 'c:cobblestones',
    'forge:sand': 'c:sands',
    'forge:gravel': 'c:gravels',
}
with (repo / 'spec/registry/chemical-reaction-recipes.tsv').open(encoding='utf-8') as stream:
    for row in csv.DictReader(stream, delimiter='\t'):
        rid = row['id'].strip()
        stem = rid.split(':', 1)[1].removeprefix('chemical_reaction/')
        def parse_fluids(cell):
            if not cell.strip():
                return []
            items = []
            for tok in cell.split(','):
                fid, amt = tok.strip().rsplit('@', 1)
                items.append({'fluid': fid.strip(), 'amount': int(amt.strip())})
            return items
        def parse_item_in(cell):
            if not cell.strip():
                return []
            items = []
            for tok in cell.split(','):
                ref, cnt = tok.strip().rsplit('@', 1)
                ref = ref.strip()
                if ref.startswith('#'):
                    raw_tag = ref[1:]
                    if not forge:
                        raw_tag = _CHEM_TAG_NEO.get(raw_tag, 'c:' + raw_tag[6:] if raw_tag.startswith('forge:') else raw_tag)
                    items.append({'tag': raw_tag, 'count': int(cnt.strip())})
                else:
                    items.append({'item': ref, 'count': int(cnt.strip())})
            return items
        def parse_item_out(cell):
            if not cell.strip():
                return []
            items = []
            for tok in cell.split(','):
                ref, cnt = tok.strip().rsplit('@', 1)
                items.append({'item': ref.strip(), 'count': int(cnt.strip())})
            return items
        payload = {
            'fluid_inputs': parse_fluids(row['fluid_inputs']),
            'item_inputs': parse_item_in(row['item_inputs']),
            'fluid_outputs': parse_fluids(row['fluid_outputs']),
            'item_outputs': parse_item_out(row['item_outputs']),
            'duration': int(row['duration'].strip()),
            'fe_per_tick': int(row['energy_per_tick'].strip()),
        }
        heat_tier = (row.get('heat_tier') or '').strip().lower()
        if heat_tier and heat_tier != 'none':
            payload['heat_tier'] = heat_tier
        mods = row.get('required_mods', '-')
        if mods and mods != '-':
            payload['required_mods'] = mods.split(',')
        data('chemical_reaction/' + stem, payload)
        if stem == 'wood_pulp_paper':
            # Resolve exact, versioned overworld log and wood IDs. Never accept stems,
            # planks, or a tag that a pack could expand to include processed paper.
            with (repo / 'spec/registry/processing-tags.tsv').open(encoding='utf-8') as tags:
                for row_tags in csv.reader(tags, delimiter='\t'):
                    if len(row_tags) != 2:
                        continue
                    tag, values = row_tags
                    if not tag.endswith('_logs') or not tag.startswith(('minecraft:', 'mhera:')):
                        continue
                    if (legacy_1192 and tag == 'minecraft:cherry_logs') or (
                            not newest and tag == 'minecraft:pale_oak_logs'):
                        continue
                    for log in values.split(','):
                        if log == 'minecraft:oak_log':
                            continue
                        data('chemical_reaction/wood_pulp_paper_' + log.split(':')[1], {
                            **payload,
                            'item_inputs': [payload['item_inputs'][0], {'item': log, 'count': 2}],
                        })
        # Oxidation changes the surface, never the shape or count. Only generate
        # unwaxed variants that are items in the selected vanilla version.
        if stem in ('clean_exposed_copper', 'clean_weathered_copper', 'clean_oxidized_copper'):
            stage = stem.split('_')[1]
            shapes = ['cut_copper', 'cut_copper_slab', 'cut_copper_stairs']
            if not forge:
                shapes += ['chiseled_copper', 'copper_grate', 'copper_bulb', 'copper_door', 'copper_trapdoor']
            if newest:
                shapes += ['copper_chest', 'copper_golem_statue', 'copper_bars', 'copper_chain',
                           'copper_lantern', 'lightning_rod']
            for shape in shapes:
                data(f'chemical_reaction/{stem}_{shape}', {
                    **payload,
                    'item_inputs': [{'item': f'minecraft:{stage}_{shape}', 'count': 8}],
                    'item_outputs': [{'item': 'minecraft:' + shape, 'count': 8}],
                })

# Emit optional cross-mod data-driven recipes guarded by required_mods and load-time presence pruning.
tag_ns = 'forge' if forge else 'c'

cross_mod_chemical_reactions = {
    'alkali_mana_slag_leaching': {
        'required_mods': ['avera'],
        'fluid_inputs': [
            {'fluid': 'mhera:sodium_hydroxide', 'amount': 250},
            {'fluid': 'avera:inorganic_mana', 'amount': 200},
        ],
        'item_inputs': [
            {'item': 'mhera:slag', 'count': 2},
            {'item': 'mhera:stone_dust', 'count': 2},
            {'tag': f'{tag_ns}:dusts/sulfur', 'count': 1},
        ],
        'fluid_outputs': [
            {'fluid': 'mhera:hot_water', 'amount': 200},
        ],
        'item_outputs': [
            {'item': 'mhera:lapis_dust', 'count': 3},
            {'item': 'mhera:silicon_dioxide_dust', 'count': 1},
        ],
        'duration': 180,
        'fe_per_tick': 64,
        'heat_tier': 'medium',
    },
    'hot_spring_coolant': {
        'required_mods': ['avera'],
        'fluid_inputs': [
            {'fluid': 'avera:healing_hot_spring', 'amount': 500},
            {'fluid': 'mhera:distilled_water', 'amount': 500},
        ],
        'item_inputs': [
            {'tag': f'{tag_ns}:dusts/lapis', 'count': 2},
        ],
        'fluid_outputs': [
            {'fluid': 'mhera:coolant', 'amount': 1000},
        ],
        'item_outputs': [],
        'duration': 100,
        'fe_per_tick': 48,
    },
    'natural_gas_unstable_mana': {
        'required_mods': ['ecera', 'avera'],
        'fluid_inputs': [
            {'fluid': 'avera:inorganic_mana', 'amount': 500},
            {'fluid': 'avera:organic_mana', 'amount': 500},
            {'fluid': 'ecera:natural_gas', 'amount': 500},
        ],
        'item_inputs': [],
        'fluid_outputs': [
            {'fluid': 'avera:unstable_mana', 'amount': 1200},
            {'fluid': 'mhera:hot_water', 'amount': 250},
        ],
        'item_outputs': [],
        'duration': 160,
        'fe_per_tick': 96,
        'heat_tier': 'medium',
    },
    'chloralkali_mana_sunnarium': {
        'required_mods': ['ecera', 'avera'],
        'fluid_inputs': [
            {'fluid': 'mhera:chlorine', 'amount': 500},
            {'fluid': 'avera:inorganic_mana', 'amount': 500},
            {'fluid': 'mhera:heavy_water', 'amount': 500},
        ],
        'item_inputs': [
            {'item': 'avera:divine_crystal_dust', 'count': 2},
            {'tag': f'{tag_ns}:dusts/glowstone', 'count': 2},
            {'item': 'mhera:energium_dust', 'count': 1},
        ],
        'fluid_outputs': [
            {'fluid': 'mhera:hot_water', 'amount': 500},
        ],
        'item_outputs': [
            {'item': 'ecera:sunnarium_part', 'count': 1},
        ],
        'duration': 240,
        'fe_per_tick': 96,
        'heat_tier': 'high',
    },
}
for stem, payload in cross_mod_chemical_reactions.items():
    data('chemical_reaction/' + stem, payload)

data('mhera_recipes/electrolyzer/organic_mana_electrolysis', {
    'required_mods': ['avera'],
    'input_fluid': 'avera:organic_mana',
    'input_mb': 200,
    'primary_fluid': 'avera:inorganic_mana',
    'primary_mb': 80,
    'secondary_fluid': 'mhera:hydrogen',
    'secondary_mb': 100,
    'tertiary_fluid': 'mhera:oxygen',
    'tertiary_mb': 50,
    'duration': 200,
    'fe_per_tick': 128,
})

data('mhera_recipes/fermenter/organic_mana_fermentation', {
    'required_mods': ['avera'],
    'input_fluid': 'avera:organic_mana',
    'input_mb': 100,
    'output_fluid': 'mhera:biogas',
    'output_mb': 400,
    'heat_cost': 1000,
    'byproduct_item': 'mhera:fertilizer',
    'byproduct_count': 1,
    'byproduct_interval_cycles': 4,
})

data('mhera_recipes/chemical_spray/unstable_mana', {
    'required_mods': ['avera'],
    'fluid': 'avera:unstable_mana',
    'mb_per_tick': 16,
    'range': 8.0,
    'cone_half_angle_deg': 24.0,
    'physical_damage': 0.0,
    'magic_damage': 10.5,
    'cloud_duration_ticks': 40,
    'cloud_radius': 2.5,
    'particle_color': '0xB84DFF',
    'effect_mode': 'NONE',
    'effect_duration_ticks': 0,
    'effect_amplifier': 0,
    'suit_damage_multiplier': 0.2,
    'armor_corrosion_durability': 0,
    'medium': 'liquid',
})

for stem, payload in {
    'divine_crystal_dust': {
        'required_mods': ['avera'],
        'item': 'avera:divine_crystal_dust',
        'value': 180000,
    },
    'sunnarium': {
        'required_mods': ['ecera'],
        'item': 'ecera:sunnarium',
        'value': 800000,
    },
}.items():
    data('mhera_recipes/uu_amplifier/' + stem, payload)

blast_clean_gases = (
    ('water_gas', 'ecera:water_gas', 1200),
    ('natural_gas', 'ecera:natural_gas', 300),
)
blast_clean_feedstocks = (
    ('iron_ingot', {'tag': f'{tag_ns}:ingots/iron', 'count': 1}),
    ('dusts_iron', {'tag': f'{tag_ns}:dusts/iron', 'count': 1}),
    ('crushed_iron', {'item': 'mhera:crushed_iron', 'count': 1}),
)
for gas_key, gas_id, duration in blast_clean_gases:
    for feed_key, feed_spec in blast_clean_feedstocks:
        data(f'mhera_recipes/blast_furnace/{feed_key}_{gas_key}_to_steel_ingot', {
            'required_mods': ['ecera'],
            'gas': gas_id,
            'fluid_per_tick': 1,
            'input': feed_spec,
            'outputs': [
                {'item': 'mhera:steel_ingot', 'count': 1},
                {'item': 'mhera:slag', 'count': 1},
            ],
            'duration': duration,
        })

if not forge:
    write('data/neoforge/data_maps/item/furnace_fuels', {
        'values': {
            'mhera:coke': {'burn_time': 3200},
            'mhera:scrap': {'burn_time': 176},
            'mhera:scrap_box': {'burn_time': 1600},
        },
    })

count = sum(1 for _ in out.rglob("*.json"))
publish(out, destination)
workspace.cleanup()
print(f"{args.target}: generated {count} JSON files in {destination}")
