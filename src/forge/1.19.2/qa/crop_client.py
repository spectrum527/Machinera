"""Validate old seed bags and a server-provided plant on a physical Forge client."""

import argparse
import json
from pathlib import Path
import time

from authored_screens import audit, complete_png, load_devices
from physical_play import exercise, logs, until
from verify import MODULE, ROOT, write_json


def crops(client):
    run = client.run
    pack = run.directory / "server/world/datapacks/crop-acceptance"
    data = pack / "data/orchard/mhera_crops/species"
    data.mkdir(parents=True)
    write_json(pack / "pack.mcmeta", {"pack": {"pack_format": 10, "description": "Crop acceptance"}})
    write_json(data / "rain_grain.json", {
        "schema": 1, "stages": 12, "traits": [], "appearance": {"reuse": "mhera:sticky_reed"},
        "name_key": "block.mhera.sticky_reed_crop",
    })
    run.command("reload")
    until(lambda: "with 51 species" in logs(run.directory, "server"),
          "Server did not load the crop pack", run.server)
    screens = load_devices(ROOT / "spec/gui/world-portable-panels.json")
    analyzer = next(case for case in screens if case["id"].removeprefix("mhera:") == "cropnalyzer")
    result = audit(client, [analyzer], {})
    if result["errors"]:
        raise AssertionError(result["errors"])
    run.command("gamerule randomTickSpeed 0")
    run.command("clear P2Tester")
    run.command('item replace entity P2Tester hotbar.1 with mhera:crop_seed_bag'
                '{mhera_crop_genome:"v1|orchard:rain_grain|1"}')
    run.command("tp P2Tester 29.5 90 23.2 0 26")
    run.command("fill 28 89 25 30 89 25 minecraft:farmland[moisture=7]")
    for x, stage in ((28, 0), (29, 5), (30, 11)):
        run.command(f'setblock {x} 90 25 mhera:crop_carrier[crossed=true]'
                    + '{cropSeed:"v1|orchard:rain_grain|0",cropFrame:"mhera:crop_stick",cropStage:'
                    + str(stage) + '.0d}')
    client.check("carrier", lambda s: s["uiTarget"] == "mhera:crop_carrier")
    for scene, action, expected in [("three_stages", None, None),
                                    ("paused", "disable", 50), ("restored", "enable", 51)]:
        if action:
            offset = len(logs(run.directory, "server"))
            run.command(f'datapack {action} "file/crop-acceptance"')
            until(lambda: f"with {expected} species" in logs(run.directory, "server")[offset:],
                  "Reload crop definitions", run.server)
        name = "Missing definition (orchard:rain_grain)" if action == "disable" else "Stickreed Crop"
        client.check(scene, lambda state: state["uiTarget"] == "mhera:crop_carrier"
                     and any(name in stack.get("seedName", "") for stack in state["uiInventory"]))
        time.sleep(.5)
        client.act("snapshot-ui:" + scene)
        path = client.directory / "screenshots" / f"authored-{scene}.png"
        until(lambda: complete_png(path), "Crop screen capture", run.client)
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    directory = args.output.resolve()
    directory.mkdir(parents=True)
    manifest = json.loads((MODULE / "build/qa-play/launch.json").read_text())
    result = exercise(directory, manifest, profile=crops)
    write_json(directory / "result.json", result)


if __name__ == "__main__":
    main()
