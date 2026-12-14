"""Boot isolated candidate servers, exercise FE lines, and archive raw evidence."""
from __future__ import annotations

import argparse
from concurrent.futures import ThreadPoolExecutor
from hashlib import sha256
from pathlib import Path
import queue
import re
import shutil
import subprocess
import sys
import threading
import time

ROOT = Path(__file__).resolve().parents[2]
VERSIONS = {
    '1.19.2': ('forge', '1.19.2-43.5.0', 17),
    '1.20.1': ('forge', '1.20.1-47.4.28', 17),
    '1.21.1': ('neoforge', '21.1.265', 21),
    '26.1.2': ('neoforge', '26.1.2.128', 25),
    '26.2': ('neoforge', '26.2.0.95', 25),
}
REPOS = 'Machinera Ecolera Advera Cultivera Monetera Transitera WikiEra'.split()


def prepare(mc, args):
    loader, version, jdk = VERSIONS[mc]
    home = args.output.resolve() / mc
    (home / 'mods').mkdir(parents=True, exist_ok=False)
    launchers = list(args.launchers)
    group = 'net/minecraftforge/forge' if loader == 'forge' else 'net/neoforged/neoforge'
    launcher = Path('libraries') / group / version / 'unix_args.txt'
    source = next(p for p in launchers if (p / launcher).is_file())
    (home / 'libraries').symlink_to((source / 'libraries').resolve(), target_is_directory=True)
    shutil.copyfile(args.eula, home / 'eula.txt')
    (home / 'server.properties').write_text(
        'server-ip=127.0.0.1\nserver-port=0\nonline-mode=true\nlevel-seed=20261215\n'
        'view-distance=3\nsimulation-distance=3\nspawn-protection=0\n'
        'generate-structures=false\n')
    repos = REPOS if args.full else ['Machinera']
    if mc == '26.1.2' and args.full:
        repos = repos + ['Computera']
    with (home / 'SHA256SUMS').open('w') as sums:
        for repo in repos:
            project = ROOT.parent / repo
            folder = project if repo == 'Computera' else project / 'src' / loader / mc
            jar, = (folder / 'build/libs').glob(f'*-{loader}-{mc}-4.0.0.jar')
            dest = home / 'mods' / jar.name
            shutil.copyfile(jar, dest)
            print(sha256(dest.read_bytes()).hexdigest(), ' mods/' + dest.name, file=sums)
        for file in args.extra:
            dest=home / 'mods' / file.name
            shutil.copyfile(file,dest)
            print(sha256(dest.read_bytes()).hexdigest(), ' mods/'+dest.name, file=sums)
    java, = Path(args.jdks).glob(f'*-{jdk}.jdk/Contents/Home/bin/java')
    return home, [str(java), '-Xms512m', '-Xmx2g', '-XX:ActiveProcessorCount=3', '@'+str(launcher), 'nogui']


