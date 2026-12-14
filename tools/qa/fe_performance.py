"""Run the Machinera 3.9.9 and 4.0.0 grid probes on copies of one flat NeoForge 26.2 world.

Example with an existing NeoForge developer server launcher and accepted server EULA
    python3 tools/qa/fe_performance.py --launcher build/fe/matrix1/26.2 \
        --java-home "$JAVA_HOME" --legacy ../Ecolera/.mhera-libs/mhera-neoforge-26.2-3.9.9.jar \
        --output build/fe/performance
"""
from __future__ import annotations

import argparse
import csv
import hashlib
import json
import math
import platform
from pathlib import Path
import shlex
import shutil
import statistics
import subprocess
import zipfile

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "tools/qa/fe_performance/PerformanceProbe.java"
NEO_ARGS = Path("libraries/net/neoforged/neoforge/26.2.0.95/unix_args.txt")
META = """license="LGPL-3.0-only"
[[mods]]
modId="era_grid_probe"
version="1"
displayName="Era power grid benchmark"
"""
SERVER = """server-ip=127.0.0.1
server-port=0
online-mode=true
level-name=world
level-seed=20261215
generate-structures=false
pause-when-empty-seconds=0
view-distance=3
simulation-distance=3
level-type=minecraft:flat
generator-settings={"layers":[{"block":"minecraft:bedrock","height":1},{"block":"minecraft:dirt","height":2},{"block":"minecraft:grass_block","height":1}],"biome":"minecraft:plains","structure_overrides":[]}
"""


def digest(file):
    return hashlib.sha256(file.read_bytes()).hexdigest()


def probe(args):
    classes = args.output / "classes"
    classes.mkdir()
    launch = shlex.split((args.launcher / NEO_ARGS).read_text())
    cp = launch[launch.index("-cp") + 1]
    subprocess.run([args.java_home / "bin/javac", "-proc:none", "-classpath", cp,
                    "-d", classes, SOURCE], check=True)
    jar = args.output / "era_grid_probe.jar"
    with zipfile.ZipFile(jar, "w", compression=zipfile.ZIP_DEFLATED) as archive:
        archive.writestr("META-INF/neoforge.mods.toml", META)
        for cls in sorted(classes.rglob("*.class")):
            archive.write(cls, cls.relative_to(classes))
    return jar


def run(args, version, qa, jar=None):
    folder = args.output / version
    (folder / "mods").mkdir(parents=True)
    (folder / "libraries").symlink_to(args.launcher / "libraries", target_is_directory=True)
    shutil.copyfile(args.launcher / "eula.txt", folder / "eula.txt")
    shutil.copyfile(qa, folder / "mods" / qa.name)
    (folder / "server.properties").write_text(SERVER)
    if jar:
        shutil.copytree(args.output / "seed/world", folder / "world")
        shutil.copyfile(jar, folder / "mods" / jar.name)
    cmd = [str(args.java_home / "bin/java"), "-XX:ActiveProcessorCount=3", "-XX:+UseG1GC",
           "-Xms1g", "-Xmx2g", f"-Dprobe.version={version}", f"-Dprobe.ticks={args.ticks}",
           f"-Dprobe.warm={args.warm}", "@" + str(NEO_ARGS), "nogui"]
    with (folder / "console.log").open("w") as log:
        print("Starting", version, flush=True)
        subprocess.run(cmd, cwd=folder, text=True, stdout=log, stderr=subprocess.STDOUT,
                       check=True, timeout=args.timeout, stdin=subprocess.DEVNULL)
    if not (folder / "world/level.dat").is_file():
        raise RuntimeError(f"Missing server world for {version}")
    if jar:
        if not (folder / "phases.csv").is_file():
            raise RuntimeError(f"Probe did not complete. See {folder}/console.log")
        return summarize(folder, version, args.ticks)
    return []


