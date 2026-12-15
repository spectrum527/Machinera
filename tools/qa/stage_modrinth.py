"""Stage checksum-pinned optional APIs without requiring Modrinth Maven to be online."""

import argparse
import csv
import hashlib
import os
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory

LOCK = Path(__file__).resolve().parents[2] / "gradle" / "modrinth.tsv"
MAVEN = "https://api.modrinth.com/maven"


def read_pins(targets):
    with LOCK.open(encoding="utf-8", newline="") as stream:
        rows = list(csv.DictReader(stream, delimiter="\t"))
    missing = set(targets) - {row["minecraft"] for row in rows}
    if missing:
        raise ValueError(f"No Modrinth pins for {sorted(missing)}")
    return [row for row in rows if not targets or row["minecraft"] in targets]


def matches(path, expected):
    return path.is_file() and hashlib.sha256(path.read_bytes()).hexdigest() == expected


def download(url, path):
    subprocess.run(
        ["curl", "--fail", "--silent", "--show-error", "--location", "--proto", "=https",
         "--connect-timeout", "10", "--max-time", "60", "--retry", "2",
         "--user-agent", "Machinera/CI (github.com/spectrum527/Machinera)",
         "--output", str(path), url],
        check=True,
    )


def stage(pin, repo, cache):
    module, version, expected = pin["module"], pin["version"], pin["sha256"]
    filename = f"{module}-{version}.jar"
    relative = Path("maven/modrinth") / module / version / filename
    dest = repo / relative
    if matches(dest, expected):
        return
    dest.parent.mkdir(parents=True, exist_ok=True)
    with TemporaryDirectory(dir=dest.parent) as staging:
        part = Path(staging) / filename
        for cached in (cache / module / version).glob(f"*/{filename}"):
            if matches(cached, expected):
                part.write_bytes(cached.read_bytes())
                break
        else:
            for url in (pin["url"], f"{MAVEN}/{relative.as_posix()}"):
                try:
                    download(url, part)
                except subprocess.CalledProcessError:
                    continue
                if matches(part, expected):
                    break
                print(f"Rejected checksum mismatch for {url}", flush=True)
            else:
                raise RuntimeError(f"No verified download available for {filename}")
        if not matches(part, expected):
            raise RuntimeError(f"Checksum changed while staging {filename}")
        part.replace(dest)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("targets", nargs="*", help="Minecraft versions (default: all)")
    output = parser.add_mutually_exclusive_group(required=True)
    output.add_argument("--github", action="store_true", help="Export the repository to later job steps")
    output.add_argument("--output", type=Path, help="Local Maven repository directory")
    args = parser.parse_args()
    repo = (Path(os.environ["RUNNER_TEMP"]) / "era-modrinth" if args.github else args.output).resolve()
    home = Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle"))
    cache = home / "caches/modules-2/files-2.1/maven.modrinth"
    pins = read_pins(args.targets)
    with ThreadPoolExecutor(max_workers=4) as pool:
        list(pool.map(lambda pin: stage(pin, repo, cache), pins))
    print(f"Verified {len(pins)} optional APIs in {repo}")
    if args.github:
        with Path(os.environ["GITHUB_ENV"]).open("a", encoding="utf-8") as env:
            print(f"ERA_MODRINTH_MAVEN={repo.as_uri()}", file=env)


if __name__ == "__main__":
    main()
