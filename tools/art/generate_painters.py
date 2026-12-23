"""Derive all roller colors from ngdaniel1404's painter.json and its atlas (PR #121)."""

import argparse
import copy
import json
from pathlib import Path

MODELS = Path(__file__).resolve().parents[2] / "assets/mhera/models/item"
DYES = (
    "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
    "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black",
)
BLANK = [10.08, 0.12, 11.92, 3.88]


def variants():
    template = json.loads((MODELS / "painter.json").read_text(encoding="utf-8"))
    for index, dye in enumerate(DYES):
        model = copy.deepcopy(template)
        x, y = index % 8 * 2, (index // 8 + 1) * 4
        painted = 0
        for element in model["elements"]:
            for face in element["faces"].values():
                if face["texture"] == "#1" and face["uv"] == BLANK:
                    face["uv"] = [x + 0.08, y + 0.12, x + 1.92, round(y + 3.88, 2)]
                    painted += 1
        if not painted:
            raise ValueError("painter.json has no roller faces on tools_atlas_cat4")
        yield MODELS / f"{dye}_painter.json", model


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--write", action="store_true", help="Update only changed variants")
    args = parser.parse_args()
    stale = []
    for path, model in variants():
        if path.exists() and json.loads(path.read_text(encoding="utf-8")) == model:
            continue
        if args.write:
            path.write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")
        else:
            stale.append(path.name)
    if stale:
        raise SystemExit("Run generate_painters.py --write to update " + ", ".join(stale))


if __name__ == "__main__":
    main()
