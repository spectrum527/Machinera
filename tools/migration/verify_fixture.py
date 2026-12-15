#!/usr/bin/env python3
"""Generate a disposable 3.2.5 or 3.9.9 sample or test a clone twice on matching 4.0.0 server JARs."""

import argparse
import json
from pathlib import Path
import queue
import re
import shutil
import subprocess
import threading
import time

from migrate import TARGETS, inventory, migrate, read_jars
from records import required

SUPPLIES = {
    "mnera": ("mint_machine", "mnera:{stored_eu:120d}"),
    "trera": ("smart_port", "trera:{eu:120d}"),
    "ecera": ("water_gas_machine", "ecera_eu:120d"),
    "avera": ("mold_press", "avera_eu:120d"),
}


def fixtures(mc, full, core, adapters=True):
    forge = TARGETS[mc][0] == "forge"
    for i, kind in enumerate(("lv", "mv", "hv", "ev", "iv") if adapters else ()):
        for mode, facing in enumerate(("east", "north")):
            yield (f"setblock {i + 1} 286 {1 + mode * 3} mhera:{kind}_energy_adapter"
                   f"[facing={facing}]{{eu:{256 * 4**i}d,mode:{mode}}}")
    # Half FE in the transformer, below half in the chest and above half inside the shulker.
    yield "setblock 8 286 2 mhera:ev_transformer[facing=up]{eu:359.875d,credit:0.2d,mode:0}"
    if core:
        yield ("execute in minecraft:the_nether run setblock 9 180 11 " +
               "mhera:mv_transformer[facing=south]{eu:340d,mode:2}")
        nested = ('{Slot:0b,id:"minecraft:shulker_box",Count:1b,tag:{BlockEntityTag:'
                  '{id:"minecraft:shulker_box",Items:[{Slot:0b,id:"mhera:re_battery",Count:1b,'
                  'tag:{mhera_energy:449.9d}}]}}}' if forge else
                  '{Slot:0b,id:"minecraft:shulker_box",count:1,components:{"minecraft:container":'
                  '[{slot:0,item:{id:"mhera:re_battery",count:1,components:{"mhera:eu":449.9d}}}]}}')
        yield "setblock 10 286 5 minecraft:chest{Items:[" + nested + "]}"
    else:
        for name, z, amount in (("kitchen_base", 1, 2500), ("juicer", 3, 155)):
            yield (f"setblock 10 286 {z} cvera:{name}" +
                   '{cvera:{version:1,machine:"' + name + '",energy:' + str(amount) + 'd,inventory:{}}}')
        if mc == "26.1.2":
            yield "setblock 11 286 4 cpera:eu_adapter{Energy:{energy:31415}}"
    if not adapters:
        yield ('setblock 11 286 1 minecraft:chest{Items:[{Slot:1b,id:"mhera:re_battery",' +
               ('Count:1b,tag:{mhera_energy:500.1d}}]}' if forge else 'count:1,components:{"mhera:eu":500.1d}}]}'))
    elif forge:
        yield ('setblock 11 286 1 minecraft:chest{Items:[{Slot:0b,id:"mhera:iv_energy_adapter",Count:1b},'
               '{Slot:1b,id:"mhera:re_battery",Count:1b,tag:{mhera_energy:500.1d}}]}')
    else:
        yield ('setblock 11 286 1 minecraft:chest{Items:[{Slot:0b,id:"mhera:iv_energy_adapter",count:1},'
               '{Slot:1b,id:"mhera:re_battery",count:1,components:{"mhera:eu":500.1d}}]}')
    if full:
        # Stop the water gas machine's built-in solar collector before seeding its FE.
        yield "setblock 7 288 9 minecraft:stone"
        for i, (mod, (block, state)) in enumerate(SUPPLIES.items()):
            yield f"setblock {i * 3 + 1} 286 9 {mod}:{block}" + "{" + ("StoredEu:120d" if forge else state) + "}"


