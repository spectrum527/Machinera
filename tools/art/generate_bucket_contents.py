"""Redraw the industrial bucket surfaces from their registered fluid appearances (Pillow)."""

import csv
from pathlib import Path

from PIL import Image


ROOT = Path(__file__).resolve().parents[2]
TEXTURES = ROOT / "assets/mhera/textures"

# Lit from the upper left. Each row starts at (4,3), (3,4), or (5,5) on
# the 16px canvas, leaving the rear lip and the two iron ears to the base model.
# d/s/m/l/h are the deepest shadow, shadow, body, light and reflection.
SURFACES = {
    "air": ("ssmlmmss", "dsmhllsmmd", "smmlls"),
    "biogas": ("mllmmsss", "smmllsmhms", "slmmms"),
    "biomass": ("ssmmlmss", "smlhmsmlls", "msmlms"),
    "brine": ("smlmmlls", "smlhmslmhs", "mllmms"),
    "chlorine": ("ssmllmms", "smlhmslhmd", "smmlls"),
    "construction_foam": ("smlmsmls", "dhlmshlmmd", "smlmms"),
    "coolant": ("ssmmlmms", "smlhhllmms", "mmlmms"),
    "creosote": ("dsssmmss", "smlhhmssmd", "ssmlls"),
    "distilled_water": ("ssmmlmss", "smlhhmllms", "mllmms"),
    "fertilizer_slurry": ("dssmmlls", "dmlhsmllmd", "smmlms"),
    "heavy_water": ("ssmmllms", "smllmmhhms", "smmmld"),
    "hot_coolant": ("smmllmss", "smlhhmmlls", "smlmmd"),
    "hot_water": ("mlmmllms", "smmhllmmhs", "sllmms"),
    "deuterium": ('ssmmllms', 'dsmllsmhls', 'sslmls'),
    "tritium": ('ssmmllms', 'dsmllsmhls', 'sslmls'),
    "superheavy_water": ('ssmmllms', 'smllmmhhms', 'smmmld'),
    "fusion_fuel": ('ssmmllms', 'dsmllsmhls', 'sslmls'),
    "hydrogen": ("ssmmllms", "dsmllsmhls", "sslmls"),
    "organic_herbicide": ("smmmllms", "smhllmmmld", "smlmms"),
    "oxygen": ("smllmmss", "dshlmmslls", "smmmls"),
    "pahoehoe_lava": ("ddsmlmss", "dmlhmsmlhd", "msmlsd"),
    "sodium_chlorate_solution": ("smlmmlls", "smlhhllmhs", "mllmms"),
    "sodium_chloride_solution": ("ssmmlmss", "smlhhmllhs", "smllms"),
    "sodium_hydroxide": ("ssmmmlls", "smlhhllmms", "smllms"),
    "steam": ("smlmmlls", "sllhmmslls", "mmlhms"),
    "superheated_steam": ("smllhmss", "dmlhmmlhms", "sllmms"),
    "uu_matter": ("dssmmlls", "dmlhhmmsld", "ssmmls"),
}


def surface_palette(fluid):
    opacity, red, green, blue = bytes.fromhex(fluid["argb"])
    with Image.open(TEXTURES / (fluid["still_texture"] + ".png")) as still:
        pixels = [rgb[:3] for rgb in still.convert("RGBA").getdata() if rgb[3]]
    # Rank actual texels by their luminance after the same RGB multiplication
    # used by the world renderer. Sample the entire animation strip.
    colors = sorted(
        ((r * red // 255, g * green // 255, b * blue // 255) for r, g, b in pixels),
        key=lambda rgb: 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2],
    )
    low, body, high = (colors[round((len(colors) - 1) * p)] for p in (0.08, 0.50, 0.95))
    tones = (
        tuple(round(c * 0.70) for c in low),
        tuple(round(c * 0.89) for c in low),
        body,
        tuple(round(c + (255 - c) * 0.10) for c in high),
        tuple(round(c + (255 - c) * 0.30) for c in high),
    )
    # Thin gases reveal the inside of the pail between the brighter wisps.
    alpha = (255,) * 5
    if int(fluid["density"]) <= 0:
        alpha = (opacity // 2, 3 * opacity // 4, opacity,
                 opacity + (255 - opacity) // 4, opacity + (255 - opacity) // 2)
    return {key: (*rgb, a) for key, rgb, a in zip("dsmlh", tones, alpha)}


def main():
    with (ROOT / "spec/registry/industrial-fluids.tsv").open(encoding="utf-8") as source:
        for fluid in csv.DictReader(source, delimiter="\t"):
            name = fluid["path"]
            destination = TEXTURES / "items/bucket" / f"{name}.png"
            if not destination.is_file():
                destination = TEXTURES / "items/bucket_contents" / f"{name}.png"
            palette = surface_palette(fluid)
            image = Image.new("RGBA", (16, 16))
            rows = SURFACES.get(name, SURFACES["distilled_water"])
            for y, (x0, row) in enumerate(zip((4, 3, 5), rows), start=3):
                if len(row) != 16 - 2 * x0:
                    raise ValueError(f"Invalid bucket mouth width for {name} at row {y}")
                for x, key in enumerate(row, start=x0):
                    image.putpixel((x, y), palette[key])
            image.save(destination, optimize=True)


if __name__ == "__main__":
    main()
