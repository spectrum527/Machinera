"""Check the wearable exports and the painter atlas template before platform builds."""

import json
from pathlib import Path
import subprocess
import sys
import unittest

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "assets/mhera"
BONES = {
    "armorHead", "armorBody", "armorLeftArm", "armorRightArm", "armorLeftLeg",
    "armorRightLeg", "armorLeftBoot", "armorRightBoot", "armorBack", "armorWings",
}


class ArmorArtTest(unittest.TestCase):
    def test_painter_variants_follow_the_blank_roller(self):
        subprocess.run([sys.executable, ROOT / "tools/art/generate_painters.py"], check=True)

    def test_bedrock_export_contract(self):
        files = sorted((ASSETS / "geo").glob("*.geo.json"))
        self.assertTrue(files)
        for path in files:
            with self.subTest(model=path.stem):
                root = json.loads(path.read_text(encoding="utf-8"))
                self.assertEqual(root["format_version"], "1.12.0")
                geometry, = root["minecraft:geometry"]
                limits = [geometry["description"][f"texture_{axis}"] for axis in ("width", "height")]
                self.assertGreater(min(limits), 0)
                names = set()
                for bone in geometry["bones"]:
                    self.assertNotIn(bone["name"], names)
                    names.add(bone["name"])
                    self.assertNotIn("rotation", bone)
                    if not bone.get("cubes"):
                        continue
                    self.assertIn(bone["name"], BONES)
                    for cube in bone["cubes"]:
                        self.assertEqual(set(cube["uv"]), {"north", "south", "east", "west", "up", "down"})
                        for face in cube["uv"].values():
                            for start, size, limit in zip(face["uv"], face["uv_size"], limits, strict=True):
                                for edge in (start, start + size):
                                    self.assertTrue(-1e-6 <= edge <= limit + 1e-6, (bone["name"], face))