def checks(mc, full, legacy, core, adapters=True):
    for i, kind in enumerate(("lv", "mv", "hv", "ev", "iv") if adapters else ()):
        for mode in (0, 1):
            n = 256 * 4**i
            if legacy:
                expected = [f"eu: {n}.0d", f"mode: {mode}"]
            else:
                expected = [f"mode: {1 if mode else 2}"]
                # The east-facing merger row forms a legal chain during a live server tick.
                # Verify each initial balance offline, then conserve the active row as a whole.
                if mode == 1 or kind == "iv":
                    expected.append(f"fe: {min(163840, n * 4)}L")
                if kind == "iv":
                    expected.append("refund_fe: 98304L")
            yield (i + 1, 1 + mode * 3), expected
    yield (8, 2), ["eu: 359.875d" if legacy else "fe: 1440L", "mode: 0"]
    if core:
        yield (9, 11), ["eu: 340.0d" if legacy else "fe: 1360L", "mode: 2"]
        yield (10, 5), ["minecraft:shulker_box", "mhera:re_battery", "449.9d" if legacy else "1800L"]
    else:
        yield (10, 1), ["energy: 2500.0d" if legacy else "fe: 10000L"]
        yield (10, 3), ["energy: 155.0d" if legacy else "fe: 620L"]
    expected = ["500.1d" if legacy else "2000L"]
    if adapters:
        expected.append("mhera:iv_energy_adapter" if legacy else "mhera:ev_transformer")
    yield (11, 1), expected
    if mc == "26.1.2" and not core:
        yield (11, 4), ["energy: 31415"]
    if full:
        for i in range(len(SUPPLIES)):
            yield (i * 3 + 1, 9), ["120.0d" if legacy else "fe: 480L"]


def server(opts, root, label, full, reject=False):
    mc, old = opts.mc, label == "legacy"
    adapters = getattr(opts, "legacy_version", "3.9.9") == "3.9.9"
    core = getattr(opts, "core_only", False)
    loader, version, _ = TARGETS[mc]
    location = ("minecraftforge/forge/" + mc + "-" + version if loader == "forge"
                else "neoforged/neoforge/" + version)
    launcher = "libraries/net/" + location + "/unix_args.txt"
    required((root / launcher).is_file(), root, "missing server launch arguments")
    command = [str(opts.java.resolve()), "-Xmx2G", "@" + launcher, "nogui"]
    process = subprocess.Popen(command, cwd=root, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                               stderr=subprocess.STDOUT, text=True, encoding="utf8", errors="replace")
    signal = queue.Queue()
    log = root / (label + ".txt")

    def stream():
        with log.open("w", encoding="utf8") as fp:
            for line in process.stdout:
                fp.write(line)
                fp.flush()
                if "Done (" in line:
                    signal.put(True)
        signal.put(False)

    thread = threading.Thread(target=stream, daemon=True)
    thread.start()

    def send(command):
        print(command, file=process.stdin, flush=True)

    try:
        started = signal.get(timeout=180)
        if reject:
            required(not started, log, "unsafe world was opened")
            process.wait(timeout=30)
            thread.join(timeout=10)
            body = log.read_text()
            required("Machinera migration failed. Refusing to open world" in body and
                     "Machinera server session started" not in body, log, "wrong reason for server exit")
            return
        required(started, log, "server failed to start")
        send("forceload add 0 0")
        if core:
            send("execute in minecraft:the_nether run forceload add 0 0")
        time.sleep(2 if core else 1)
        if old:
            for line in fixtures(mc, full, core, adapters):
                send(line)
            send("save-all flush")
            time.sleep(2)
        for (x, z), _ in checks(mc, full, old, core, adapters):
            prefix = "execute in minecraft:the_nether run " if (x, z) == (9, 11) else ""
            y = 180 if prefix else 286
            send(prefix + f"data get block {x} {y} {z}")
        if core:
            send("execute in minecraft:the_nether run forceload remove 0 0")
        send("save-all flush")
        send("stop")
        required(process.wait(timeout=100) == 0, log, "server failed on exit")
    finally:
        if process.poll() is None:
            process.terminate()
            process.wait(timeout=30)
        thread.join(timeout=10)
    body = log.read_text()
    required("/ERROR]" not in body and "/FATAL]" not in body, log, "errors in server log")
    required("Skipping invalid Ecolera gas process" not in body, log, "invalid Ecolera gas configuration")
    row_fe = {1: 0, 4: 0}
    for (x, z), expected in checks(mc, full, old, core, adapters):
        y = 180 if (x, z) == (9, 11) else 286
        row = next((line for line in body.splitlines() if f"]: {x}, {y}, {z} has the following block data:" in line), "")
        required(all(key in row for key in expected), log, f"{x},{y},{z} expected {expected}, saw {row}")
        if not old and x <= 5 and z in row_fe:
            match = re.search(r"(?<![a-z_])fe: (\d+)L", row)
            cap = [2560, 10240, 40960, 163840, 163840][x - 1]
            required(match and 0 <= int(match.group(1)) <= cap, log, f"invalid balance at {x},286,{z}")
            row_fe[z] += int(match.group(1))
    if not old and adapters:
        required(row_fe == {1: 250880, 4: 250880}, log, "adapter row totals changed " + repr(row_fe))
    print(f"{mc} {label} verified in {root}", flush=True)


