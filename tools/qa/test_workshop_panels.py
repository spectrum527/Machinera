"""Check machine hit boxes and atlas regions before launching a client."""

import itertools
import json
from pathlib import Path
import struct
import unittest


ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "assets/mhera"
PANELS = (
    "metal_former", "fermenter", "blast_furnace", "fluid_recycler", "replicator", "solar_distiller", "coke_kiln",
    "classic_electrolyzer", "steam_generator", "liquid_heat_exchanger", "magnetizer",
    "steam_kinetic_generator", "wind_kinetic_generator", "water_kinetic_generator",
    "manual_kinetic_generator", "electric_kinetic_generator", "stirling_kinetic_generator", "kinetic_generator",
)


class WorkshopPanelsTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.layouts = json.loads((ASSETS / "gui/workshop-layouts.json").read_text())["machines"]
        magnet = json.loads((ASSETS / "gui/power-layouts.json").read_text())["magnetizer"]
        cls.layouts["magnetizer"] = {
            **magnet, "atlas": magnet["texture"], "panel": [magnet["width"], magnet["height"]],
        }
        cls.cases = {
            c["id"]: c for spec in ("workshop", "power-and-storage")
            for c in json.loads((ROOT / f"src/test/ui/{spec}.json").read_text())
        }

    def check_regions(self, regions, width, height):
        for x, y, w, h in regions:
            self.assertGreaterEqual(min(x, y), 0)
            self.assertGreater(min(w, h), 0)
            self.assertLessEqual(x + w, width)
            self.assertLessEqual(y + h, height)
        for a, b in itertools.combinations(regions, 2):
            self.assertTrue(any(a[i] + a[i+2] <= b[i] or b[i] + b[i+2] <= a[i] for i in (0, 1)),
                            f"Overlapping regions {a} and {b}")

    def test_interactive_regions_match_native_client_probes(self):
        for name in PANELS:
            with self.subTest(device=name):
                layout = self.layouts[name]
                case = self.cases[name]
                self.assertEqual(case["size"], layout["panel"])
                self.assertEqual(case["atlas"], layout["atlas"])
                slots = list(layout["slots"].values())
                if layout["inventory"]:
                    left, rows, bar = layout["inventory"]
                    self.assertEqual(sorted(case["anchors"]), sorted(slots + [[left, rows], [left, bar]]))
                    slots.extend([left + 18*i, y] for i in range(9) for y in (rows, rows+18, rows+36, bar))
                self.assertEqual(case["slots"], len(slots))
                regions = [(x-1, y-1, 18, 18) for x, y in slots]
                for kind in ("labels", "meters", "controls"):
                    regions.extend(tuple(el["rect"]) for el in layout.get(kind, []))
                self.check_regions(regions, *layout["panel"])

    def test_atlas_reserves_separate_space_for_each_dynamic_sprite(self):
        for name in PANELS:
            with self.subTest(device=name):
                layout = self.layouts[name]
                atlas = layout["atlas"]
                image = (ASSETS / "textures/gui" / (atlas + ".png")).read_bytes()
                self.assertEqual((256, 256), struct.unpack(">II", image[16:24]))
                regions = {(0, 0, *layout["panel"])}
                for m in layout.get("meters", []):
                    w, h = m["rect"][2:]
                    if "sprite" in m:
                        source, u, v = m["sprite"]
                        self.assertEqual(atlas, source)
                        regions.add((u, v, w, h))
                    if "overlay" in m:
                        source, dx, dy, u, v, ow, oh = m["overlay"]
                        self.assertEqual(atlas, source)
                        self.check_regions([(dx, dy, ow, oh)], w, h)
                        regions.add((u, v, ow, oh))
                # The recycler, pump and induction furnace borrow the same battery well.
                for machine in self.layouts.values():
                    for picture in machine.get("draw", []):
                        if picture["atlas"] == atlas:
                            u, v = picture["uv"]
                            w, h = picture["rect"][2:]
                            regions.update((u, v + i*h, w, h) for i in range(picture.get("kineticFrames", 1)))
                self.check_regions(regions, 256, 256)

    def test_turbine_distinguishes_exhaust_from_condensate(self):
        layout = self.layouts["steam_kinetic_generator"]
        x, y = layout["slots"]["0"]
        gauges = {m["value"]: m for m in layout["meters"]}
        self.assertEqual({"inlet", "byproduct", "outlet"}, set(gauges))
        self.assertLess(gauges["inlet"]["rect"][0], x)
        self.assertGreater(gauges["byproduct"]["rect"][0], x)
        self.assertGreater(gauges["outlet"]["rect"][1], y + 16)
        self.assertEqual({"inlet", "byproduct", "kinetic_output"}, {m["text"] for m in layout["labels"]})

    def test_kinetic_sources_keep_their_own_instruments(self):
        motor = self.layouts["electric_kinetic_generator"]
        self.assertEqual({str(i) for i in range(10)} | {"26"}, set(motor["slots"]))
        self.assertEqual(["energy", "kinetic_output"], [label["text"] for label in motor["labels"]])
        crank = self.layouts["manual_kinetic_generator"]
        self.assertEqual("minecraft:stick", self.cases["manual_kinetic_generator"]["held"])
        self.assertEqual("crank_stored", crank["meters"][0]["value"])
        stirling = self.layouts["stirling_kinetic_generator"]
        self.assertEqual(["inlet", "outlet"], [m["value"] for m in stirling["meters"]])
        self.assertIn("kinetic_output", [label["text"] for label in stirling["labels"]])
        for source in ("electric", "wind", "water", "stirling", "steam"):
            layout = self.layouts[source + "_kinetic_generator"]
            part, = layout["draw"]
            self.assertEqual(layout["atlas"], part["atlas"])
            self.assertGreater(part["kineticFrames"], 1)
            self.check_regions([part["rect"]], *layout["panel"])

    def test_storage_and_boiler_controls_cover_both_modes(self):
        for name in ("classic_electrolyzer", "steam_generator"):
            layout = self.layouts[name]
            control, = layout["controls"]
            self.assertEqual((0, "cycle_mode"), (control["action"], control["icon"]))
            x, y, w, h = control["rect"]
            clicks = self.cases[name]["clicks"]
            self.assertEqual(["1", "0"], [step["blockData"]["mhera_mode"] for step in clicks])
            for step in clicks:
                px, py = step["at"]
                self.assertTrue(x <= px < x + w and y <= py < y + h)
        boiler = self.layouts["steam_generator"]
        self.assertFalse(boiler["inventory"])
        meters = {m["value"]: m for m in boiler["meters"]}
        self.assertEqual(100_000, meters["heat"]["maximum"])
        self.assertIn("boiler_scale", meters)
        self.assertEqual({"0", "9"}, set(self.layouts["classic_electrolyzer"]["slots"]))
        self.assertEqual(set("012345"), set(self.layouts["magnetizer"]["slots"]))

    def test_kiln_plans_are_in_the_wiki_only(self):
        kiln = self.layouts["coke_kiln"]
        self.assertEqual({"0", "9"}, set(kiln["slots"]))
        self.assertNotIn("layers", kiln)
        self.assertEqual(["active", "progress", "outlet"], [m["value"] for m in kiln["meters"]])
        texture = "textures/gui/illustrations/coke_kiln_layers.png"
        size = struct.unpack(">II", (ASSETS / texture).read_bytes()[16:24])
        for language in ("zh_cn", "en_us"):
            entry = json.loads((ASSETS / "era_wiki/entries" / language / "coke_kiln.json").read_text())
            blocks = entry["sections"][0]["blocks"]
            diagram, = [b for b in blocks if b["type"] == "image"]
            self.assertEqual("mhera:" + texture, diagram["texture"])
            self.assertEqual(size, (diagram["width"], diagram["height"]))
            self.assertTrue(diagram["caption"])
            phrases = json.loads((ASSETS / "lang" / (language + ".json")).read_text())
            prefix = "gui.mhera.workshop.kiln."
            for key in ("unloaded", "air", "bricks", "hatch", "grate"):
                self.assertTrue(phrases[prefix + key])
            self.assertEqual(4, phrases[prefix + "unformed"].count("%s"))
