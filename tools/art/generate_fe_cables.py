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


def item_icon(name):
    # Match the glass cable's 16x8 profile and the two signal cables' 16x10
    # housings. Both sit on the same centre line between rows 7 and 8.
    rings = {
        'uhv': ('fff4bb', 'ffd478', 'cf8d38', '80552e'),
        'high_speed_detector': ('bcfff5', '51decf', '20a99e', '146462'),
        'high_speed_splitter': ('f5d6ff', 'd486f7', 'a157c8', '5a387e'),
    }
    palette = {
        '#': '161e2b', '+': '465467', '-': '293446',
        'W': 'ffffff', 'P': 'dfe9f0', 'S': '95a6bc', 'D': '536379',
        'C': 'd5fbff', 'c': '62cee3', 'B': '273e54',
        'R': 'ff523a', 'r': '922f36', '*': 'ffb397',
        **dict(zip('Hhsl', rings[name])),
    }
    if name == 'uhv':
        rows = (
            '.##############.',
            '#W+HH+WWWW+HH+W#',
            '#P+hh+PPPP+hh+P#',
            '#C#hh#CCCC#hh#C#',
            '#c#ss#cBBc#ss#c#',
            '#S#ss#SSSS#ss#S#',
            '#D-ll-DDDD-ll-D#',
            '.##############.',
        )
    else:
        # Keep the detector's redstone cross and the splitter's separated contacts.
        if name == 'high_speed_detector':
            signal = ('DD*rDD', '++R+++', '-rRRr-', 'RRRRRR', '--Rr--', '--r---')
        else:
            signal = ('DDSSDD', '++WP++', '*RDDR*', 'RRDDRR', '--DD--', '------')
        rows = (
            '...##########...',
            '..#HHPPPPPPHH#..',
            '.##hh' + signal[0] + 'hh##.',
            '#WShh' + signal[1] + 'hhDD#',
            '#SShh' + signal[2] + 'hhDD#',
            '#SSss' + signal[3] + 'ssDD#',
            '#SSss' + signal[4] + 'ssDD#',
            '.##ss' + signal[5] + 'ss##.',
            '..#ll------ll#..',
            '...##########...',
        )
    image = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows, (16 - len(rows)) // 2):
        for x, pixel in enumerate(row):
            if pixel != '.':
                image.putpixel((x, y), shade(palette[pixel], 0))
    return image


def block_texture(name, color, active):
    image = Image.new('RGBA', (16, 16))
    ring = 'ffd478' if name == 'uhv' else '51decf' if 'detector' in name else 'd486f7'
    for y in range(16):
        for x in range(16):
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
                save('blocks/wiring/cable', 'uhv_cable_0_' + dye, block_texture(name, color, False))
        else:
            for active in (False, True):
                save('blocks/wiring/cable', name + '_cable_0' + ('_active' if active else ''), block_texture(name, '', active))
        save('items/cable', name + '_cable', item_icon(name))
        records['mhera:' + name + '_cable'] = ['yes', 'yes', '导线与管道 | 方块物品', *labels, ' | '.join(textures), '', 'machinera_original']
        records['mhera:' + name + '_foam_cable'] = ['yes', 'no', '导线与管道', '泡沫' + labels[0], 'Foamed ' + labels[1], 'assets/mhera/textures/blocks/cf/foam.png | assets/mhera/textures/blocks/cf/wall_white.png', '', 'machinera_original']
    for filename, entries in (
        ('REGISTRY-ART-CATALOG.csv', records),
        ('PRODUCTION-TEXTURES.csv', {p: [h, 'Machinera tools/art/generate_fe_cables.py'] for p, h in paths.items()})):
        ledger = ROOT / 'assets' / filename
        existing = ledger.read_text().splitlines(keepends=True)
        with ledger.open('w', newline='') as stream:
            writer = csv.writer(stream, lineterminator='\n')
            for line in existing:
                key = line.split(',', 1)[0]
                if key in entries:
                    writer.writerow([key, *entries.pop(key)])
                else:
                    stream.write(line)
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
