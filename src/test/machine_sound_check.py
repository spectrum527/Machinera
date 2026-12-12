"""Exercise machine audio on two physical 1.21.1 clients sharing a dedicated server."""

import argparse
import re
from pathlib import Path

from client_acceptance import companion, launch
from platform_play_check import Client, leave


def check_file(client, enabled):
    config = client.directory / "config/mhera-client.toml"
    expected = str(enabled).lower()
    if not re.search(rf"(?m)^\s*machineSounds\s*=\s*{expected}\b", config.read_text()):
        raise AssertionError(f"Expected machineSounds = {expected} in {config}")


def check_loops(client, name, starts, playing):
    client.check(name, lambda s: all(s[machine + "Starts"] == starts
                                    and s[machine + "Playing"] == playing
                                    for machine in ("macerator", "generator")), timeout=10)


def exercise(run, peer):
    primary, other = Client(run), Client(peer)
    for client in (primary, other):
        client.check("unbound", lambda s: s["screen"] == "TitleScreen" and not s["overlay"]
                     and s["soundBindings"] == 1 and s["soundKey"] == "key.keyboard.unknown")
        check_file(client, True)
        client.act("sound-settings")
        client.check("settings", lambda s: s["screen"] == "ConfigurationSectionScreen", 10)
        client.act("snapshot-ui:settings")
        client.act("esc")
        client.check("closed", lambda s: s["screen"] == "TitleScreen")
        client.enter("connect", "joined")
    run.command("fill -4 99 -4 5 99 4 minecraft:stone")
    run.command("tp P2Tester 0.5 100 0.5")
    run.command("tp P2Peer 3.5 100 0.5")
    for client in (primary, other):
        client.check("nearby", lambda s: s["uiY"] == 100 and s["grounded"])

    primary.act("bind-sounds")
    run.command("setblock 2 100 2 mhera:generator")
    run.command("item replace block 2 100 2 container.0 with minecraft:coal")
    run.command("execute as P2Tester at @s run ic2accept macerator")
    primary.check("menu", lambda s: s["screen"] == "MachineScreen", 10)
    primary.act("press-sounds")
    primary.act("esc")
    for client in (primary, other):
        check_loops(client, "default-on", 1, True)
    primary.act("press-sounds")
    check_loops(primary, "muted", 1, False)
    check_file(primary, False)
    for cue in ("machine.teleporter.use", "item.wrench.use"):
        run.command(f"execute at P2Tester run playsound mhera:{cue} block @a")
    other.check("peer-cues", lambda s: s["teleporterStarts"] == s["wrenchStarts"] == 1, 10)
    primary.check("only-tool", lambda s: s["teleporterStarts"] == 0 and s["wrenchStarts"] == 1, 10)
    check_loops(primary, "still-muted", 1, False)
    check_loops(other, "peer-unaffected", 1, True)
    check_file(other, True)
    primary.act("press-sounds")
    check_loops(primary, "resumed", 2, True)
    check_file(primary, True)
    run.command("execute at P2Tester run playsound mhera:machine.teleporter.use block @a")
    primary.check("resumed-cue", lambda s: s["teleporterStarts"] == 1, 10)
    run.command("execute as P2Tester at @s run ic2accept stop-macerator")
    run.command("setblock 2 100 2 minecraft:air")
    check_loops(primary, "removed", 2, False)
    check_loops(other, "removed", 1, False)
    for client in (primary, other):
        leave(client, "exit")
    for action, enabled in (("sound-disable", False), ("sound-enable", True)):
        primary.act("sound-settings")
        primary.act(action)
        primary.act("snapshot-ui:" + action)
        primary.act("sound-done")
        primary.check(action, lambda s: s["screen"] == "TitleScreen", 10)
        check_file(primary, enabled)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--directory", type=Path)
    parser.add_argument("--prepared", action="store_true")
    args = parser.parse_args()
    with launch(args.directory, prepared=args.prepared, language="zh_cn") as session:
        with companion(session, "en_us") as second:
            exercise(session, second)