def run(opts):
    root = opts.instance.resolve()
    root.mkdir(parents=True, exist_ok=False)
    required("eula=true" in opts.eula.read_text().splitlines(), opts.eula, "supply the test environment's accepted EULA")
    shutil.copy2(opts.eula, root / "eula.txt")
    (root / "libraries").symlink_to((opts.launcher / "libraries").resolve(), target_is_directory=True)
    (root / "server.properties").write_text(
        "server-ip=127.0.0.1\nserver-port=0\nonline-mode=true\nlevel-seed=20261212\n"
        "view-distance=3\nsimulation-distance=3\nspawn-protection=0\n")
    mods = root / "mods"
    mods.mkdir()
    version = getattr(opts, "legacy_version", "3.9.9") if opts.create else "4.0.0"
    loader = TARGETS[opts.mc][0]
    core = getattr(opts, "core_only", False)
    wanted = {"mhera"} if core else {"mhera", "wikiera", "cvera"}
    if opts.mc == "26.1.2" and not core:
        wanted.add("cpera")
    if opts.full:
        wanted |= set(SUPPLIES)
    for mod in sorted(wanted):
        name = f"{mod}-{loader}-{opts.mc}-{version}.jar"
        matches = [path for path in opts.mods.rglob(name) if "devlibs" not in path.parts]
        required(len(matches) == 1, name, "supply one unambiguous matching production JAR")
        shutil.copy2(matches[0], mods / name)
    read_jars(mods, opts.mc, loader, wanted, version)
    if opts.create:
        server(opts, root, "legacy", opts.full)
        return

    source = opts.source.resolve()
    if getattr(opts, "automatic", False):
        # No old JAR, Python migration, or pre-converted level in the new instance.
        before = inventory(source)
        before.pop("session.lock", None)
        shutil.copytree(source, root / "world")
        if (source.parent / "config").exists():
            shutil.copytree(source.parent / "config", root / "config")
        rejection = getattr(opts, "reject", None)
        if rejection:
            world = root / "world"
            if rejection == "corrupt":
                (world / "invalid.dat").write_bytes(b"truncated legacy save")
            elif rejection == "backup":
                (root / "mhera-backups").write_bytes(b"not a directory")
            else:
                (world / ".mhera-migration-incomplete").write_text("interrupted")
            original = inventory(world)
            original.pop("session.lock", None)
            server(opts, root, "rejected", opts.full, reject=True)
            after = inventory(world)
            after.pop("session.lock", None)
            required(after == original, root, "rejected save was modified")
            if rejection == "corrupt":
                backups = list((root / "mhera-backups").glob("*/world"))
                required(len(backups) == 1 and inventory(backups[0]) == original, root, "missing backup")
            print(f"{opts.mc} refused {rejection}, source intact", flush=True)
            return
        for stage in ("initial", "restart"):
            server(opts, root, stage, opts.full)
            copies = list((root / "mhera-backups").glob("*/world"))
            required(len(copies) == 1 and inventory(copies[0]) == before,
                     root, "expected one byte-for-byte pre-migration backup")
            required(not (root / "world/.mhera-migration-incomplete").exists(), root, "incomplete commit")
            if opts.full:
                for name in ("ecera-common.toml", "trera/general.json"):
                    path = root / "config" / name
                    backups = list(path.parent.glob(path.name + ".pre-4-*.bak"))
                    required(len(backups) == 1 and backups[0].read_bytes() == (source.parent / "config" / name).read_bytes(),
                             path, "expected a single backup of legacy config")
                required("advancedSolarStorage = 128000" in (root / "config/ecera-common.toml").read_text(),
                         root, "Ecolera storage mismatch")
                required(json.loads((root / "config/trera/general.json").read_bytes())["terminalDispatchCostFe"] == 400,
                         root, "Transitera dispatch cost mismatch")
        return
    required(getattr(opts, "legacy_version", "3.9.9") == "3.9.9", root, "use --automatic for 3.2.5")
    report = root / "audit"
    result = migrate(source, report, source.parent / "mods", mods)
    required(result["status"] == "offline_verified" and result["refund_fe"] == 196608,
             report, "failed offline checks")
    adapters = [entry for ledger in (report / "records").glob("*.json")
                for entry in json.loads(ledger.read_bytes())["rows"]
                if entry["kind"] == "adapter" and "block_entities" in entry["location"]
                and "Items" not in entry["location"]]
    required(len(adapters) == 10, report, "missing adapter record")
    for i, tier in enumerate(("lv", "mv", "hv", "ev", "iv")):
        for mode in (1, 2):
            rows = [entry for entry in adapters if entry["original"] == f"mhera:{tier}_energy_adapter"
                    and entry["mode"] == mode]
            expected = min(163840, 1024 * 4**i)
            required(len(rows) == 1 and rows[0]["fe"] == expected, report, f"wrong {tier} mode {mode} balance")
    old_hashes = inventory(report)
    migrate(source, report, source.parent / "mods", mods)
    required(inventory(report) == old_hashes, report, "resume modified an audited directory")
    shutil.copytree(report / "world", root / "world")
    if (report / "config").is_dir():
        shutil.copytree(report / "config", root / "config")
    for stage in ("initial", "restart"):
        server(opts, root, stage, opts.full)
        required(inventory(source) == json.loads((report / "manifest.json").read_bytes())["identity"]["source_hashes"],
                 report, "source changed")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("mc", choices=TARGETS)
    parser.add_argument("instance", type=Path, help="new, non-existing temporary instance")
    parser.add_argument("--launcher", type=Path, required=True, help="matching installed server containing libraries/")
    parser.add_argument("--java", type=Path, required=True, help="java executable")
    parser.add_argument("--eula", type=Path, required=True, help="existing test environment eula.txt")
    parser.add_argument("--mods", type=Path, required=True, help="directory of matching release JARs")
    parser.add_argument("--legacy-version", choices=("3.2.5", "3.9.9"), default="3.9.9")
    parser.add_argument("--automatic", action="store_true", help="open an untouched clone directly in 4.0.0")
    parser.add_argument("--reject", choices=("corrupt", "backup", "interrupted"),
                        help="test a failed migration on another disposable copy")
    selection = parser.add_mutually_exclusive_group()
    selection.add_argument("--core-only", action="store_true", help="Machinera alone, nether and nested item checks")
    selection.add_argument("--full", action="store_true", help="also exercise all four optional Era projects")
    action = parser.add_mutually_exclusive_group(required=True)
    action.add_argument("--create", action="store_true", help="seed legacy test blocks in a fresh test world")
    action.add_argument("--source", type=Path, help="legacy world previously created by --create")
    opts = parser.parse_args()
    if (opts.reject and not opts.automatic) or (opts.automatic and opts.create):
        parser.error("--reject requires --automatic and --automatic requires --source")
    run(opts)
