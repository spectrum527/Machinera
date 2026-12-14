#!/usr/bin/env python3
"""Derive the optional ore intermediates exclusively from Machinera's own iron pixels."""
from hashlib import sha256
from io import BytesIO
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2] / "assets/mhera/textures/items/resource"
TEMPLATES = {"crushed/iron": 121, "purified/iron": 119, "dust/iron": 82, "dust/small_iron": 48}
PALETTES = {
    "osmium": ((26, 31, 51), (85, 133, 191), (225, 247, 255)),
    "nickel": ((46, 35, 23), (193, 153, 76), (255, 249, 202)),
    "zinc": ((26, 38, 39), (110, 159, 155), (237, 255, 239)),
}


def brightness(pixel):
    """Return an integer Rec. 709 luma index."""
    r, g, b = pixel[:3]
    return 2126 * r + 7152 * g + 722 * b


def tint(source, palette):
    """Interpolate dark, mid and light anchors in strict source luma order."""
    levels = sorted({brightness(pixel) for pixel in source.getdata() if pixel[3]})
    colors = {}
    distance = len(levels) - 1
    for rank, lum in enumerate(levels):
        step = min(1, rank * 2 // distance)
        remainder = rank * 2 - step * distance
        colors[lum] = tuple(
            (a * (distance - remainder) + b * remainder + distance // 2) // distance
            for a, b in zip(palette[step], palette[step + 1])
        )
    assert all(brightness(colors[a]) < brightness(colors[b]) for a, b in zip(levels, levels[1:]))
    result = Image.new("RGBA", source.size)
    result.putdata([(*colors[brightness(p)], p[3]) if p[3] else p for p in source.getdata()])
    assert source.getchannel("A").tobytes() == result.getchannel("A").tobytes()
    encoded = BytesIO()
    result.save(encoded, format="PNG", compress_level=9)
    return encoded.getvalue()


def main():
    for name, count in TEMPLATES.items():
        source = Image.open(ROOT / f"{name}.png").convert("RGBA")
        assert source.size == (16, 16) and sum(bool(p[3]) for p in source.getdata()) == count
        for ore, palette in PALETTES.items():
            path = ROOT / (name.replace("iron", ore) + ".png")
            encoded = tint(source, palette)
            assert tint(source, palette) == encoded
            if not path.is_file() or path.read_bytes() != encoded:
                path.write_bytes(encoded)
            print(sha256(encoded).hexdigest(), path.relative_to(ROOT))


if __name__ == "__main__":
    main()
