"""Check one 1.21.1 field from English and Chinese clients on the same dedicated server."""

import argparse
from pathlib import Path
import shutil

from client_acceptance import companion, launch
from crop_client_acceptance import NAMES, PLANT, SPECIES, capture, genome, seed_named, setup_packs
from platform_play_check import Client, leave


def join(client, player, language):
    client.check("ready", lambda s: s["screen"] == "TitleScreen" and not s["overlay"])
    client.enter("connect", "connected")
    client.run.command(f'item replace entity {player} hotbar.1 with mhera:crop_seed_bag'
                       f'[mhera:crop_genome="{genome(4)}"]')
    client.check("login-catalog", lambda s: s["player"] == player and seed_named(s, SPECIES)
                 and not seed_named(s, "Missing") and not seed_named(s, "缺少"))
    client.act("pack-on")
    client.check("translated", lambda s: s["reloadDone"] and not s["overlay"]
                 and seed_named(s, NAMES[language][0]))


def observe(clients, label, available):
    for client, player, language, _ in clients:
        missing = "缺少" if language == "zh_cn" else "Missing"
        expected = NAMES[language][0] if available else missing
        client.check(label, lambda s: s["world"] and s["player"] == player
                     and s["uiTarget"] == PLANT and seed_named(s, expected))
        capture(client, label)


def exercise(run, peer):
    setup_packs(run)
    resources = Path("client/resourcepacks/qa-status")
    shutil.copytree(run.directory / resources, peer.directory / resources)
    primary, secondary = Client(run), Client(peer)
    clients = [
        (primary, "P2Tester", "en_us", "0.2 100 0.5 -90 26"),
        (secondary, "P2Peer", "zh_cn", "4.8 100 0.5 90 26"),
    ]
    for client, player, language, _ in clients:
        join(client, player, language)
    run.command("list")
    run.command("time set noon")
    run.command("weather clear")
    run.command("gamerule randomTickSpeed 0")
    run.command("fill -4 99 -4 9 99 4 minecraft:stone")
    run.command("fill 2 99 -1 2 99 1 minecraft:farmland[moisture=7]")
    for _, player, _, position in clients:
        run.command(f"tp {player} {position}")
    for z, stage in ((-1, 0), (0, 5), (1, 11)):
        run.command(f'setblock 2 100 {z} {PLANT}[crossed=true]'
                    + '{cropSeed:"' + genome(4) + '",cropFrame:"mhera:crop_stick",cropStage:'
                    + str(stage) + '.0d}')
    observe(clients, "both_connected", True)
    run.command('datapack disable "file/crop-acceptance"')
    observe(clients, "both_paused", False)
    leave(secondary, "peer_left")
    secondary.enter("connect", "peer_rejoined_while_paused")
    observe(clients, "both_still_paused", False)
    run.command('datapack enable "file/crop-acceptance"')
    observe(clients, "both_restored", True)
    run.command("list")
    leave(secondary, "exit")
    leave(primary, "exit")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--directory", type=Path, required=True)
    parser.add_argument("--prepared", action="store_true")
    args = parser.parse_args()
    with launch(args.directory, prepared=args.prepared, language="en_us") as run:
        with companion(run, "zh_cn") as peer:
            exercise(run, peer)


if __name__ == "__main__":
    main()
