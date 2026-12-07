#!/usr/bin/env python3
"""Boot a Forge dedicated server (dev or installed) and verify Machinera loads and ticks cleanly."""

from __future__ import annotations

import argparse
import os
import shutil
import subprocess
import sys
import tempfile
import threading
import time
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]

REQUIRED_MARKERS = (
    "Machinera (mhera) platform initialized",
    "Machinera server session started",
    "Machinera first server tick",
    "Done (",
)

FORBIDDEN_PATTERNS = (
    "Parsing error loading recipe mhera:",
    "Couldn't parse data file mhera:",
    "Couldn't load advancement mhera:",
    "Couldn't load loot table mhera:",
    "Skipping invalid chemical reaction recipe",
    "Failed to load datapacks",
    "Encountered an unexpected exception",
    "This crash report has been saved to",
    "MixinApplyError",
)


def parse_args(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--target",
        default="1.20.1",
        choices=("1.19.2", "1.20.1"),
        help="Forge Minecraft target version",
    )
    parser.add_argument(
        "--timeout",
        type=int,
        default=180,
        help="Maximum seconds to wait for server startup and clean shutdown",
    )
    parser.add_argument("--packaged-server", type=Path, default=None)
    parser.add_argument("--forge-version", default="1.20.1-47.4.28")
    parser.add_argument("--java", type=Path, default=None)
    parser.add_argument("--output", type=Path, default=None)
    parser.add_argument("--mods", type=Path, nargs="*", default=[])
    return parser.parse_args(argv)


def prepare_server_dir(run_dir: Path) -> None:
    (run_dir / "eula.txt").write_text("eula=true\n", encoding="utf-8")
    (run_dir / "server.properties").write_text(
        "server-ip=127.0.0.1\n"
        "server-port=0\n"
        "online-mode=false\n"
        "level-name=world\n"
        "level-seed=20261120\n"
        "spawn-protection=0\n"
        "view-distance=2\n"
        "simulation-distance=2\n"
        "generate-structures=false\n"
        "level-type=minecraft\\:flat\n"
        'generator-settings={"layers":[{"block":"minecraft:bedrock","height":1},'
        '{"block":"minecraft:dirt","height":2},{"block":"minecraft:grass_block","height":1}],'
        '"biome":"minecraft:plains"}\n'
        "max-tick-time=-1\n",
        encoding="utf-8",
    )


def main(argv: list[str]) -> int:
    args = parse_args(argv)
    if args.packaged_server is not None:
        launcher = Path(f"libraries/net/minecraftforge/forge/{args.forge_version}/unix_args.txt")
        if not (args.packaged_server / launcher).is_file():
            raise SystemExit(f"Missing Forge launcher at {args.packaged_server / launcher}")
        out_root = args.output or (REPO_ROOT / "src" / "forge" / args.target / "build" / "run" / "packaged-smoke")
        out_root.mkdir(parents=True, exist_ok=True)
        run_dir = Path(tempfile.mkdtemp(prefix="run-", dir=out_root))
        (run_dir / "libraries").symlink_to((args.packaged_server / "libraries").resolve(), target_is_directory=True)
        mods_dir = run_dir / "mods"
        mods_dir.mkdir()
        for jar in args.mods:
            shutil.copy2(jar, mods_dir / jar.name)
        prepare_server_dir(run_dir)
        cmd = [str(args.java or "java"), "-Xmx2G", f"@{launcher}", "nogui"]
        cwd = run_dir
        log_path = run_dir / "run.log"
    else:
        run_dir = REPO_ROOT / "src" / "forge" / args.target / "build" / "run" / "server-smoke"
        if run_dir.exists():
            shutil.rmtree(run_dir)
        run_dir.mkdir(parents=True, exist_ok=True)
        prepare_server_dir(run_dir)
        gradlew = str(REPO_ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew"))
        cmd = [
            gradlew,
            f":forge:{args.target}:runServer",
            f"-PqaDir={run_dir.relative_to(REPO_ROOT / 'src' / 'forge' / args.target)}",
            "--console=plain",
        ]
        cwd = REPO_ROOT
        log_path = run_dir / "smoke-console.log"

    seen: set[str] = set()
    forbidden_hits: list[str] = []
    stop_sent = False
    stopped_marker = False
    start = time.monotonic()

    proc = subprocess.Popen(
        cmd,
        cwd=cwd,
        stdin=subprocess.PIPE,
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        text=True,
        encoding="utf-8",
        errors="replace",
        bufsize=1,
    )

    def watchdog() -> None:
        while proc.poll() is None:
            if time.monotonic() - start > args.timeout:
                print(f"[smoke] Timed out after {args.timeout}s, terminating...", file=sys.stderr)
                proc.terminate()
                time.sleep(5)
                if proc.poll() is None:
                    proc.kill()
                return
            time.sleep(1)

    threading.Thread(target=watchdog, daemon=True).start()

    assert proc.stdout is not None
    with log_path.open("w", encoding="utf-8") as log_file:
        for line in proc.stdout:
            log_file.write(line)
            for marker in REQUIRED_MARKERS:
                if marker in line and marker not in seen:
                    seen.add(marker)
                    print(f"[smoke] Observed: {marker}", flush=True)
            if "Machinera server session stopped" in line:
                stopped_marker = True
                print("[smoke] Observed: Machinera server session stopped", flush=True)
            for bad in FORBIDDEN_PATTERNS:
                if bad in line:
                    forbidden_hits.append(line.strip())
                    print(f"[smoke] ERROR line: {line.strip()}", file=sys.stderr, flush=True)
            if not stop_sent and all(m in seen for m in REQUIRED_MARKERS):
                stop_sent = True
                print("[smoke] All startup markers observed; sending stop...", flush=True)
                if proc.stdin is not None:
                    try:
                        proc.stdin.write("stop\n")
                        proc.stdin.flush()
                        proc.stdin.close()
                    except OSError:
                        pass

    exit_code = proc.wait()
    missing = [m for m in REQUIRED_MARKERS if m not in seen]

    if missing or forbidden_hits or not stopped_marker or exit_code != 0:
        print(
            f"[smoke] FAILED (exit={exit_code}, missing={missing}, stopped={stopped_marker}, errors={len(forbidden_hits)})",
            file=sys.stderr,
        )
        print(f"[smoke] Full log: {log_path}", file=sys.stderr)
        for hit in forbidden_hits[:20]:
            print(f"  ERR: {hit}", file=sys.stderr)
        return 1

    print(f"[smoke] PASSED Forge {args.target} dedicated server smoke in {time.monotonic() - start:.1f}s!")
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
