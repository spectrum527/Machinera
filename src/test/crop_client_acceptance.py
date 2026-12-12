"""Exercise a real 1.21.1 client with server-only crop data, reloads and a resource pack."""

import argparse
import base64
import json
from pathlib import Path
import shutil
import time

from client_acceptance import ROOT, launch
from platform_play_check import Client, leave
from platform_ui_matrix import load_cases, run_cases, check_layout


SPECIES = "orchard:rain_grain"
PLANT = "mhera:crop_carrier"
TRAITS = {"drought": 71, "flavor": 16, "pollen": 23, "starch": 42}
NAMES = {
    "zh_cn": ("雨麦", "耐旱性", "风味", "花粉", "淀粉"),
    "en_us": ("Rain Grain", "Drought tolerance", "Flavor", "Pollen", "Starch"),
}


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def genome(scan):
    values = [f"v1|{SPECIES}|{scan}"]
    for key, number in TRAITS.items():
        encoded = base64.urlsafe_b64encode(str(number).encode()).decode().rstrip("=")
        values.append(f"orchard:{key}={encoded}")
    return "|".join(values)


def setup_packs(run):
    pack = run.directory / "server/world/datapacks/crop-acceptance"
    write(pack / "pack.mcmeta", {"pack": {"pack_format": 48, "description": "Crop acceptance"}})
    data = pack / "data/orchard/mhera_crops"
    write(data / "species/rain_grain.json", {
        "schema": 1, "stages": 12, "traits": ["orchard:" + key for key in TRAITS],
        "name_key": "crop.orchard.rain_grain",
        "appearance": {"textures": [f"orchard:blocks/crop/stage_{i}" for i in range(4)]},
        "harvest": {"outputs": [{"item": "minecraft:wheat", "count": 2}]},
    })
    for key, number in TRAITS.items():
        write(data / "traits" / (key + ".json"), {
            "schema": 1, "type": "mhera:int", "default": number, "range": [0, 99],
            "visible_at": 4, "name_key": "trait.orchard." + key,
        })
    resources = run.directory / "client/resourcepacks/qa-status"
    write(resources / "pack.mcmeta", {"pack": {"pack_format": 34, "description": "Crop art"}})
    art = resources / "assets/orchard"
    for language, titles in NAMES.items():
        labels = {"crop.orchard.rain_grain": titles[0]}
        labels.update({"trait.orchard." + key: label for key, label in zip(TRAITS, titles[1:])})
        write(art / "lang" / (language + ".json"), labels)
    textures = art / "textures/blocks/crop"
    textures.mkdir(parents=True, exist_ok=True)
    for i in range(4):
        shutil.copyfile(ROOT / f"assets/mhera/textures/blocks/crop/sticky_reed_{i}.png",
                        textures / f"stage_{i}.png")
    run.command("reload")
    deadline = time.monotonic() + 60
    while time.monotonic() < deadline:
        if "with 51 species" in (run.directory / "server.log").read_text(errors="replace"):
            return
        time.sleep(.2)
    raise AssertionError("The test data pack did not load")


def capture(client, name):
    client.act("hide-chat")
    time.sleep(.5)
    client.act("snapshot-ui:" + name)
    source = client.directory / "screenshots" / (name + ".png")
    destination = client.run.directory / source.name
    for _ in range(100):
        if source.is_file() and source.stat().st_size:
            time.sleep(.15)
            shutil.copy2(source, destination)
            return destination
        time.sleep(.1)
    raise AssertionError("No screenshot for " + name)


def seed_named(state, expected):
    return any(expected in item.get("seedName", "") and item.get("mhera:crop_genome") == genome(4)
               for item in state.get("uiInventory", []))


def dynamic(client, language, case):
    command = client.run.command
    label = NAMES[language][0]
    command("clear P2Tester")
    command("item replace entity P2Tester weapon.mainhand with mhera:cropnalyzer[mhera:eu=1000.0d]")
    command('item replace entity P2Tester hotbar.1 with mhera:crop_seed_bag[mhera:crop_genome="'
            + genome(3) + '"]')
    client.check("login-catalog", lambda s: any(
        SPECIES in it.get("seedName", "") and "Missing" not in it["seedName"]
        and "缺少" not in it["seedName"] for it in s["uiInventory"]))
    client.act("pack-on")
    client.check("translated-bag", lambda s: s["reloadDone"] and not s["overlay"]
                 and any(label in it.get("seedName", "") for it in s["uiInventory"]))
    client.act("ui-item:cropnalyzer")
    client.check("dynamic-analyzer", lambda s: s["screen"] == "AnalyzerScreen")
    for at in ("34,207", "16,15", "32,15"):
        client.act("click-ui:" + at)
    scanned = client.check("dynamic-scan", lambda s: any(
        slot["x"] == 41 and slot["y"] == 7 and slot.get("mhera:crop_genome") == genome(4)
        for slot in s["panel"]["slots"]))
    check_layout(case, scanned)
    client.act("move-ui:-8,-8")
    capture(client, "four_traits")
    client.act("scroll-ui:70,80")
    client.act("move-ui:-8,-8")
    capture(client, "four_traits_scrolled")
    client.act("esc")
    client.check("dynamic-return", lambda s: not s["screen"] and seed_named(s, label))
    command("time set noon")
    command("weather clear")
    command("gamerule randomTickSpeed 0")
    command("tp P2Tester 0.2 100 0.5 -90 26")
    command("fill 2 99 -1 2 99 1 minecraft:farmland[moisture=7]")
    for z, stage in ((-1, 0), (0, 5), (1, 11)):
        command(f'setblock 2 100 {z} {PLANT}[crossed=true]'
                + '{cropSeed:"' + genome(4) + '",cropFrame:"mhera:crop_stick",cropStage:'
                + str(stage) + '.0d}')
    command("item replace entity P2Tester weapon.mainhand with minecraft:air")
    client.check("carrier", lambda s: s["uiTarget"] == PLANT and s["uiHeld"] == "minecraft:air")
    capture(client, "three_stages")
    command('datapack disable "file/crop-acceptance"')
    missing = "缺少" if language == "zh_cn" else "Missing"
    client.check("paused", lambda s: s["uiTarget"] == PLANT and seed_named(s, missing))
    capture(client, "paused")
    command('datapack enable "file/crop-acceptance"')
    client.check("restored", lambda s: s["uiTarget"] == PLANT and seed_named(s, label))
    capture(client, "restored")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--directory", type=Path, required=True)
    parser.add_argument("--prepared", action="store_true")
    parser.add_argument("--language", choices=NAMES, default="en_us")
    args = parser.parse_args()
    case = next(c for c in load_cases(ROOT / "src/test/ui/world-and-items.json")
                if c["id"] == "cropnalyzer")
    with launch(args.directory, prepared=args.prepared, language=args.language) as run:
        setup_packs(run)
        client = Client(run)
        client.check("ready", lambda s: s["screen"] == "TitleScreen" and not s["overlay"])
        client.enter("connect", "connected")
        run.command("op P2Tester")
        run_cases(client, run.command, "P2Tester", run.directory, [case],
                  lambda name: capture(client, name), "esc", "hide-chat")
        dynamic(client, args.language, case)
        leave(client, "disconnected")
        client.enter("connect", "reconnected")
        client.check("fresh-login", lambda s: s["uiTarget"] == PLANT and seed_named(
            s, NAMES[args.language][0]))
        leave(client, "exit")


if __name__ == "__main__":
    main()
