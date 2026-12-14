"""Exercise the external metal recipes on an isolated 1.20.1 Forge server.

Pass --extra the Forge 1.20.1 Mekanism, Thermal Foundation, CoFH Core and
Create jars (plus their dependencies). The directory named by --output must
be new. See fe_server_matrix for the launcher and JDK directory layout.
"""
import argparse
from pathlib import Path
import queue
import re
import subprocess
import threading
import time

from fe_server_matrix import prepare


METALS = {
    'osmium': 'mekanism:ingot_osmium',
    'nickel': 'thermal:nickel_ingot',
    'zinc': 'create:zinc_ingot',
}
FURNACES = ['minecraft:furnace', 'minecraft:blast_furnace',
            'mhera:electric_furnace', 'mhera:induction_furnace']


def check_server(args):
    home, cmd = prepare('1.20.1', args)
    with (home / 'console.log').open('w') as log, (home / 'commands.txt').open('w') as commands:
        proc = subprocess.Popen(cmd, cwd=home, text=True, stdin=subprocess.PIPE,
                                stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                                errors='replace')
        lines = queue.Queue()

        def reader():
            for line in proc.stdout:
                print(line, end='', file=log, flush=True)
                lines.put(line)
            lines.put(None)

        def send(command):
            print(command, file=commands, flush=True)
            print(command, file=proc.stdin, flush=True)

        def wait_for(pattern, timeout=60):
            end = time.monotonic() + timeout
            while time.monotonic() < end:
                line = lines.get(timeout=max(1, end - time.monotonic()))
                if line is None:
                    raise RuntimeError('Server stopped before ' + pattern)
                if re.search(pattern, line):
                    return line
            raise TimeoutError(pattern)

        thread = threading.Thread(target=reader, daemon=True)
        thread.start()
        failures = []
        try:
            wait_for(r'Done \(', 210)
            send('forceload add 0 0 15 15')
            send('time set noon')
            time.sleep(2)
            for stage in ('initial', 'reload'):
                if stage == 'reload':
                    send('reload')
                    wait_for(r'Loaded \d+ recipes')
                    time.sleep(4)
                samples = {}
                for z, machine in zip((2, 5, 8, 11), FURNACES):
                    for m, (metal, expected) in enumerate(METALS.items()):
                        for n, item in enumerate((f'crushed_{metal}', f'purified_{metal}', f'{metal}_dust')):
                            x = 1 + 3*m + n
                            point = f'{x} 120 {z}'
                            samples[point] = (machine, item, expected)
                            if stage == 'initial':
                                send(f'setblock {point} {machine}')
                                if machine.startswith('mhera:'):
                                    send(f'setblock {x} 120 {z-1} mhera:creative_generator{{mode:3}}')
                            if machine.startswith('minecraft:'):
                                send(f'item replace block {point} container.0 with mhera:{item}')
                                send(f'item replace block {point} container.1 with minecraft:coal')
                            else:
                                send(f'data merge block {point} {{Items:[{{Slot:0b,id:"mhera:{item}",Count:1b}}]}}')
                time.sleep(15)
                for point, (machine, item, expected) in samples.items():
                    send(f'data get block {point}')
                    line = wait_for(point.replace(' ', ', ') + ' has the following block data')
                    items = line.split('block data: ', 1)[1]
                    if (items.count(f'id: "{expected}"') != 1 or 'Count: 1b' not in items
                            or f'id: "mhera:{item}"' in items):
                        failures.append((stage, machine, item, expected, items.strip()))
                print(stage, len(samples), 'furnace operations checked', flush=True)
            send('stop')
            if proc.wait(timeout=100):
                raise RuntimeError('Server exited with errors')
        finally:
            if proc.poll() is None:
                proc.terminate()
                proc.wait(timeout=30)
            thread.join(8)
        if failures:
            raise AssertionError(failures)


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--launchers', type=Path, nargs='+', required=True)
    parser.add_argument('--eula', type=Path, required=True)
    parser.add_argument('--jdks', default='/Library/Java/JavaVirtualMachines')
    parser.add_argument('--full', action='store_true')
    parser.add_argument('--extra', type=Path, nargs='+', required=True)
    check_server(parser.parse_args())
