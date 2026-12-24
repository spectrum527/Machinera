"""Isolated 1.21.1 survival client and dedicated server flight checks."""

import argparse
from pathlib import Path
import time

from client_acceptance import launch
from platform_play_check import Client, leave


def check_flight(c):
    command = c.run.command
    c.check("title", lambda s: s["screen"] == "TitleScreen" and not s["overlay"])
    c.enter("connect", "dedicated")
    c.check("binding", lambda s: s.get("flightKey") == "key.keyboard.g")
    for line in (
        "gamemode survival @p",
        "gamerule doMobSpawning false",
        "forceload add -16 -16 15 191",
        "gamerule naturalRegeneration false",
    ):
        command(line)
    time.sleep(1)
    for z in range(0, 192, 32):
        command(f"fill -6 79 {z} 6 79 {z + 31} minecraft:stone")
    command("fill -6 80 158 6 124 158 minecraft:stone")

    def reset(pack, charge, fluid=None):
        for key in ("flight-stop", "flight-release", "flight-stand"):
            c.act(key)
        command("item replace entity @p armor.chest with minecraft:air")
        command("tp @p 0.5 80 1.5 0 0")
        c.check(
            pack + "-reset",
            lambda s: s.get("chestItem") == "minecraft:air"
            and s["grounded"]
            and abs(s["height"] - 80) < 0.1,
            10,
        )
        command("effect give @p minecraft:instant_health 1 5 true")
        data = (
            f'mhera:jetpack_fuel={{id:"mhera:{fluid}",amount:{charge}}}'
            if fluid
            else f"mhera:fe={charge}L"
        )
        command(f"item replace entity @p armor.chest with mhera:{pack}[{data}]")
        c.check(
            pack + "-ready",
            lambda s: s.get("flightFuel" if fluid else "jetpackEnergy") == charge,
            10,
        )
        c.act("hide-chat")

    def hold():
        c.act("flight-g-down")
        time.sleep(0.65)
        c.act("flight-g-up")
        time.sleep(0.15)

    reset("electric_jetpack", 400000)
    hold()
    c.act("flight-start")
    c.check("off-jump", lambda s: s["height"] > 80.3 and s["jetpackEnergy"] == 400000, 4)
    c.act("flight-stop")
    c.check("off-lands", lambda s: s["grounded"] and s["jetpackEnergy"] == 400000, 4)
    hold()
    c.act("flight-walk")
    run = c.check("sprint", lambda s: s["flightSpeed"] > 2, 6)
    c.act("flight-start")
    thrust = c.check(
        "powered-run",
        lambda s: s["height"] > 83 and s["flightSpeed"] > 2 and s["jetpackEnergy"] < 400000,
        5,
    )
    assert thrust["flightZ"] > run["flightZ"] + 1 and (400000 - thrust["jetpackEnergy"]) % 32 == 0
    c.act("snapshot-ui:flight-thrust")
    c.act("flight-g")
    c.act("flight-stop")
    time.sleep(0.35)
    start = c.act("state")
    c.check(
        "hover-strafe",
        lambda s: s["flightZ"] > start["flightZ"] + 1
        and abs(s["height"] - start["height"]) < 0.4
        and 0 < start["jetpackEnergy"] - s["jetpackEnergy"]
        and (start["jetpackEnergy"] - s["jetpackEnergy"]) % 28 == 0,
        5,
    )
    c.act("flight-stand")
    # Exercise the stock dedicated-server floating timeout with allow-flight left disabled.
    c.check(
        "long-hover",
        lambda s: s["flightTick"] >= start["flightTick"] + 105
        and abs(s["height"] - start["height"]) < 0.5,
        9,
    )
    c.act("snapshot-ui:flight-hover")
    c.act("flight-crouch")
    time.sleep(0.4)
    assert abs(c.act("state")["height"] - start["height"]) < 0.5
    c.act("flight-start")
    c.check(
        "controlled-descent", lambda s: s["height"] < start["height"] - 1 and not s["grounded"], 4
    )
    c.act("flight-release")
    c.check("hover-rise", lambda s: s["height"] > start["height"] + 1, 5)
    c.act("flight-stop")
    c.act("flight-g")
    c.check("ordinary-two-modes", lambda s: s["grounded"], 6)
    reset("compressed_gas_jetpack", 8000, "air")
    c.act("flight-back")
    time.sleep(0.45)
    c.act("flight-air-pack")
    c.act("flight-first")
    c.act("flight-start")
    air = c.check("air-thrust", lambda s: s["height"] > 82 and s.get("flightFuel", 8000) < 8000, 5)
    assert (8000 - air["flightFuel"]) % 4 == 0
    c.act("flight-g")
    c.act("flight-stop")
    time.sleep(0.25)
    air = c.act("state")
    c.check(
        "air-hover",
        lambda s: air["flightFuel"] - s["flightFuel"] >= 10
        and abs(s["height"] - air["height"]) < 0.4,
        5,
    )
    c.act("flight-g")
    c.check("air-two-modes", lambda s: s["grounded"], 6)
    reset("jetpack", 30000, "hydrogen")
    c.act("flight-g")
    c.act("flight-g")
    c.act("flight-start")
    gas = c.check("hydrogen-jet", lambda s: s["flightSpeed"] > 10 and s["flightFuel"] < 30000, 6)
    assert (30000 - gas["flightFuel"]) % 16 == 0
    c.act("flight-stop")
    time.sleep(0.3)
    gas = c.act("state")
    c.check(
        "hydrogen-glide",
        lambda s: s["flightZ"] > gas["flightZ"] + 2 and s["flightFuel"] == gas["flightFuel"],
        4,
    )
    reset("high_voltage_electric_jetpack", 4000000)
    c.act("flight-back")
    time.sleep(0.45)
    c.act("flight-high-pack")
    c.act("flight-first")
    c.act("flight-g")
    c.act("flight-g")
    c.act("flight-start")
    c.check("jet-launch", lambda s: s["height"] > 81 and s["flightSpeed"] > 5, 5)
    top = c.check("top-speed", lambda s: s["flightSpeed"] > 31 and s["flightZ"] > 42, 6)
    assert top["flightSpeed"] <= 36.1 and (4000000 - top["jetpackEnergy"]) % 384 == 0
    c.act("flight-hud")
    c.act("flight-stop")
    time.sleep(0.3)
    glide = c.act("state")
    c.check(
        "free-glide",
        lambda s: s["flightZ"] > glide["flightZ"] + 5
        and s["jetpackEnergy"] == glide["jetpackEnergy"],
        3,
    )
    c.act("flight-crouch")
    c.act("flight-start")
    c.check(
        "braking",
        lambda s: 1 < s["flightSpeed"] < 20 and s["jetpackEnergy"] < glide["jetpackEnergy"],
        4,
    )
    c.check("stopped", lambda s: s["flightSpeed"] < 0.8, 4)
    c.act("flight-release")
    c.check("jet-after-braking", lambda s: s["flightSpeed"] > 8, 5)
    c.check("wall-impact", lambda s: s["flightZ"] > 157 and s["flightHp"] < top["flightHp"], 8)
    reset("electric_jetpack", 3400)
    c.act("flight-start")
    c.check("low-ascent", lambda s: s["height"] > 83 and s["jetpackEnergy"] < 3300, 4)
    c.check(
        "reserve",
        lambda s: s["jetpackEnergy"] < 2800 and s["flightYSpeed"] < 0 and s["height"] > 81,
        5,
    )
    c.act("flight-stop")
    c.act("flight-reserve")
    c.check("reserve-lands", lambda s: s["grounded"] and s["jetpackEnergy"] > 0, 7)
    time.sleep(1)
    c.act("flight-ground")
    reset("electric_jetpack", 2800)
    c.act("flight-g")
    time.sleep(0.3)
    command("tp @p 0.5 100 1.5 0 0")
    first = c.check(
        "full-reserve-start", lambda s: s["height"] > 97 and s["jetpackEnergy"] < 2800, 4
    )
    end = c.check(
        "full-reserve-exhausted", lambda s: s["jetpackEnergy"] == 0 and s["height"] > 81, 8
    )
    assert (
        91
        <= (end["flightTick"] - first["flightTick"] + (2800 - first["jetpackEnergy"]) // 28)
        <= 108
    )
    c.check("no-free-hover-after-empty", lambda s: s["grounded"] and s["height"] == 80, 4)
    leave(c, "disconnect")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--directory", type=Path, required=True)
    parser.add_argument("--prepared", action="store_true")
    args = parser.parse_args()
    with launch(args.directory.resolve(), prepared=args.prepared, language="zh_cn") as session:
        client = Client(session)
        check_flight(client)
        print(f"{len(client.checks)} flight checks passed")
