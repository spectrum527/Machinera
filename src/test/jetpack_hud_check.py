"""Exercise actual mod-list controls, saved client settings, four corners and the probe."""

import argparse
from pathlib import Path
import re
import time

from client_acceptance import launch
from platform_play_check import Client, leave

CORNERS = ("BOTTOM_RIGHT", "BOTTOM_LEFT", "TOP_LEFT", "TOP_RIGHT")


def exercise(run, probe):
    c = Client(run)
    config = c.directory / "config/mhera-client.toml"

    def shot(name):
        time.sleep(0.45)
        c.act("snapshot-ui:" + name)

    def settings():
        c.act("client-settings")
        s = c.check("settings", lambda s: bool(s.get("settingButtons")), 8)
        print(s["settingButtons"], flush=True)
        return s

    def advance(target, reload=False):
        print("Setting", target, flush=True)
        selected = c.act("hud-next")
        if reload:
            # Reproduce the loader re-reading the last save while the player is editing.
            assert selected["hudPosition"] == target
            config.write_text(
                config.read_text().replace("machineSounds = true", "machineSounds = false")
            )
            c.check(
                "reload-before-done",
                lambda s: s["hudPosition"] == "BOTTOM_RIGHT"
                and s.get("settingButtons") == selected["settingButtons"],
                8,
            )
        c.act("sound-done")
        s = c.check(
            "saved-" + target,
            lambda s: s["screen"] in ("TitleScreen", "") and s["hudPosition"] == target,
            8,
        )
        assert re.search(rf'(?m)^\s*jetpackHudPosition\s*=\s*"{target}"', config.read_text())
        expected = "false" if reload else "true"
        assert f"machineSounds = {expected}" in config.read_text()
        return s

    s = c.check("title", lambda s: s["screen"] == "TitleScreen" and not s["overlay"])
    assert s["hudPosition"] == CORNERS[0] and s["probeLoaded"] == probe
    settings()
    shot("client-settings")
    advance("BOTTOM_LEFT", reload=True)
    settings()
    c.act("sound-enable")
    advance("TOP_LEFT")
    settings()
    advance("TOP_RIGHT")
    settings()
    c.act("hud-next")
    c.act("settings-undo")
    c.act("sound-done")
    c.check("undo", lambda s: s["screen"] == "TitleScreen" and s["hudPosition"] == "TOP_RIGHT", 6)
    settings()
    c.act("settings-reset")
    c.act("sound-done")
    c.check(
        "saved-BOTTOM_RIGHT",
        lambda s: s["screen"] == "TitleScreen" and s["hudPosition"] == "BOTTOM_RIGHT",
        6,
    )
    assert 'jetpackHudPosition = "BOTTOM_RIGHT"' in config.read_text()
    c.enter("connect", "dedicated")
    for line in (
        "gamemode survival @p",
        "gamerule doMobSpawning false",
        "time set noon",
        "fill -12 79 -8 12 79 14 minecraft:smooth_stone",
        "fill -4 79 4 4 79 4 minecraft:polished_deepslate",
        "fill -2 80 4 2 81 4 minecraft:polished_andesite",
        "fill -2 82 4 2 82 4 minecraft:polished_deepslate",
        "setblock -1 83 4 mhera:batbox",
        "setblock 0 83 4 mhera:macerator",
        "setblock 1 83 4 mhera:compressor",
        "tp @p 0.5 80 1.5 0 11",
        "item replace entity @p armor.chest with mhera:electric_jetpack[mhera:fe=312000L]",
    ):
        run.command(line)
    if probe:
        run.command("item replace entity @p weapon.mainhand with theoneprobe:probe")
    c.check(
        "ready",
        lambda s: s.get("jetpackEnergy") == 312000
        and s["grounded"]
        and abs(s["height"] - 80) < 0.1,
        12,
    )
    c.act("flight-g")
    time.sleep(0.2)
    run.command("tp @p 0.5 82.42 1.5 0 11")
    c.check("hover", lambda s: s["jetpackEnergy"] < 311700 and s["height"] > 80.15, 10)
    c.act("hide-chat")
    time.sleep(2.8)
    for corner in CORNERS:
        if c.act("state")["hudPosition"] != corner:
            settings()
            advance(corner)
        c.check("active-" + corner, lambda s: s["hudPosition"] == corner and s["height"] > 80.15, 6)
        shot("hud-" + corner.lower())
    run.command("effect give @p minecraft:night_vision 60 0 false")
    time.sleep(0.3)
    c.act("hide-chat")
    shot("hud-effects")
    settings()
    advance("BOTTOM_RIGHT")
    c.act("hud-narrow")
    c.check("narrow", lambda s: 320 <= s["hudWidth"] < 480 and s["hudHeight"] >= 240, 8)
    c.act("hide-chat")
    shot("hud-compact")
    c.act("gui-scale:2")
    c.check("rescaled", lambda s: s["hudPosition"] == "BOTTOM_RIGHT", 6)
    shot("hud-rescaled")
    c.act("flight-g")
    c.check("landing", lambda s: s["grounded"], 5)
    time.sleep(1.2)
    shot("hud-landing")
    leave(c, "disconnect")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--directory", type=Path, required=True)
    parser.add_argument("--probe", type=Path)
    parser.add_argument("--prepared", action="store_true")
    parser.add_argument("--language", default="zh_cn")
    args = parser.parse_args()
    with launch(
        args.directory.resolve(),
        prepared=args.prepared,
        language=args.language,
        extra_mods=[args.probe] if args.probe else [],
    ) as run:
        exercise(run, args.probe is not None)
        print("Four corners, saved configuration and landing passed")
