import json
from pathlib import Path
import unittest


ASSETS = Path(__file__).resolve().parents[2] / "assets/mhera"


class HeatPanelTest(unittest.TestCase):
    HEAT_SOURCES = (
        "electric_heat_generator",
        "solid_heat_generator",
        "fluid_heat_generator",
        "rt_heat_generator",
        "liquid_heat_exchanger",
    )
    HEAT_CONSUMERS = (
        "blast_furnace",
        "fermenter",
        "steam_generator",
        "centrifuge",
        "induction_furnace",
    )

    def test_all_heat_sources_display_live_heat_output_and_keep_bounds(self):
        layouts = json.loads((ASSETS / "gui/workshop-layouts.json").read_text(encoding="utf-8"))[
            "machines"
        ]
        for device in self.HEAT_SOURCES:
            panel = layouts[device]
            label_texts = [label["text"] for label in panel.get("labels", [])]
            self.assertIn("heat_output", label_texts, device)
            self.assertNotIn("heat", label_texts, device)
            panel_w, _ = panel["panel"]
            inv_top = panel["inventory"][1]
            for label in panel.get("labels", []):
                left, top, width, height = label["rect"]
                self.assertGreaterEqual(left, 0, device)
                self.assertLessEqual(left + width, panel_w, device)
                self.assertLessEqual(top + height, inv_top, device)
            for control in panel.get("controls", []):
                left, top, width, height = control["rect"]
                self.assertGreaterEqual(left, 0, device)
                self.assertLessEqual(left + width, panel_w, device)
                self.assertLessEqual(top + height, inv_top, device)

        electric = layouts["electric_heat_generator"]
        self.assertIn("heater_resistance", [label["text"] for label in electric["labels"]])
        self.assertEqual(
            [control["icon"] for control in electric["controls"]], ["heater_current"]
        )

        for device in self.HEAT_CONSUMERS:
            panel = layouts[device]
            values = [m["value"] for m in panel.get("meters", [])] + [
                l["text"] for l in panel.get("labels", [])
            ]
            self.assertIn("heat", values, device)

    def test_bilingual_lang_and_wiki_symmetry(self):
        required_keys = (
            "gui.mhera.workshop.electric_heat_generator.0",
            "gui.mhera.workshop.electric_heat_generator.1",
            "gui.mhera.workshop.electric_heat_generator.2",
            "gui.mhera.workshop.electric_heat_generator.3",
            "gui.mhera.workshop.heat_output",
            "gui.mhera.workshop.heat_output_detail",
            "gui.mhera.workshop.heat_buffer",
            "gui.mhera.workshop.heater_current_short",
            "gui.mhera.workshop.heater_resistance_short",
            "gui.mhera.workshop.heater_current_hint",
            "gui.mhera.workshop.heater_joule",
            "gui.mhera.workshop.heater_efficiency",
            "gui.mhera.workshop.heater_no_coils",
            "top.mhera.heat_output",
        )
        for lang in ("zh_cn", "en_us"):
            table = json.loads((ASSETS / f"lang/{lang}.json").read_text(encoding="utf-8"))
            for key in required_keys:
                self.assertIn(key, table, f"{lang} missing {key}")

        for entry in ("electric_heat_generator", "heatpack", "coil"):
            zh = json.loads(
                (ASSETS / f"era_wiki/entries/zh_cn/{entry}.json").read_text(encoding="utf-8")
            )
            en = json.loads(
                (ASSETS / f"era_wiki/entries/en_us/{entry}.json").read_text(encoding="utf-8")
            )
            self.assertEqual(zh["id"], en["id"])
            self.assertEqual(zh["category"], en["category"])
            self.assertEqual(
                [s["id"] for s in zh["sections"]],
                [s["id"] for s in en["sections"]],
                entry,
            )


if __name__ == "__main__":
    unittest.main()
