"""Run independent Forge crop providers and a JSON-only world in fresh server processes."""

import argparse
import hashlib
import json
import os
import re
from pathlib import Path
import shutil
import subprocess
import tempfile
from zipfile import ZipFile


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def check_fixture(path, provider):
    package = provider.split(".")[0] + "/"
    service = "META-INF/services/com.machinera.mhera.api.MachineraExtensionProvider"
    with ZipFile(path) as fixture:
        entries = fixture.namelist()
        if (service not in entries or fixture.read(service).decode().strip() != provider
                or provider.replace(".", "/") + ".class" not in entries):
            raise SystemExit(f"Missing provider implementation or SPI declaration in {path}")
        for entry in entries:
            if (entry.startswith("data/") or "mixin" in entry.lower()
                    or (entry.endswith(".class") and not entry.startswith(package))):
                raise SystemExit(f"Unexpected embedded resource or class in {path}: {entry}")


def properties(path):
    # Properties.store escapes the colon in namespaces, including the rain-grain ID.
    return dict(line.replace(r"\:", ":").split("=", 1) for line in path.read_text().splitlines()
                if "=" in line and not line.startswith("#"))


def check_report(root, phase, args, pids):
    report = root / "crop-run.properties"
    if not report.is_file():
        raise SystemExit(f"Missing {phase} result, see {root / (phase + '.log')}")
    report = report.rename(root / (phase + ".properties"))
    checks = properties(report)
    if checks.get("phase") != phase or checks.get("status") != "passed":
        raise SystemExit(report.read_text())
    pid = checks.get("pid")
    if not pid or pid in pids:
        raise SystemExit(f"Missing fresh server process in {report}")
    pids.add(pid)
    if phase == "write":
        # Independent mod listeners run in the same JVM. Both must have passed.
        competing = properties(root / "competing.properties")
        if (competing.get("pid") != pid or competing.get("status") != "passed"
                or competing.get("phase") != phase or competing.get("override-order") != "passed"
                or competing.get("mhera") != args.jar.name):
            raise SystemExit(f"Missing competing SPI check in {root}")
        checks["mhera_crop_checks"] = competing.get("mhera_crop_checks")
    if checks.get("mhera") != args.jar.name:
        raise SystemExit(f"Wrong production mod file in {report}")
    if phase in ("pack", "missing-provider", "write") and checks.get("mhera_crop_checks") != args.probe.name:
        raise SystemExit(f"Unexpected probe in {report}")
    if phase not in ("pack", "missing-provider") and checks.get("orchard") != args.fixture.name:
        raise SystemExit(f"Unexpected provider in {report}")
    expected = {
        "pack": {"rain-offspring": "garden:rain_grain"},
        "write": {"stale-plan": "passed", "harvest-full-low-success": "passed", "matron-item-fluid": "passed"},
        "read": {"legacy-config-reload": "passed", "matron-tank-reload": "passed"},
        "missing-provider": {"missing-provider-retained-data": "passed"},
        "restored-provider": {"restored-provider-harvest": "passed"},
    }
    if not expected.get(phase, {}).items() <= checks.items():
        raise SystemExit(f"Incomplete checks in {report}")
    return pid


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--forge", required=True)
    for name in ("server", "java", "eula", "output", "jar", "fixture", "probe", "example", "data"):
        parser.add_argument("--" + name, required=True, type=Path)
    args = parser.parse_args()
    if "eula=true" not in args.eula.read_text().splitlines():
        raise SystemExit("Supply the eula.txt of a previously accepted Minecraft server")
    platform = "win_args.txt" if os.name == "nt" else "unix_args.txt"
    launcher = Path("libraries/net/minecraftforge/forge") / args.forge / platform
    if not (args.server / launcher).is_file():
        raise SystemExit(f"Missing installed Forge launcher: {args.server / launcher}")
    check_fixture(args.fixture, "orchard.CropExtension")
    check_fixture(args.probe, "orchardprobe.CompetingProvider")
    pack_format = 10 if args.forge.startswith("1.19.2-") else 15
    with ZipFile(args.example) as pack:
        if json.loads(pack.read("pack.mcmeta"))["pack"]["pack_format"] != pack_format:
            raise SystemExit(f"Wrong data pack version in {args.example}")
    args.output.mkdir(parents=True, exist_ok=True)
    root = Path(tempfile.mkdtemp(prefix="server-", dir=args.output))
    print(f"Crop integration evidence: {root}", flush=True)
    (root / "libraries").symlink_to((args.server / "libraries").resolve(), target_is_directory=True)
    shutil.copyfile(args.eula, root / "eula.txt")
    mods = root / "mods"
    mods.mkdir()
    # The packaged example has its own world, with only the passive test driver.
    zip_folder = root / "pack-world/datapacks"
    zip_folder.mkdir(parents=True)
    shutil.copyfile(args.example, zip_folder / args.example.name)
    checksums = {artifact.name: digest(artifact)
                 for artifact in (args.jar, args.fixture, args.probe, args.example)}
    (root / "sha256.json").write_text(json.dumps(checksums, indent=2), encoding="utf-8")
    for artifact in (args.jar, args.probe):
        shutil.copy2(artifact, mods)
    pack = root / "world/datapacks/mhera-crop-test"
    pack.mkdir(parents=True)
    shutil.copytree(args.data, pack / "data")
    metadata = {"pack": {"pack_format": pack_format, "description": "Orchard integration data"}}
    (pack / "pack.mcmeta").write_text(json.dumps(metadata), encoding="utf-8")
    pids = set()
    for phase in ("pack", "write", "read", "missing-provider", "restored-provider", "missing", "recovered"):
        world = "pack-world" if phase == "pack" else "world"
        (root / "server.properties").write_text(
            f"server-ip=127.0.0.1\nserver-port=0\nonline-mode=false\nlevel-name={world}\n"
            "level-seed=20261120\nallow-nether=false\nspawn-protection=0\n"
            "generate-structures=false\nview-distance=2\nsimulation-distance=2\n"
            "level-type=minecraft\\:flat\n"
            'generator-settings={"layers":[{"block":"minecraft:bedrock","height":1},'
            '{"block":"minecraft:dirt","height":2},{"block":"minecraft:grass_block","height":1}],'
            '"biome":"minecraft:plains"}\n', encoding="utf-8")
        if phase == "write":
            shutil.copy2(args.fixture, mods)
        if phase == "read":
            # Simulate a pre-profile world in this throwaway copy only.
            config = root / "world/serverconfig/mhera-server.toml"
            previous, count = re.subn(r"(?ms)^\[crops\].*?(?=^\[|\Z)", "",
                                      config.read_text(encoding="utf-8"))
            if count != 1 or "defaultProfile" in previous:
                raise SystemExit("Cannot prepare the legacy configuration case")
            config.write_text(previous, encoding="utf-8")
        if phase == "missing-provider":
            (mods / args.fixture.name).rename(root / args.fixture.name)
        if phase == "restored-provider":
            (root / args.fixture.name).rename(mods / args.fixture.name)
        if phase == "missing":
            pack.rename(root / "paused-pack")
        if phase == "recovered":
            (root / "paused-pack").rename(pack)
        required = {args.jar.name, args.probe.name}
        if phase not in ("pack", "missing-provider"):
            required.add(args.fixture.name)
        if {path.name for path in mods.glob("*.jar")} != required:
            raise SystemExit(f"Wrong mods installed for {phase}")
        log = root / (phase + ".log")
        with log.open("wb") as output:
            run = subprocess.run([str(args.java), "-XX:ActiveProcessorCount=3", "-Xmx1600M",
                                  "-Dmhera.crop.phase=" + phase, "@" + str(launcher), "nogui"],
                                 cwd=root, stdout=output, stderr=subprocess.STDOUT, timeout=240)
        if run.returncode != 0 or not (root / world / "level.dat").is_file():
            raise SystemExit(f"{phase} failed to run, see {log}")
        pid = check_report(root, phase, args, pids)
        for name in required:
            if digest(mods / name) != checksums[name]:
                raise SystemExit(f"Installed artifact changed: {name}")
        if digest(zip_folder / args.example.name) != checksums[args.example.name]:
            raise SystemExit("Example data pack changed")
        print(f"{phase} passed in process {pid}", flush=True)


if __name__ == "__main__":
    main()
