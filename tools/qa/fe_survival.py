"""Run a single-mod production line on a disposable NeoForge 26.1.2 world.

Coal blocks are the only fuel. The test supplies ingredients and intermediate
stock between runs while the server is frozen. It never seeds a machine with FE.
"""
import argparse
import json
from pathlib import Path
import queue
import re
import subprocess
import threading
import time

from fe_server_matrix import prepare


def check(args):
    home, cmd = prepare('26.1.2', args)
    with (home / 'console.log').open('w') as log, (home / 'commands.txt').open('w') as commands:
        proc = subprocess.Popen(cmd, cwd=home, text=True, stdin=subprocess.PIPE,
                                stdout=subprocess.PIPE, stderr=subprocess.STDOUT, errors='replace')
        lines = queue.Queue()

        def reader():
            for line in proc.stdout:
                print(line, end='', file=log, flush=True)
                lines.put(line)
            lines.put(None)

        def send(command):
            print(command, file=commands, flush=True)
            print(command, file=proc.stdin, flush=True)

        def wait_for(pattern, timeout=180):
            end = time.monotonic() + timeout
            while time.monotonic() < end:
                line = lines.get(timeout=max(1, end - time.monotonic()))
                if line is None:
                    raise RuntimeError('server exited before ' + pattern)
                if re.search(pattern, line):
                    return line
            raise TimeoutError(pattern)

        def now():
            send('time query gametime')
            return int(re.search(r'game time is (\d+)', wait_for('game time is', 8)).group(1))

        def sprint(ticks):
            # Sprint may resume normal ticking before the next console command.
            # Leave headroom and step the frozen server to a verified absolute time.
            target = now() + ticks
            send(f'tick sprint {ticks - 10}t')
            wait_for(r'(?i)sprint completed', 300)
            send('tick freeze')
            remaining = target - now()
            if remaining > 0:
                send(f'tick step {remaining}t')
                time.sleep((remaining + 3) / 20)
            measured = now()
            if measured != target:
                raise AssertionError(f'measurement stopped at {measured}, expected {target}')
            return measured

        def get(pos):
            send('data get block ' + pos)
            return wait_for('has the following block data', 8).split('block data: ', 1)[1].strip()

        def amount(block, key='fe'):
            match = re.search(r'\b' + key + r': (\d+)', block)
            return int(match.group(1)) if match else 0

        def item(name, n, slot=0):
            return f'{{Slot:{slot}b,id:"{name}",count:{n}}}'

        def put(pos, data):
            send('data merge block ' + pos + ' {' + data + '}')

        def work(pos, name, count):
            put(pos, 'Items:[' + item(name, count) + ']')

        def workshop(pos, name, count):
            put(pos, 'items:[{id:"mhera:' + name + '",count:' + str(count) + '}]')

        def place(pos, block):
            send(f'setblock {pos} mhera:{block}')

        def sample(points):
            return [get(p) for p in points]

        thread = threading.Thread(target=reader, daemon=True)
        thread.start()
        try:
            wait_for(r'Done \(', 210)
            send('forceload add 0 0 15 15')
            # Wait for the forced chunk to become fully ticking, even during a slow first boot.
            deadline = time.monotonic() + 90
            while now() < 50:
                if time.monotonic() > deadline:
                    raise TimeoutError('server has not finished loading')
                time.sleep(0.5)
            send('tick freeze')
            send('fill 0 190 0 15 190 15 minecraft:stone')
            send('fill 1 192 1 8 192 1 mhera:insulated_copper_cable')
            generators = [f'{x} 192 2' for x in range(1, 9)]
            for pos in generators:
                place(pos, 'generator')
                work(pos, 'minecraft:coal_block', 16)
            box = '9 192 1'
            place(box, 'mfsu[facing=south]')
            send('fill 9 192 2 9 192 8 mhera:insulated_copper_cable')
            # One buffer with five processing stations. The pump pushes straight into the washer.
            mill, wash, centrifuge, compressor, furnace = [f'10 192 {z}' for z in (2, 3, 5, 6, 7)]
            pump, water = '10 192 4', '10 191 4'
            stations = [mill, wash, centrifuge, compressor, furnace, pump]
            for pos, machine in zip(stations, ['macerator', 'ore_washing_plant', 'centrifuge',
                                              'compressor', 'electric_furnace', 'pump']):
                place(pos, machine)
            place(water, 'bronze_tank')
            # A separate starter workshop runs on one basic generator, behind a tin line.
            start = [f'{x} 192 13' for x in range(3, 7)]
            fuel = '2 192 12'
            place(fuel, 'generator')
            work(fuel, 'minecraft:coal_block', 1)
            send('fill 3 192 12 6 192 12 mhera:insulated_tin_cable')
            for pos, machine in zip(start, ['macerator', 'extractor', 'compressor', 'electric_furnace']):
                place(pos, machine)
            before = sprint(2500)
            print('precharge ended at', before, flush=True)
            assert amount(get(box)) > 0
            for pos, material in zip(start, ['minecraft:raw_copper', 'mhera:resin', 'mhera:carbon_mesh', 'mhera:copper_dust']):
                work(pos, material, 3 if pos == start[-1] else 1)
            # Preheat to the copper recipe's target, then charge the pump for exactly nine buckets.
            prestock = sample([box] + stations + generators)
            put(water, 'fluid:{id:"minecraft:water",amount:9000}')
            before = sprint(200)
            filled = sample([box] + stations + generators)
            pumping = 40 * 200 * len(generators) + sum(map(amount, prestock)) - sum(map(amount, filled))
            print('water FE', pumping, flush=True)
            assert pumping == 1440 and amount(filled[2], 'mhera_input_amount') == 8000 and amount(filled[6], 'mhera_input_amount') == 1000
            initial = filled
            ledger = []
            for batch in range(5):
                if batch == 0:
                    put(centrifuge, 'mhera_heat:501')
                work(mill, 'minecraft:raw_copper', 9)
                workshop(wash, 'crushed_copper', 18)
                workshop(centrifuge, 'purified_copper', 18)
                work(compressor, 'mhera:small_copper_dust', 36)
                work(furnace, 'mhera:copper_dust', 22)
                after = sprint(9000)
                current = sample([box] + stations + generators)
                # Count only actual work from the generators, including fuel ticks carried between batches.
                generated = 40 * (after - before) * len(generators)
                cost = generated + sum(map(amount, initial)) - sum(map(amount, current))
                ledger.append(dict(batch=batch + 1, ticks=after-before, generated=generated,
                                   consumed=cost, stations=current, water=get(water)))
                (home/'balances.json').write_text(json.dumps(ledger, indent=2))
                print('batch', batch+1, 'ticks', after-before, 'net FE', cost, flush=True)
                if not batch:
                    starters = sample(start)
                    for record, product in zip(starters, ['crushed_copper', 'rubber', 'carbon_plate', 'copper_ingot']):
                        if product not in record:
                            raise AssertionError('starter workshop stopped: ' + record)
                for record, product, quantity in zip(current[1:6],
                        ['crushed_copper', 'purified_copper', 'copper_dust', 'copper_dust', 'copper_ingot'],
                        [18, 18, 18, 4, 22]):
                    if not re.search(r'\{count: ' + str(quantity) + r', [^{}]*id: "[^"]+:' + product + r'"', record):
                        raise AssertionError('unexpected production: ' + record)
                if cost != 2397528:
                    raise AssertionError('unexpected cost for batch ' + str(batch + 1))
                if after - before != 9000:
                    raise AssertionError('ticks outside measurement window')
                before, initial = after, current
            total = pumping + sum(row['consumed'] for row in ledger)
            if total != 11989080:
                raise AssertionError(f'Expected 11989080 FE, got {total}')
            print('45,000 ticks:', total, 'FE', flush=True)
            heater, stirling, dynamo = '3 232 5', '4 232 5', '5 232 5'
            power, draw, source = '2 232 5', '3 232 9', '3 231 9'
            for pos in (power, '2 232 9'):
                place(pos, 'generator')
                work(pos, 'minecraft:coal', 1)
            place(heater, 'electric_heat_generator[facing=east]')
            put(heater, 'mhera_mode:2,items:[' + ','.join(['{id:"mhera:coil",count:1}'] * 10) + ']')
            place(draw, 'pump')
            place(source, 'bronze_tank')
            sprint(450)
            if amount(get(heater)) != 16000:
                raise AssertionError('heater must start with one coal worth of FE')
            # A single full bucket. Account for the pump separately from the heater.
            send('setblock 2 232 9 minecraft:air')
            put(source, 'fluid:{id:"minecraft:water",amount:1000}')
            sprint(30)
            pumped = get(draw)
            if amount(pumped) != 0 or amount(pumped, 'mhera_input_amount') != 1000:
                raise AssertionError('one bucket must cost 160 FE')
            put(draw, 'mhera_input_fluid:"",mhera_input_amount:0')
            place(stirling, 'stirling_kinetic_generator[facing=east]')
            put(stirling, 'mhera_input_fluid:"minecraft:water",mhera_input_amount:1000')
            place(dynamo, 'kinetic_generator[facing=west]')
            sprint(1000)
            hot, engine, output = sample([heater, stirling, dynamo])
            (home / 'kinetic.json').write_text(json.dumps([pumped, hot, engine, output], indent=2))
            if (amount(hot) != 3400 or amount(hot, 'heater_credit') != 0 or amount(output) != 12000
                    or amount(engine, 'mhera_input_amount') != 0 or amount(engine, 'mhera_output_amount') != 1000
                    or 'mhera:hot_water' not in engine):
                raise AssertionError('unexpected Stirling balance')
            net = amount(output) - (16000 - amount(hot)) - 160
            if net != -760:
                raise AssertionError(f'Unexpected Stirling net {net} FE')
            print(f'Stirling: 12000 - 12600 - 160 = {net} FE; 1000 mB hot water', flush=True)
            # Recover the entire bucket through the kinetic generator's bottom port.
            exchanger, recovery = '4 231 5', '4 231 6'
            place(exchanger, 'liquid_heat_exchanger[facing=south]')
            place(recovery, 'stirling_generator[facing=north]')
            sprint(30)
            engine, cooled, recovered = sample([stirling, exchanger, recovery])
            (home / 'heat-recovery.json').write_text(json.dumps([engine, cooled, recovered], indent=2))
            net += amount(recovered)
            if (amount(engine, 'mhera_output_amount') or amount(cooled, 'mhera_input_amount')
                    or amount(cooled, 'mhera_output_amount') != 1000 or 'minecraft:water' not in cooled
                    or amount(recovered) != 425 or net != -335):
                raise AssertionError('unexpected hot water recovery balance')
            print(f'Hot water recovery: 425 FE, net {net} FE, 1000 mB water', flush=True)
            # A second bank is charged from real fuel, separately from the washing line.
            # Each row has fifteen MFSUs. Both routes converge before the last segment
            # on the first bank, and enter separate faces on the second bank.
            for y in (205, 213):
                for x in range(15):
                    for z, face in ((7, 'south'), (11, 'north')):
                        place(f'{x} {y} {z}', f'mfsu[facing={face}]')
                        source = f'{x} {y+1} {z}'
                        place(source, 'generator')
                        work(source, 'minecraft:coal_block', 3)
            mills = []
            for z in (1, 4, 7, 10):
                for x, face in ((3, 'east'), (5, 'west')):
                    place(f'{x} 221 {z}', f'mfsu[facing={face}]')
                    source = f'{x} 222 {z}'
                    place(source, 'generator')
                    work(source, 'minecraft:coal_block', 3)
                mills.append(f'4 221 {z}')
            sprint(6500)
            for y in (205, 213):
                for z in (8, 10):
                    send(f'fill 0 {y} {z} 14 {y} {z} mhera:uhv_cable')
            place('14 205 9', 'uhv_cable')
            cells = ['14 204 9', '14 213 9']
            for pos in cells:
                place(pos, 'electrolyzer')
                upgrades = ['{}'] * 18 + ['{id:"mhera:overclocker_upgrade",count:16}', '{id:"mhera:transformer_upgrade",count:3}']
                put(pos, 'mhera_input_fluid:"minecraft:water",mhera_input_amount:8000,items:[' + ','.join(upgrades) + ']')
            for pos, count in zip(mills, (8, 12, 15, 16)):
                place(pos, 'macerator')
                put(pos, 'Items:[' + ','.join([item('minecraft:raw_copper', 32),
                    item('mhera:overclocker_upgrade', count, 3),
                    item('mhera:transformer_upgrade', 1, 4)]) + ']')
            before = now()
            send('tick step 20t')
            time.sleep(1.2)
            after = now()
            if after != before + 20:
                raise AssertionError('overclock measurement interval')
            results = sample(mills + cells)
            (home / 'overclock.json').write_text(json.dumps(results, indent=2))
            counts = [int(re.search(r'count: (\d+), Slot: 1b', entry).group(1)) for entry in results[:4]]
            used = [8000 - amount(entry, 'mhera_input_amount') for entry in results[4:]]
            print('20 ticks, crushed ores from 8/12/15/16:', counts, 'water consumed in mB:', used, flush=True)
            if counts != [2, 8, 38, 36]:
                raise AssertionError('overclock throughput mismatch')
            # Each tick processes previously stored energy, then refills the buffer.
            # The 102,400 FE reserve is smaller than one UHV line's output.
            for sample_index, throughput in enumerate([131072, 30 * 8192]):
                paid = 0
                stored = 0
                for _ in range(20):
                    if stored >= 236118:
                        stored -= 236118
                        paid += 1
                    stored = min(128000 - 200 * 128 + 236118, stored + throughput)
                cell = results[4 + sample_index]
                if (used[sample_index] != paid * 80 or amount(cell) != stored
                        or amount(cell, 'mhera_output_amount') != paid * 80
                        or amount(cell, 'mhera_byproduct_amount') != paid * 40):
                    raise AssertionError('electrolyzer debit, hydrogen or oxygen mismatch')
            print('Overclocking, input paths and both fluid outputs verified', flush=True)
        finally:
            if proc.poll() is None:
                send('stop')
                proc.wait(timeout=90)
            thread.join(timeout=10)
        if proc.returncode:
            raise RuntimeError('server did not stop cleanly')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--launchers', type=Path, nargs='+', required=True)
    parser.add_argument('--eula', type=Path, required=True)
    parser.add_argument('--jdks', default='/Library/Java/JavaVirtualMachines')
    parser.set_defaults(full=False, extra=[])
    check(parser.parse_args())
