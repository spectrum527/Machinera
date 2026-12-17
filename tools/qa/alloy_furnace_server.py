"""Run packaged Forge alloy batches on a fresh server.

Use fe_server_matrix's --launchers, --eula and --output. For the 1.20.1
integration run pass Mekanism, CoFH Core, Thermal Foundation, Expansion
and Integration JARs to --extra. Without these JARs run only base recipes.
"""
import argparse
from pathlib import Path
import sys

from fe_server_matrix import prepare, ROOT

sys.path.insert(0, str(ROOT / 'src/forge/1.19.2/qa'))
from packaged_playable import boot, energy, items, seed_fe


BASE = [
    ('mhera:bronze_ingot', 4, [('mhera:tin_dust', 1), ('minecraft:copper_ingot', 3)]),
    ('mhera:mixed_metal_ingot', 2,
     [('mhera:tin_ingot', 3), ('mhera:iron_dust', 3), ('mhera:bronze_ingot', 3)]),
    ('mhera:alloy', 2, [('mhera:bronze_plate', 3), ('mhera:tin_plate', 3), ('mhera:iron_plate', 3)]),
    ('minecraft:netherite_ingot', 1, [('minecraft:gold_ingot', 2), ('minecraft:netherite_scrap', 2)]),
]
EXTERNAL = [
    ('mekanism:ingot_bronze', 4, [('mekanism:ingot_tin', 1), ('minecraft:copper_ingot', 3)]),
    ('thermal:bronze_ingot', 4, [('mekanism:dust_copper', 3), ('thermal:tin_dust', 1)]),
    ('thermal:electrum_ingot', 2, [('mhera:silver_ingot', 1), ('minecraft:gold_ingot', 1)]),
    ('thermal:invar_ingot', 3, [('thermal:nickel_ingot', 1), ('mekanism:dust_iron', 2)]),
    ('thermal:constantan_ingot', 2, [('mhera:copper_dust', 1), ('mhera:nickel_dust', 1)]),
    ('thermal:signalum_ingot', 4,
     [('minecraft:redstone', 4), ('thermal:silver_dust', 1), ('minecraft:copper_ingot', 3)]),
    ('thermal:lumium_ingot', 4,
     [('mhera:silver_dust', 1), ('minecraft:glowstone_dust', 2), ('mekanism:dust_tin', 3)]),
    ('thermal:enderium_ingot', 2,
     [('minecraft:ender_pearl', 2), ('mhera:diamond_dust', 1), ('mekanism:ingot_lead', 3)]),
    ('thermal:rose_gold_ingot', 2, [('minecraft:copper_ingot', 1), ('mhera:gold_dust', 1)]),
    ('thermal:steel_ingot', 1, [('mhera:coke', 1), ('minecraft:iron_ingot', 1)]),
]


def furnace(pos, inputs, fe, output=None):
    stacks = list(enumerate(inputs))
    if output:
        stacks.append((9, output))
    contents = ','.join(f'{{Slot:{slot}b,id:"{item}",Count:{count}b}}'
                        for slot, (item, count) in stacks)
    return f'setblock {pos} mhera:alloy_furnace{{fe:{fe}L,Items:[{contents}]}}'


def exercise(args):
    home, cmd = prepare(args.target, args)
    cases = BASE + (EXTERNAL if args.extra else [])
    paused, short, blocked, hopper = '1 150 6', '3 150 6', '5 150 6', '7 150 6'
    with boot(home, cmd, 'write') as server:
        server.send('forceload add 0 0', furnace(paused, BASE[3][2], 640),
                    furnace(short, [('minecraft:netherite_scrap', 1), ('minecraft:gold_ingot', 2)], 25600),
                    furnace(blocked, BASE[0][2], 12800, ('mhera:bronze_ingot', 61)),
                    furnace(hopper, [], 12800),
                    'setblock 7 151 6 minecraft:hopper[facing=down]',
                    'item replace block 7 151 6 container.0 with mhera:tin_ingot',
                    'item replace block 7 151 6 container.1 with minecraft:copper_ingot 3',
                    'setblock 7 149 6 minecraft:hopper')
        for stage, z in [('initial', 1), ('reload', 3)]:
            if stage == 'reload':
                server.send('reload')
                if not server.wait('Reloading!', 10):
                    raise AssertionError('Reload did not start')
                if not server.wait(' recipes', 60):
                    raise AssertionError('Recipes did not reload')
            for x, (item, count, inputs) in enumerate(cases, 1):
                cost = 25600 if item == 'minecraft:netherite_ingot' else 12800
                server.send(furnace(f'{x} 150 {z}', inputs, cost))
            for x, (item, count, _) in enumerate(cases, 1):
                pos = f'{x} 150 {z}'
                server.require(f'{stage}_{item}', items(pos, item, count, 9),
                               energy(pos, 0), f'unless data block {pos} Items[1]')
            server.state(*(f'{x} 150 {z}' for x in range(1, len(cases)+1)))
            print(args.target, stage, len(cases), 'alloy recipes passed', flush=True)
        server.require('hopper_io', items('7 149 6', 'mhera:bronze_ingot', 4),
                       f'unless data block {hopper} Items[0]', energy(hopper, 0))
        server.require('short', energy(short, 25600), items(short, 'minecraft:netherite_scrap', 1),
                       items(short, 'minecraft:gold_ingot', 2, 1))
        server.require('blocked', energy(blocked, 12800), items(blocked, 'mhera:bronze_ingot', 61, 9),
                       items(blocked, 'mhera:tin_dust', 1), items(blocked, 'minecraft:copper_ingot', 3, 1))
        server.require('paused', energy(paused, 0), f'if data block {paused} {{mhera_progress:10}}')
    with boot(home, cmd, 'read') as server:
        server.require('restored', f'if data block {paused} {{mhera_progress:10}}')
        server.send(seed_fe(paused, 25600 - 640))
        server.require('resumed', items(paused, 'minecraft:netherite_ingot', 1, 9),
                       f'unless data block {paused} Items[1]', energy(paused, 0))
    print(args.target, 'hopper, short input, blocked output, restart and exact FE passed')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--target', choices=['1.19.2', '1.20.1'], default='1.20.1')
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--launchers', type=Path, nargs='+', required=True)
    parser.add_argument('--eula', type=Path, required=True)
    parser.add_argument('--jdks', default='/Library/Java/JavaVirtualMachines')
    parser.add_argument('--extra', type=Path, nargs='+', default=[])
    parser.set_defaults(full=False)
    exercise(parser.parse_args())
