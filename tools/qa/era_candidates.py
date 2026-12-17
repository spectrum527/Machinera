"""Audit the 36 local 4.0.0 builds and optionally assemble a new offline candidate directory."""
from __future__ import annotations

import argparse
import csv
from hashlib import sha256
import json
from pathlib import Path
import re
import shutil
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[2]
TARGETS = ('forge-1.19.2', 'forge-1.20.1', 'neoforge-1.21.1', 'neoforge-26.1.2', 'neoforge-26.2')
REPOS = dict(mhera='Machinera', wikiera='WikiEra', avera='Advera', ecera='Ecolera',
             cvera='Cultivera', mnera='Monetera', trera='Transitera', cpera='Computera')
HARD = {'avera', 'ecera', 'cvera', 'trera'}
HEAT = dict(none=0, low=64, medium=160, high=352)
DEPENDENCIES = ['.mhera-libs', 'Ecolera/.mhera-libs', 'Monetera/.mhera-deps',
                'Transitera/.mhera-deps', 'Cultivera/.deps']


def require(condition, message):
    if not condition:
        raise ValueError(message)


def digest(path):
    return sha256(path.read_bytes()).hexdigest()


def recipes(archive, mod):
    for name in archive.namelist():
        if not name.endswith('.json'):
            continue
        if name.startswith((f'data/{mod}/chemical_reaction/', 'data/avera/avera_data/chemical_reaction/')):
            pass
        elif mod != 'cvera' or name != 'cvera/knead_cookery.json':
            continue
        data = json.loads(archive.read(name))
        key = mod + ':chemical_reaction/' + Path(name).stem
        require('eu_per_tick' not in data and 'fe_per_tick' in data, key + ' ambiguous power')
        require(any(data.get(k) for k in ('item_inputs', 'fluid_inputs')), key + ' no input')
        require(any(data.get(k) for k in ('item_outputs', 'fluid_outputs')), key + ' no output')
        t, p = data.get('duration', data.get('duration_ticks')), data['fe_per_tick']
        heat = HEAT[data.get('heat_tier', 'none')]
        yield key, (t, p, heat, t * (p + heat), t * (8 + heat)), data


def metadata(archive, loader, mc, mod):
    where = archive.filename
    file = 'META-INF/' + ('mods.toml' if loader == 'forge' else 'neoforge.mods.toml')
    parts = re.split(r'\[\[dependencies\.', archive.read(file).decode())
    require(re.search(r'modId\s*=\s*"' + mod + '"', parts[0]), where + ' wrong id')
    require(re.search(r'version\s*=\s*"4\.0\.0"', parts[0]), where + ' wrong version')
    deps = {}
    for part in parts[1:]:
        fields = dict(re.findall(r'(?m)^\s*(\w+)\s*=\s*"?([^"\s]+)', part))
        deps[fields['modId']] = fields
    require(deps['minecraft']['versionRange'].startswith('[' + mc), where + ' wrong target')
    for name in deps.keys() & REPOS.keys():
        require(deps[name]['versionRange'] == '[4.0.0,5.0.0)', where + ' dependency ' + name)
    if mod in HARD | {'mnera', 'cpera'}:
        dep = deps['mhera']
        required = dep.get('mandatory') == 'true' if loader == 'forge' else dep.get('type') == 'required'
        require(required == (mod in HARD), where + ' invalid Machinera dependency')
    require(archive.testzip() is None, where + ' corrupt ZIP entry')
    names = archive.namelist()
    require(len(set(names)) == len(names), where + ' duplicate entries')
    for name in names:
        if name.endswith('.class') and name.startswith('com/'):
            for other, repo in REPOS.items():
                if other != mod and name.startswith('com/' + repo.lower() + '/'):
                    raise ValueError(f'{where}: bundled {other} class {name}')
        if mod == 'mhera' and ('_energy_adapter.json' in name and '/era_wiki/' not in name
                               or name.endswith(('/AdapterPort.class','/PacketBudget.class','/AdapterBuffer.class'))):
            raise ValueError(f'{where}: retired adapter entry {name}')


