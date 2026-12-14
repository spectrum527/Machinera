"""Exercise a released Forge 1.20.1 Mekanism configurator with the supplied Machinera JAR.

Requires the local Forge launcher, Mojang/Forge named development artifact and mapping
already produced by the normal Forge build. No projects, mods or launchers are rebuilt.
Only the small test driver is compiled. The test directory must be new.
"""
from argparse import ArgumentParser
from hashlib import sha256
from pathlib import Path
from subprocess import Popen, STDOUT, PIPE, run
import os
import time

from fe_server_matrix import ROOT, prepare

MODS = '''modLoader="javafml"
loaderVersion="[47,)"
license="LGPL-3.0-only"
[[mods]]
modId="mhera_configurator_smoke"
version="1"
displayName="Configurator Smoke"
'''


def main():
    parser = ArgumentParser()
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--launchers', type=Path, nargs='+', required=True)
    parser.add_argument('--eula', type=Path, required=True)
    parser.add_argument('--jdks', default='/Library/Java/JavaVirtualMachines')
    parser.add_argument('--mekanism', type=Path, required=True)
    parser.add_argument('--sha256', required=True, help='Expected Machinera 1.20.1 SHA-256')
    args = parser.parse_args()
    args.full = False
    args.extra = [args.mekanism]
    home, command = prepare('1.20.1', args)
    with (home / 'server.properties').open('a') as config:
        print('level-type=minecraft:flat', file=config)
        print('generator-settings={"layers":[{"block":"minecraft:bedrock","height":1},'
              '{"block":"minecraft:dirt","height":2},{"block":"minecraft:grass_block","height":1}],'
              '"biome":"minecraft:plains"}', file=config)
    candidate, = (home / 'mods').glob('mhera-forge-*.jar')
    if sha256(candidate.read_bytes()).hexdigest() != args.sha256:
        raise ValueError('Candidate hash does not match the requested build')
    libraries = home / 'libraries'
    fart, = libraries.glob('net/minecraftforge/ForgeAutoRenamingTool/*/*-all.jar')
    artifacts = ROOT / 'src/forge/1.20.1/build/moddev/artifacts'
    named = artifacts / 'forge-1.20.1-47.4.28-merged.jar'
    jar = home / 'mods/configurator-smoke.jar'
    driver = home / 'classes'
    (driver / 'META-INF').mkdir(parents=True)
    (driver / 'META-INF/mods.toml').write_text(MODS)
    java = Path(command[0])
    classpath = [named, candidate, *sorted(libraries.rglob('*.jar'))]
    source = Path(__file__).parent / 'configurator/ConfiguratorSmoke.java'
    run([java.with_name('javac'), '-proc:none', '-cp', os.pathsep.join(map(str, classpath)),
         '-d', driver, source], check=True)
    plain = home / 'probe-named.jar'
    run([java.with_name('jar'), 'cf', plain, '-C', driver, '.'], check=True)
    with (home / 'map.log').open('w') as log:
        run([java, '-jar', fart, '--input', plain, '--output', jar, '--threads', '2',
             '--names', artifacts / 'namedToIntermediate.tsrg', '--lib', named], check=True, stdout=log)
    result = home / 'configurator-check.log'
    with (home / 'console.log').open('w') as log:
        proc = Popen(command, cwd=home, text=True, stdin=PIPE, stdout=log, stderr=STDOUT)
        try:
            deadline = time.monotonic() + 180
            while time.monotonic() < deadline:
                if proc.poll() is not None:
                    raise RuntimeError('Server exited before test completion')
                if result.is_file() and 'RESULT ' in result.read_text():
                    break
                time.sleep(.25)
            else:
                raise TimeoutError('Configurator smoke')
            print('stop', file=proc.stdin, flush=True)
            if proc.wait(timeout=60) != 0 or 'RESULT PASS' not in result.read_text():
                raise RuntimeError(result.read_text()[-1200:])
            print(result.read_text())
        finally:
            if proc.poll() is None:
                proc.terminate()
                proc.wait(timeout=30)


if __name__ == '__main__':
    main()
