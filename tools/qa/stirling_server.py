"""Run the two Stirling machines on packaged servers, including a cold restart.

Use fe_server_matrix's launcher, JDK, and EULA arguments. All worlds are disposable.
Block data fixtures provide known initial charge, a small amount of heat and fuel.
"""
import argparse
from concurrent.futures import ThreadPoolExecutor
import json
from pathlib import Path
import queue
import re
import subprocess
import threading
import time

from fe_server_matrix import VERSIONS, prepare


def phase(mc, home, launch, restart):
    label = 'read' if restart else 'write'
    modern = mc.startswith('26.')
    with (home / (label + '.log')).open('w') as log, (home / (label + '.txt')).open('w') as cmds:
        proc = subprocess.Popen(launch, cwd=home, text=True, stdin=subprocess.PIPE,
                                stdout=subprocess.PIPE, stderr=subprocess.STDOUT, errors='replace')
        lines = queue.Queue()

        def reader():
            for line in proc.stdout:
                print(line, end='', file=log, flush=True)
                lines.put(line)
            lines.put(None)

        def send(command):
            print(command, file=cmds, flush=True)
            print(command, file=proc.stdin, flush=True)

        def wait(needle, timeout=15):
            end = time.monotonic() + timeout
            while time.monotonic() < end:
                line = lines.get(timeout=max(1, end - time.monotonic()))
                if line is None:
                    raise RuntimeError('Server exited before ' + needle)
                if needle in line:
                    return line
            raise TimeoutError(needle)

        def set_block(pos, name, facing, fields):
            send(f'setblock {pos} mhera:{name}[facing={facing}]' + '{' + fields + '}')

        def tank(name, qty):
            if modern:
                return f'mhera_input_fluid:"{name}",mhera_input_amount:{qty}'
            return f'mhera_input_fluid:{{FluidName:"{name}",Amount:{qty}}}'

        def field(nbt, name):
            match = re.search(r'\b' + name + r': (\d+)', nbt)
            return int(match[1]) if match else 0

        def fluid(nbt, name):
            if modern:
                return field(nbt, f'mhera_{name}_amount')
            part = re.search(r'mhera_' + name + r'_fluid: \{([^{}]+)\}', nbt)
            return field(part[1], 'Amount') if part else 0

        def read_blocks(stage, *positions):
            blocks = []
            for pos in positions:
                send('data get block ' + pos)
                marker = pos.replace(' ', ', ') + ' has the following block data: '
                blocks.append(wait(marker).split(marker, 1)[1].strip())
            (home / (stage + '.json')).write_text(json.dumps(dict(zip(positions, blocks)), indent=2))
            return blocks

        def sample(stage):
            gas, generator, fraction, fuel, engine, dynamo = read_blocks(
                stage, '4 178 2', '5 178 2', '5 178 5', '4 178 8', '5 178 8', '6 178 8')
            return (fluid(gas, 'input'), field(generator, 'fe'),
                    field(generator, 'stirling_pending_tenths'), field(fraction, 'fe'),
                    field(fraction, 'stirling_pending_tenths'), fluid(fuel, 'input'),
                    fluid(engine, 'input'), fluid(engine, 'output'), field(dynamo, 'fe'))

        def verify(stage, expected):
            time.sleep(1)
            actual = sample(stage)
            if expected != actual:
                raise AssertionError((mc, stage, expected, actual))
            return actual

        def verify_heat_recovery():
            # The kinetic generator above must push the final 2 mB through the native port.
            set_block('5 177 8', 'liquid_heat_exchanger', 'south', tank('mhera:hot_water', 998))
            time.sleep(1)
            engine, exchanger = read_blocks('idle', '5 178 8', '5 177 8')
            if (fluid(engine, 'output') or fluid(exchanger, 'input') != 1000
                    or fluid(exchanger, 'output') or 'mhera:hot_water' not in exchanger):
                raise AssertionError((mc, 'hot water intake without demand', engine, exchanger))

            set_block('5 177 9', 'stirling_generator', 'north', 'fe:0L')
            time.sleep(1)
            exchanger, generator = read_blocks('recovery', '5 177 8', '5 177 9')
            result = (fluid(exchanger, 'input'), fluid(exchanger, 'output'),
                      field(exchanger, 'mhera_heat'), field(generator, 'fe'),
                      field(generator, 'stirling_pending_tenths'))
            if result != (0, 1000, 0, 425, 0) or 'minecraft:water' not in exchanger:
                raise AssertionError((mc, 'hot water heat recovery', exchanger, generator))
            return result

        thread = threading.Thread(target=reader, daemon=True)
        thread.start()
        try:
            wait('Done (', 210)
            send('forceload add 0 0 15 15')
            time.sleep(2)
            if not restart:
                set_block('4 178 2', 'fluid_heat_generator', 'east', tank('mhera:biogas', 3))
                set_block('5 178 2', 'stirling_generator', 'west', 'fe:3998L')
                set_block('4 178 5', 'liquid_heat_exchanger', 'east', 'mhera_heat:1')
                set_block('5 178 5', 'stirling_generator', 'west', 'fe:0L')
                set_block('4 178 8', 'fluid_heat_generator', 'east', tank('mhera:biogas', 2))
                set_block('5 178 8', 'stirling_kinetic_generator', 'east', tank('minecraft:water', 2))
                set_block('6 178 8', 'kinetic_generator', 'west', 'fe:39989L')
            readings = {label: verify(label, (2, 4000, 660, 1, 7, 2, 2, 0, 39989))}
            if restart:
                # Spend exactly the prepaid amount, then open only a single FE of room.
                send('data merge block 5 178 2 {fe:3934L}')
                send('data merge block 4 178 5 {mhera_heat:9}')
                send('data merge block 6 178 8 {fe:39988L}')
                readings['settled'] = verify('settled', (2, 4000, 0, 17, 0, 1, 1, 1, 40000))
                send('data merge block 5 178 2 {fe:3999L}')
                send('data merge block 6 178 8 {fe:39988L}')
                readings['next'] = verify('next', (1, 4000, 670, 17, 0, 0, 0, 2, 40000))
                readings['recovery'] = verify_heat_recovery()
            send('save-all flush')
            wait('Saved the game', 60)
        finally:
            if proc.poll() is None:
                send('stop')
                proc.wait(timeout=100)
            thread.join(10)
        if proc.returncode:
            raise RuntimeError(f'{mc} {label} exited with {proc.returncode}')
        return readings


def exercise(mc, args):
    home, launch = prepare(mc, args)
    readings = phase(mc, home, launch, False)
    readings.update(phase(mc, home, launch, True))
    (home / 'results.json').write_text(json.dumps(readings, indent=2) + '\n')
    print(mc, 'Stirling buffer, fractional carry, kinetic threshold and restart passed', flush=True)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--launchers', type=Path, nargs='+', required=True)
    parser.add_argument('--eula', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--targets', nargs='+', choices=list(VERSIONS), default=list(VERSIONS))
    parser.add_argument('--full', action='store_true')
    parser.add_argument('--jdks', default='/Library/Java/JavaVirtualMachines')
    parser.set_defaults(extra=[])
    options = parser.parse_args()
    with ThreadPoolExecutor(max_workers=2) as pool:
        tasks = [pool.submit(exercise, mc, options) for mc in options.targets]
        for task in tasks:
            task.result()
