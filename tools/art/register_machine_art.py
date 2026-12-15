"""Refresh the provenance and SHA-256 ledgers after running MachineSprites.java."""

from collections import defaultdict
import csv
from hashlib import sha256
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / 'assets'
AUTHOR = 'tools/art/MachineSprites.java'


def update_csv(name, replacements):
    """Keep untouched rows, ordering and the original line endings."""
    path = ASSETS / name
    lines = path.read_bytes().decode().splitlines(keepends=True)
    with path.open('w', encoding='utf-8', newline='') as stream:
        writer = csv.writer(stream, lineterminator='\n')
        for line in lines:
            key = line.split(',', 1)[0]
            if key in replacements:
                writer.writerow(replacements.pop(key))
            else:
                stream.write(line)
        writer.writerows(replacements[key] for key in sorted(replacements))


def register(paths):
    ledger = ASSETS / 'SOURCES.md'
    lines = ledger.read_text(encoding='utf-8').splitlines()
    pending = {}
    for path in sorted(paths):
        description = '工作动画帧时长' if path.endswith('.mcmeta') else '原创机器像素稿'
        pending[path] = (f'| `{path}` | new | Machinera 项目 | CC BY-SA 4.0 | '
                         f'{description} `{AUTHOR}` | 2026-12-15 |')
    for i, line in enumerate(lines):
        if line.startswith('| '):
            key = line.split('|')[1].strip(' `')
            if key in pending:
                lines[i] = pending.pop(key)
    if pending:
        lines.extend(['', '## 4.0 机器表面与工作动画', '',
                      '| resource_path | status | author | license | source | date |',
                      '|---|---|---|---|---|---|', *pending.values()])
    ledger.write_text('\n'.join(lines) + '\n', encoding='utf-8')


def main():
    by_machine = defaultdict(set)
    with (ROOT / 'build/machine-art.tsv').open(encoding='utf-8') as file:
        for name, path in csv.reader(file, delimiter='\t'):
            by_machine['mhera:' + name].add(Path(path).as_posix())
    paths = set().union(*by_machine.values())
    hashes = {p: [p, sha256((ROOT / p).read_bytes()).hexdigest(), 'Machinera ' + AUTHOR]
              for p in paths}
    update_csv('PRODUCTION-TEXTURES.csv', hashes)
    catalog = 'REGISTRY-ART-CATALOG.csv'
    with (ASSETS / catalog).open(encoding='utf-8') as stream:
        previous = {row[0]: row for row in csv.reader(stream)}
    languages = [json.loads((ASSETS / 'mhera/lang' / (language + '.json')).read_text(encoding='utf-8'))
                 for language in ('zh_cn', 'en_us')]
    rows = {}
    for key, faces in by_machine.items():
        if key == 'mhera:coke_kiln':
            faces.add('assets/mhera/textures/blocks/steam/refractory_bricks.png')
        if key not in previous:
            labels = [lang['block.' + key.replace(':', '.')] for lang in languages]
            previous[key] = [key, 'yes', 'yes', '方块物品 | 机器与设备', *labels, '', '', '']
        row = previous[key]
        row[6] = ' | '.join(sorted(faces))
        row[8] = 'machinera_original'
        rows[key] = row
    update_csv(catalog, rows)
    animations = {p + '.mcmeta' for p in paths if (ROOT / (p + '.mcmeta')).exists()}
    register(paths | animations)
    print(f'{len(by_machine)} blocks, {len(paths)} textures, {len(animations)} animations')


if __name__ == '__main__':
    main()