def boot(mc, args):
    home, cmd = prepare(mc, args)
    with (home / 'console.log').open('w') as log, (home / 'commands.txt').open('w') as commands:
        proc = subprocess.Popen(cmd, cwd=home, text=True, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                stderr=subprocess.STDOUT, errors='replace')
        lines = queue.Queue()
        def reader():
            for line in proc.stdout:
                print(line, end='', file=log, flush=True)
                lines.put(line)
            lines.put(None)
        thread = threading.Thread(target=reader, daemon=True)
        thread.start()
        def send(s):
            print(s, file=commands, flush=True)
            print(s, file=proc.stdin, flush=True)
        def wait_for(pattern, timeout=90):
            end = time.monotonic()+timeout
            while time.monotonic() < end:
                line = lines.get(timeout=max(1, end-time.monotonic()))
                if line is None:
                    raise RuntimeError('server exited before ' + pattern)
                if re.search(pattern, line):
                    return
            raise TimeoutError(pattern)
        try:
            wait_for(r'Done \(', 210)
            send('forceload add 0 0 15 15')
            send('time set noon')
            time.sleep(2)
            for x, cable in [(1, 'copper'), (4, 'uhv'), (7, 'high_speed_detector')]:
                send(f'setblock {x} 120 1 mhera:creative_generator{{mode:5}}')
                send(f'setblock {x} 120 2 mhera:{cable}_cable')
                send(f'setblock {x} 120 3 mhera:ev_transformer[facing=north]{{mode:1}}')
            send('setblock 10 120 1 mhera:creative_generator{mode:5}')
            send('setblock 10 120 2 mhera:insulated_copper_cable[color=16]')
            send('setblock 10 120 3 mhera:insulated_copper_cable[color=1]')
            send('setblock 10 120 4 mhera:lv_transformer[facing=north]{mode:1}')
            send('setblock 13 120 1 mhera:lv_transformer[facing=north]{mode:1,fe:2560L,refund_fe:98304L}')
            send('setblock 13 120 2 mhera:macerator')
            send('setblock 13 120 3 mhera:solar_generator')
            send('setblock 1 120 7 mhera:creative_generator{mode:0}')
            send('setblock 1 120 8 mhera:tin_cable')
            send('setblock 1 120 9 mhera:lv_transformer[facing=north]{mode:1}')
            # One tick of prepaid energy for a five-way split. All outputs are passive.
            branches=[(1,0,0,'west'),(-1,0,0,'east'),(0,1,0,'down'),(0,0,-1,'south'),(0,0,1,'north')]
            checks=[]
            for y, grade, unit in [(130,'lv',128),(138,'mv',512),(146,'hv',2048),(154,'ev',8192),(162,'ev',8192)]:
                for dx,dy,dz,facing in branches:
                    pos=f'{6+dx} {y+dy} {6+dz}'
                    send(f'setblock {pos} mhera:ev_transformer[facing={facing}]{{mode:1}}')
                    checks.append(pos)
                initial=32768 if y==162 else 5*unit
                send(f'setblock 6 {y} 6 mhera:{grade}_transformer[facing=down]{{mode:1,fe:{initial}L}}')
                checks.append(f'6 {y} 6')
                # Single tick merge with each supplier facing the shared core.
                send(f'setblock 12 {y-1} 6 mhera:ev_transformer[facing=up]{{mode:1}}')
                send(f'setblock 12 {y} 6 mhera:{grade}_transformer[facing=down]{{mode:2}}')
                for dx,dy,dz,facing in branches:
                    pos=f'{12+dx} {y+dy} {6+dz}'
                    send(f'setblock {pos} mhera:ev_transformer[facing={facing}]{{mode:2,fe:{unit}L}}')
                checks.append(f'12 {y-1} 6')
            if args.extra:
                send('setblock 3 120 11 mhera:creative_generator{mode:5}')
                send('setblock 3 120 12 mhera:uhv_cable')
                send('setblock 3 120 13 mekanism:basic_energy_cube[facing=south]')
                send('setblock 5 120 11 mhera:creative_generator{mode:3}')
                send('setblock 5 120 12 mhera:macerator')
                send('data merge block 5 120 12 {Items:[{Slot:0b,id:"mekanism:raw_osmium",Count:9b}]}')
                send('setblock 8 120 11 mhera:creative_generator{mode:3}')
                send('setblock 8 120 12 mhera:macerator')
                send('data merge block 8 120 12 {Items:[{Slot:0b,id:"create:raw_zinc",Count:9b}]}')
                send('setblock 11 120 11 mhera:creative_generator{mode:3}')
                send('setblock 11 120 12 mhera:macerator')
                send('data merge block 11 120 12 {Items:[{Slot:0b,id:"thermal:raw_nickel",Count:9b}]}')
            time.sleep(3)
            for x, z in [(1,3),(4,3),(7,3),(10,4),(13,1),(13,2),(1,9)]:
                send(f'data get block {x} 120 {z}')
            for pos in checks:
                send(f'data get block {pos}')
            if args.extra:
                time.sleep(15)
                for x,z in [(3,13),(5,12),(8,12),(11,12)]:
                    send(f'data get block {x} 120 {z}')
                send('reload')
                time.sleep(6)
                send('data get block 3 120 13')
            send('save-all flush')
            wait_for(r'Saved the game|Saved the world|Saved all')
            send('stop')
            exit_code = proc.wait(timeout=100)
            thread.join(8)
            if exit_code:
                raise RuntimeError('exit '+str(exit_code))
        finally:
            if proc.poll() is None:
                proc.terminate()
                proc.wait(timeout=30)
            thread.join(8)
    text=(home/'console.log').read_text()
    samples=[line for line in text.splitlines() if 'has the following block data' in line]
    (home/'readings.txt').write_text('\n'.join(samples)+'\n')
    if len(samples)!=(12 if args.extra else 7)+len(checks):
        raise RuntimeError(f'wrong sample count {len(samples)}')
    def value(index, field='fe'):
        match=re.search(r'\b'+field+r': (\d+)',samples[index])
        return int(match[1]) if match else None
    readings=[value(i) for i in range(7)]
    if not (0<readings[0]<=163840 and readings[1:4]==[163840,163840,0]
            and value(4,'refund_fe')==98304 and readings[4]==0 and readings[6]==2560):
        raise RuntimeError(str(readings))
    for index,rate in enumerate((128,512,2048,8192,8192)):
        start=7+index*7
        actual=[value(i) for i in range(start,start+7)]
        expected=[rate]*5 if index<4 else [6553]*2+[6554]*3
        if sorted(actual[:5])!=expected or actual[5:]!=[0,5*rate]:
            raise RuntimeError(f'grade {index+1}, split/merge {actual}')
    if args.extra:
        if not all('stored: "4000000"' in samples[i] for i in (-1,-5)):
            raise RuntimeError('FE cube did not fill or changed during reload')
        for index,metal in enumerate(('osmium','zinc','nickel')):
            if not re.search('id: "mhera:crushed_'+metal+'", Count: 2b',samples[-4+index]):
                raise RuntimeError(f'missing actual output of {metal}')
    print(mc, 'FE samples', readings, 'split/merge passed', flush=True)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--launchers', type=Path, nargs='+', required=True)
    parser.add_argument('--eula', type=Path, required=True)
    parser.add_argument('--jdks', default='/Library/Java/JavaVirtualMachines')
    parser.add_argument('--targets', nargs='+', choices=list(VERSIONS), default=list(VERSIONS))
    parser.add_argument('--full', action='store_true')
    parser.add_argument('--extra', type=Path, nargs='+', default=[])
    args = parser.parse_args()
    failed = []
    with ThreadPoolExecutor(max_workers=2) as pool:
        jobs = {mc:pool.submit(boot, mc, args) for mc in args.targets}
        for mc, job in jobs.items():
            try:
                job.result()
            except Exception as exc:
                print(mc, repr(exc), file=sys.stderr)
                failed.append(mc)
    return int(bool(failed))


if __name__ == '__main__':
    sys.exit(main())
