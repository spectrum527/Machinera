#!/usr/bin/env python3
"""Sync built Machinera (mhera) 5-target JARs to local shared dependency directories.

Default target: ../Ecolera/.mhera-libs/ (preserving existing older version JARs).
Supports --targets dir1 [dir2 ...] and --version <ver>.
"""

from __future__ import annotations

import argparse
import re
import shutil
import sys
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent

ARTIFACTS = (
    ("forge-1.19.2", Path("src/forge/1.19.2/build/libs"), "mhera-forge-1.19.2-{version}.jar"),
    ("forge-1.20.1", Path("src/forge/1.20.1/build/libs"), "mhera-forge-1.20.1-{version}.jar"),
    ("neoforge-1.21.1", Path("src/neoforge/1.21.1/build/libs"), "mhera-neoforge-1.21.1-{version}.jar"),
    ("neoforge-26.1.2", Path("src/neoforge/26.1.2/build/libs"), "mhera-neoforge-26.1.2-{version}.jar"),
    ("neoforge-26.2", Path("src/neoforge/26.2/build/libs"), "mhera-neoforge-26.2-{version}.jar"),
)


def read_mod_version() -> str:
    props = (REPO_ROOT / "gradle.properties").read_text(encoding="utf-8")
    match = re.search(r"^mod_version\s*=\s*(\S+)\s*$", props, re.MULTILINE)
    if not match:
        raise RuntimeError("Could not find mod_version in gradle.properties")
    return match.group(1)


def parse_args(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--version",
        default=None,
        help="Override mod version (defaults to mod_version in gradle.properties)",
    )
    parser.add_argument(
        "--targets",
        nargs="+",
        default=[str((REPO_ROOT.parent / "Ecolera" / ".mhera-libs").resolve())],
        help="Destination directories to copy the 5-target JARs into",
    )
    parser.add_argument(
        "--dry-run",
        action="store_true",
        help="Print planned copy operations without writing files",
    )
    return parser.parse_args(argv)


def main(argv: list[str]) -> int:
    args = parse_args(argv)
    version = args.version or read_mod_version()

    sources: list[tuple[str, Path]] = []
    missing: list[Path] = []
    for label, rel_dir, pattern in ARTIFACTS:
        jar_path = REPO_ROOT / rel_dir / pattern.format(version=version)
        if not jar_path.is_file():
            missing.append(jar_path)
        else:
            sources.append((label, jar_path))

    if missing:
        print(f"Missing built Machinera {version} JAR(s):", file=sys.stderr)
        for path in missing:
            print(f"  - {path}", file=sys.stderr)
        print(
            "Run `./gradlew build :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar` before syncing.",
            file=sys.stderr,
        )
        return 1

    for raw_target in args.targets:
        target_dir = Path(raw_target).expanduser()
        if not target_dir.is_absolute():
            target_dir = (REPO_ROOT / target_dir).resolve()
        if not args.dry_run:
            target_dir.mkdir(parents=True, exist_ok=True)
        for label, src in sources:
            dst = target_dir / src.name
            if args.dry_run:
                print(f"[dry-run] {label}: {src} -> {dst}")
            else:
                shutil.copy2(src, dst)
                print(f"Copied {label}: {src.name} -> {dst} ({src.stat().st_size} bytes)")

    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
