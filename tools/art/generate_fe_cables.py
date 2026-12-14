"""Draw the 4.x FE trunk and two redstone cables on a 16-pixel grid."""
from pathlib import Path
from PIL import Image
import csv
import hashlib

ROOT = Path(__file__).resolve().parents[2]
DYES = dict(zip(
    'white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black'.split(),
    'dfe9f0 ef8d32 d16ed4 67c9f5 ffdc44 a6ce45 f393b2 687887 a5b5bb 33b5b0 9256d6 587ee4 996546 629653 cd444b 404652'.split()))
CABLES = {
    'uhv': ('超高压导线', 'Ultra High Voltage Cable'),
    'high_speed_detector': ('高速检测导线', 'High-Speed Detector Cable'),
    'high_speed_splitter': ('高速分流导线', 'High-Speed Splitter Cable'),
}


def shade(rgb, n):
    return tuple(max(0, min(255, c + n)) for c in bytes.fromhex(rgb))


def draw(name, color, active, icon):
    image = Image.new('RGBA', (16, 16))
    ring = 'ffd478' if name == 'uhv' else '51decf' if 'detector' in name else 'd486f7'
    for y in range(16):
        for x in range(16):
            if icon:
                u, v = (x - y + 16) // 2, x + y - 15
                if not (1 <= u <= 14 and abs(v) <= 4):
                    continue
                if abs(v) == 4 or u in (1, 14):
                    image.putpixel((x, y), shade('121929', 0))
                    continue
            else:
                u, v = x, (y % 8) - 4
            metal = color if name == 'uhv' else '465467'
            tone = (-47, -35, -12, 45, 16, 1, -18, -41)[v + 4]
            if u % 8 in (2, 5):
                metal, tone = '263040', tone // 2
            if u % 8 in (3, 4):
                metal = ring
            if v == 0 and u % 8 not in (2, 5):
                metal = 'd5fbff' if name == 'uhv' else 'ff523a' if active else '7a2834'
            if name != 'uhv' and v in (-1, 1) and u % 8 in (3, 4):
                metal = 'ffc45a' if active else '52293c'
            image.putpixel((x, y), shade(metal, tone))
    return image


def main():
    paths = {}
    records = {}
    for name, labels in CABLES.items():
        textures = []
        def save(folder, key, image):
            path = 'assets/mhera/textures/' + folder + '/' + key + '.png'
            image.save(ROOT / path)
            textures.append(path)
            paths[path] = hashlib.sha256((ROOT / path).read_bytes()).hexdigest()
        if name == 'uhv':
            for dye, color in DYES.items():
                save('blocks/wiring/cable', 'uhv_cable_0_' + dye, draw(name, color, False, False))
        else:
            for active in (False, True):
                save('blocks/wiring/cable', name + '_cable_0' + ('_active' if active else ''), draw(name, '', active, False))
        save('items/cable', name + '_cable', draw(name, DYES['white'], False, True))
        records['mhera:' + name + '_cable'] = ['yes', 'yes', '导线与管道 | 方块物品', *labels, ' | '.join(textures), '', 'machinera_original']
        records['mhera:' + name + '_foam_cable'] = ['yes', 'no', '导线与管道', '泡沫' + labels[0], 'Foamed ' + labels[1], 'assets/mhera/textures/blocks/cf/foam.png | assets/mhera/textures/blocks/cf/wall_white.png', '', 'machinera_original']
    for filename, entries in (
        ('REGISTRY-ART-CATALOG.csv', records),
        ('PRODUCTION-TEXTURES.csv', {p: [h, 'Machinera tools/art/generate_fe_cables.py'] for p, h in paths.items()})):
        ledger = ROOT / 'assets' / filename
        existing = ledger.read_text().splitlines(keepends=True)
        with ledger.open('w', newline='') as stream:
            stream.writelines(line for line in existing if line.split(',')[0] not in entries)
            writer = csv.writer(stream, lineterminator='\n')
            for key, values in sorted(entries.items()):
                writer.writerow([key, *values])
    ledger = ROOT / 'assets/SOURCES.md'
    previous = ledger.read_text()
    new = [path for path in sorted(paths) if f'`{path}`' not in previous]
    if new:
        with ledger.open('a') as stream:
            stream.write('\n## 4.0 导线\n\n| resource_path | status | author | license | source | date |\n|---|---|---|---|---|---|\n')
            for path in new:
                stream.write(f'| `{path}` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |\n')


if __name__ == '__main__':
    main()