def summarize(folder, version, ticks):
    with (folder / "ticks.csv").open() as f:
        samples = list(csv.DictReader(f))
    with (folder / "phases.csv").open() as f:
        phases = list(csv.DictReader(f))
    if len(phases) != 5 or len(samples) != 5 * ticks:
        raise RuntimeError(f"Incomplete samples for {version}")
    result = []
    for phase in phases:
        name = phase["workload"]
        selected = [s for s in samples if s['workload'] == name]
        ordered = sorted(int(s["nanos"]) / 1e6 for s in selected)
        assert len(ordered) == ticks

        def percentile(q):
            return ordered[math.ceil(ticks * q) - 1]

        row = dict(version=version, **phase, ticks=ticks,
                   median_ms=round(statistics.median(ordered), 5),
                   p95_ms=round(percentile(.95), 5), p99_ms=round(percentile(.99), 5),
                   peak_heap_mib=round(max(int(s["heap_used_bytes"]) for s in selected) / 2**20, 3),
                   retained_delta_mib=round((int(phase["heap_after_gc"]) - int(phase["heap_before"])) / 2**20, 3),
                   delivered_fe_per_tick=round(float(phase["delivered_fe"]) / ticks, 3),
                   counts="lower_bound" if version == "3.9.9" else "FeNetwork.statistics")
        if version == "4.0.0" and float(phase["debited_fe"]) != float(phase["delivered_fe"]):
            raise AssertionError(f"Non-conserving FE flow in {name}")
        if name != "idle" and float(phase["delivered_fe"]) <= 0:
            raise AssertionError(f"No energy moved in {name}")
        result.append(row)
        print(version, name, row["median_ms"], row["p95_ms"], row["p99_ms"],
              row["rebuilds"], row["searches"], row["retained_delta_mib"], flush=True)
    return result


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--launcher", required=True, type=Path, help="NeoForge 26.2 development launcher directory")
    p.add_argument("--java-home", required=True, type=Path)
    p.add_argument("--legacy", required=True, type=Path)
    p.add_argument("--candidate", type=Path, default=ROOT / "src/neoforge/26.2/build/libs/mhera-neoforge-26.2-4.0.0.jar")
    p.add_argument("--output", required=True, type=Path)
    p.add_argument("--seed-world", type=Path, help="Use the probe-only seed/world from a previous run")
    p.add_argument("--ticks", type=int, default=1000)
    p.add_argument("--warm", type=int, default=100)
    p.add_argument("--timeout", type=int, default=360)
    p.add_argument("--reverse", action="store_true", help="Run 4.0.0 before 3.9.9")
    args = p.parse_args()
    if args.ticks < 10 or args.warm < 10:
        p.error("Need at least 10 warm-up and 10 measured ticks per workload")
    args.output = args.output.resolve()
    args.launcher = args.launcher.resolve()
    args.java_home = args.java_home.resolve()
    args.output.mkdir(parents=True, exist_ok=False)
    qa = probe(args)
    versions = [("3.9.9", args.legacy), ("4.0.0", args.candidate)]
    if args.reverse:
        versions.reverse()
    jars = {}
    for version, jar in versions:
        dest = args.output / jar.name
        shutil.copyfile(jar, dest)
        jars[version] = dest
    meta = dict(platform=platform.platform(), cpu=platform.machine(), java=subprocess.check_output(
        [args.java_home / "bin/java", "--version"], text=True).strip(), warm=args.warm,
        measured=args.ticks, active_processors=3, tick_target=200, version_order=list(jars),
        files={f.name: digest(f) for f in [*jars.values(), qa, SOURCE, args.launcher / NEO_ARGS]})
    if args.seed_world:
        previous = args.seed_world.parent.parent / "run.json"
        if args.seed_world.parent.name != "seed" or not previous.is_file():
            p.error("Use the seed/world directory created by this benchmark")
        if digest(args.seed_world / "level.dat") != json.loads(previous.read_text())["world_hash"]:
            p.error("The supplied level metadata differs from the recorded seed")
        shutil.copytree(args.seed_world, args.output / "seed/world")
    else:
        run(args, "seed", qa)
    meta["world_hash"] = digest(args.output / "seed/world/level.dat")
    (args.output / "run.json").write_text(json.dumps(meta, indent=2) + "\n")
    rows = []
    for version, jar in jars.items():
        rows.extend(run(args, version, qa, jar))
    with (args.output / "summary.csv").open("w") as f:
        writer = csv.DictWriter(f, fieldnames=list(rows[0]))
        writer.writeheader()
        writer.writerows(rows)


if __name__ == "__main__":
    main()