def audit(output=None, check_dependencies=True):
    with (ROOT / 'src/test/chemical-fe.tsv').open() as stream:
        table = csv.reader(stream, delimiter='\t')
        next(table)
        expected = {key: tuple(map(int, values)) for key, *values in table}
    require(len(expected) == 104, 'expected 104 independent recipe budgets')
    files = {}
    checksums = {}
    definitions = {}
    lock = dict(s.split('=', 1) for s in (ROOT.parent/'Cultivera/gradle/dependencies.properties')
                .read_text().splitlines() if s.startswith('mhera-'))
    for target in TARGETS:
        loader, mc = target.split('-', 1)
        budgets = expected.copy()
        shapes = ['cut_copper', 'cut_copper_slab', 'cut_copper_stairs']
        if loader == 'neoforge':
            shapes += ['chiseled_copper', 'copper_grate', 'copper_bulb', 'copper_door', 'copper_trapdoor']
        if mc.startswith('26.'):
            shapes += ['copper_chest', 'copper_golem_statue', 'copper_bars', 'copper_chain',
                       'copper_lantern', 'lightning_rod']
        pulp = 'mhera:chemical_reaction/wood_pulp_paper'
        species = ['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'rubber']
        if mc != '1.19.2':
            species.append('cherry')
        if mc.startswith('26.'):
            species.append('pale_oak')
        for species_id in species:
            for kind in ('log', 'wood'):
                for prefix in ('', 'stripped_'):
                    path = prefix + species_id + '_' + kind
                    if path != 'oak_log':
                        budgets[pulp + '_' + path] = expected[pulp]
        for stage in ('exposed', 'weathered', 'oxidized'):
            base = f'mhera:chemical_reaction/clean_{stage}_copper'
            for shape in shapes:
                budgets[base + '_' + shape] = expected[base]
        found = {}
        for mod, repo in REPOS.items():
            if mod == 'cpera' and mc != '26.1.2':
                continue
            root = ROOT.parent / repo
            project = root if mod == 'cpera' else root / 'src' / loader / mc
            jar = project / 'build/libs' / f'{mod}-{target}-4.0.0.jar'
            identity = f'{target}/{jar.name}'
            files[identity] = jar
            checksums[identity] = digest(jar)
            if mod == 'mhera' and check_dependencies:
                for directory in DEPENDENCIES:
                    copy = ROOT.parent / directory / jar.name
                    require(digest(copy) == checksums[identity], 'stale dependency ' + str(copy))
                require(lock.get(jar.name) == checksums[identity], 'stale Cultivera lock ' + identity)
            with ZipFile(jar) as archive:
                metadata(archive, loader, mc, mod)
                for key, budget, data in recipes(archive, mod):
                    require(key not in found, f'{target}: duplicate {key}')
                    require(budgets.get(key) == budget, f'{target} {key}: {budget} vs {budgets.get(key)}')
                    found[key] = data
        require(budgets.keys() == found.keys(), f'{target}: missing {budgets.keys() - found.keys()}')
        definitions[target] = found
        print(target, len(found), 'packaged reaction definitions checked')
    require(len(files) == 36, 'wrong number of artifacts')
    if not output:
        return
    output.mkdir(parents=True, exist_ok=False)
    for key, jar in files.items():
        dest = output / key
        dest.parent.mkdir(exist_ok=True)
        shutil.copyfile(jar, dest)
        require(digest(dest) == checksums[key], 'copy changed ' + key)
    (output / 'SHA256SUMS.txt').write_text(''.join(f'{v}  {k}\n' for k, v in sorted(checksums.items())))
    (output / 'chemical-reactions.json').write_text(json.dumps(definitions, ensure_ascii=False, indent=2) + '\n')
    shutil.copyfile(ROOT/'docs/ADDON_INTEGRATION.md', output/'ADDON_INTEGRATION.md')
    notes = (ROOT/'docs/4.0.0.md').read_text().replace('../tools/migration/', 'tools/migration/')
    (output / 'RELEASE_NOTES.md').write_text(notes.split('## Artifacts & SHA-256')[0] +
        '## Artifacts & SHA-256\n\n| JAR | SHA-256 |\n|---|---|\n' +
        ''.join(f'| `{k}` | `{v}` |\n' for k, v in sorted(checksums.items())))
    shutil.copytree(ROOT/'tools/migration', output/'tools/migration',
                    ignore=shutil.ignore_patterns('__pycache__','*.pyc'))
    print(output, len(checksums), 'JARs verified')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', type=Path, help='create a new candidate bundle after verification')
    parser.add_argument('--definitions-only', action='store_true', help='allow preflight before updating dependency locks')
    options = parser.parse_args()
    if options.output and options.definitions_only:
        parser.error('assembling candidates requires the full dependency audit')
    audit(options.output, not options.definitions_only)
