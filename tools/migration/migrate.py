#!/usr/bin/env python3
"""Migrate a stopped 3.9.9 world to a new, independently verified 4.0.0 copy."""

import argparse
import fcntl
import json
import os
from pathlib import Path
import re
import shutil
import sys
import tempfile
import zipfile
from collections import Counter
from contextlib import contextmanager

from data_files import edit_data, edit_pack
from nbt_io import COMPOUND, LIST, decode, edit_nbt, edit_region, field, payload, unpack
from records import ERA, Records, child, digest, lists, required

TARGETS = {
    "1.19.2": ("forge", "43.5.0", 3120),
    "1.20.1": ("forge", "47.4.28", 3465),
    "1.21.1": ("neoforge", "21.1.265", 3955),
    "26.1.2": ("neoforge", "26.1.2.128", 4790),
    "26.2": ("neoforge", "26.2.0.95", 4903),
}
VERSION = "4.0.0"


def source_metadata(source):
    level = source / "level.dat"
    _, root = decode(unpack(level.read_bytes(), 1))
    fml = child(root.value, "fml")
    mods = {}
    for entry in lists(fml, "LoadingModList"):
        name, version = field(entry, "ModId"), field(entry, "ModVersion")
        required(name and name not in mods and isinstance(version, str), level, "invalid FML mod list")
        mods[name] = version
    mc = mods.get("minecraft")
    required(mc in TARGETS, level, "unrecognized Minecraft version or missing FML mod list")
    loader, expected, data_version = TARGETS[mc]
    required(mods.get(loader) == expected and not ({"neoforge", "forge"} - {loader}) & mods.keys(),
             level, "unexpected loader or loader version")
    game = child(root.value, "Data")
    required(field(game, "DataVersion") == data_version and field(child(game, "Version"), "Name") == mc,
             level, "world and FML versions disagree")
    era = ERA & mods.keys()
    required(era and all(mods[k] == "3.9.9" for k in era), level, "requires only 3.9.9 Era mods")
    required("cpera" not in era or mc == "26.1.2", level, "invalid Computera platform")
    required("mhera" in era or not era.intersection({"avera", "ecera", "cvera", "trera"}),
             level, "required Machinera dependency is absent")
    return mc, loader, mods


def read_jars(folder, mc, loader, mods, version):
    required(folder.is_dir(), folder, "missing installed mod directory")
    expected = ERA.intersection(mods)
    artifacts, found, other, declared = {}, set(), [], set()
    for jar in sorted(folder.glob("*.jar")):
        required(jar.is_file() and not jar.is_symlink(), jar, "invalid JAR")
        checksum = digest(jar.read_bytes())
        artifacts[jar.name] = checksum
        with zipfile.ZipFile(jar) as archive:
            metadata = "META-INF/" + ("mods.toml" if loader == "forge" else "neoforge.mods.toml")
            body = archive.read(metadata).decode("utf-8") if metadata in archive.namelist() else ""
        entry = re.split(r"\[\[dependencies\.", body, maxsplit=1)[0]
        names = re.findall(r'(?m)^\s*modId\s*=\s*"([^"]+)"', entry)
        declared.update(names)
        era = ERA.intersection(names)
        if not era:
            other.append(checksum)
            continue
        name = next(iter(era))
        required(era == {name} and name not in found, jar, "duplicate or bundled Era mod")
        actual = re.search(r'(?m)^\s*version\s*=\s*"([^"]+)"', entry)
        required(actual and actual.group(1) == version, jar, "wrong Era version")
        # The same target may express a Minecraft constraint as [x] or [x,y).
        required(re.search(r'modId\s*=\s*"minecraft"(?:(?!\[\[).)*?versionRange\s*=\s*"\['
                           + re.escape(mc) + r'(?=\]|,)', body, re.S), jar, "different Minecraft target")
        found.add(name)
    required(found == expected, folder, "Era JAR mismatch " + str(sorted(found ^ expected)))
    missing = set(mods) - declared - {"minecraft", loader}
    required(not missing, folder, "missing or unverifiable installed mods " + str(sorted(missing)))
    return artifacts, sorted(other)


@contextmanager
def read_lock(world):
    lock = world / "session.lock"
    if not lock.exists():
        yield
        return
    required(not lock.is_symlink() and lock.is_file(), lock, "invalid session lock")
    with lock.open("rb") as fp:
        try:
            fcntl.lockf(fp, fcntl.LOCK_SH | fcntl.LOCK_NB)
        except OSError as ex:
            raise ValueError(f"{world}: world is in use") from ex
        yield fp


def atomic(path, data, *, staging=None):
    path.parent.mkdir(exist_ok=True, parents=True)
    # Stage outside world/ and config/. A crash may leave a temporary file in
    # the audit root, but it cannot enter a resumed world or shadow a world file.
    with tempfile.NamedTemporaryFile(dir=staging or path.parent, prefix=".era-stage-", delete=False) as fp:
        temp = Path(fp.name)
        fp.write(data)
        fp.flush()
        os.fsync(fp.fileno())
    required(digest(temp.read_bytes()) == digest(data), path, "temporary output failed verification")
    os.replace(temp, path)


def json_data(value):
    return (json.dumps(value, ensure_ascii=True, sort_keys=True, indent=2, allow_nan=False) + "\n").encode()


def era_config(folder):
    files = {}
    if not folder or not folder.exists():
        return files
    required(folder.is_dir() and not folder.is_symlink(), folder, "invalid config directory")
    for path in folder.iterdir():
        if path.name not in ERA and path.name.split("-")[0] not in ERA:
            continue
        required(not path.is_symlink(), path, "symbolic links in mod config")
        if path.is_dir():
            files.update({path.name + "/" + key: value for key, value in inventory(path).items()})
        elif path.is_file():
            files[path.name] = digest(path.read_bytes())
    return files


def inventory(folder, *, held_lock=None):
    files = {}
    for base, dirs, names in os.walk(folder, onerror=lambda error: (_ for _ in ()).throw(error)):
        for name in sorted(dirs + names):
            path = Path(base) / name
            required(not path.is_symlink(), path, "symbolic links are not supported")
            if path.is_dir():
                continue
            required(path.is_file(), path, "unsupported source entry")
            key = path.relative_to(folder).as_posix()
            if key == "session.lock" and held_lock is not None:
                # On POSIX, closing *any* descriptor for this inode drops all
                # process-level record locks, including the world's shared lock.
                required(os.path.samestat(path.stat(), os.fstat(held_lock.fileno())), path,
                         "world lock replaced during migration")
                held_lock.seek(0)
                files[key] = digest(held_lock.read())
            else:
                files[key] = digest(path.read_bytes())
    return files


def preserved(root):
    """Independent digest of balances, shipment identities, item counts and paid work."""
    facts = []
    def visit(tag, where):
        if tag.kind == COMPOUND:
            obj = tag.value
            for key, value in obj.items():
                path = where + "/" + key
                if key.lower() in {
                    "balance", "balanceuc", "balance_uc", "uc", "money", "price", "treasury", "accounts",
                    "accountid", "orderid", "shipmentid", "trackingid", "origin", "destination", "eta",
                    "departure", "arrival", "paid", "ticks", "progress", "mhera_progress", "ordersettled",
                    "count", "amount", "amount0", "amount1", "grade", "batches", "priority", "trade_owner",
                    "redstone", "slot", "trades", "transfer_cooldown", "peer", "targetpos", "fuel", "mode_id"
                } and value.kind not in (COMPOUND, LIST):
                    facts.append((path, value.kind, digest(payload(value))))
                visit(value, path)
        elif tag.kind == LIST and tag.element in (COMPOUND, LIST):
            for i, value in enumerate(tag.value):
                visit(value, f"{where}[{i}]")
    from nbt_io import Tag
    visit(Tag(COMPOUND, root), "")
    return digest(json_data(sorted(facts))), len(facts)


def transform(path, data, reader, extra):
    def visit(root, location):
        before = preserved(root)
        reader.visit(root, location)
        required(before == preserved(root), location, "non-energy ledger changed")
        if before[1]:
            reader.record(location, "preserved", fields=before[1], sha256=before[0])

    where = path.as_posix()
    if path.suffix == ".mca":
        return edit_region(data, path, where, visit, extra)
    if where == "EnderStorage/lock.dat":
        # Empty before initialization, then a byte selecting data1.dat or data2.dat.
        required(data in (b"", b"\x00", b"\x01"), where, "invalid EnderStorage save selector")
        return data
    if path.suffix in {".dat", ".dat_old", ".nbt"}:
        codec = 1 if data.startswith(b"\x1f\x8b") else 3
        return edit_nbt(data, codec, where, visit)
    if path.suffix == ".zip" and "datapacks" in path.parts:
        return edit_pack(data, where, reader)
    if path.suffix in {".json", ".toml"}:
        return edit_data(data, where, reader)
    if path.suffix in {".mcr", ".linear", ".ldb", ".sqlite", ".db"}:
        raise ValueError(f"{where}: unsupported storage backend")
    if any(marker in data for marker in (b"mhera_energy", b"mhera:eu", b"treraTerminalEu",
                                        b"_energy_adapter", b"mnera_energy_eu", b"ecera:eu")):
        raise ValueError(f"{where}: opaque data contains legacy records")
    return data


def verify_directory(world, hashes):
    actual = inventory(world)
    expected = {k: v["sha256"] for k, v in hashes.items() if k != "session.lock"}
    required(actual == expected, world, "checkpoint mismatch, use a new output directory")


def migrate(source, output, old_mods, target_mods, *, config=None, interrupt_after=None):
    source, output = source.resolve(), output.resolve()
    required(source.is_dir() and source != output and source not in output.parents and output not in source.parents,
             output, "source and destination must be separate")
    config = config or old_mods.parent / "config"
    for installed in (old_mods, target_mods, config):
        required(installed.resolve() != output and installed.resolve() not in output.parents and
                 output not in installed.resolve().parents, output, "output overlaps a mod directory")
    output.mkdir(exist_ok=True, parents=True)
    checkpoint = output / "manifest.json"
    temporary = output / "world.incomplete"
    final = output / "world"
    report_path = output / "report.json"
    for path in output.rglob("*"):
        required(not path.is_symlink(), path, "output cannot contain symbolic links")
    if not checkpoint.is_file():
        required(not any(output.iterdir()), output, "output is not empty")
    with read_lock(source) as held_lock:
        mc, loader, mods = source_metadata(source)
        old, old_other = read_jars(old_mods, mc, loader, mods, "3.9.9")
        new, new_other = read_jars(target_mods, mc, loader, mods, VERSION)
        required(old_other == new_other, target_mods, "non-Era JAR set changed")
        originals = inventory(source, held_lock=held_lock)
        settings = era_config(config)
        byte_count = sum((source / k).stat().st_size for k in originals) + sum(
            (config / k).stat().st_size for k in settings)
        identity = dict(source=str(source), target_version=VERSION, minecraft=mc, loader=loader,
                        integer_fe_rounding="half_up",
                        mods=mods, source_jars=old, target_jars=new, source_hashes=originals,
                        config_source=str(config.resolve()), config_hashes=settings)
        if checkpoint.exists():
            manifest = json.loads(checkpoint.read_bytes())
            required(manifest["identity"].get("integer_fe_rounding") == "half_up", checkpoint,
                     "old rounding policy, use a new output directory")
            required(manifest["identity"] == identity, checkpoint, "input or installed JARs changed")
        else:
            required(shutil.disk_usage(output).free > byte_count * 2, output, "insufficient free space")
            manifest = dict(identity=identity, status="incomplete", files={})
            atomic(checkpoint, json_data(manifest))
        done = manifest["files"]
        expected = set(originals) - {"session.lock"}
        required(set(done) <= expected, checkpoint, "unknown checkpoint file")
        required(manifest["status"] in {"incomplete", "needs_review", "verified_before_rename", "offline_verified"},
                 checkpoint, "unknown checkpoint status")
        if manifest["status"] != "incomplete":
            required(set(done) == expected, checkpoint, "missing checkpoint file")
        if manifest["status"] == "offline_verified":
            verify_directory(final, done)
            for key, item in done.items():
                ledger = output / "records" / (digest(key.encode()) + ".json")
                required(digest(ledger.read_bytes()) == item["ledger_sha256"], ledger, "ledger changed")
            if settings:
                required(inventory(output / "config") == manifest["config_output"], output, "config changed")
            required(digest(report_path.read_bytes()) == manifest["report_sha256"], report_path, "report changed")
            return json.loads(report_path.read_bytes())
        if final.exists():
            required(manifest["status"] == "verified_before_rename" and not temporary.exists(),
                     final, "existing world cannot be overwritten")
            temporary = final
        temporary.mkdir(exist_ok=True)
        reader = Records(loader, mods)
        records = output / "records"
        records.mkdir(exist_ok=True)
        notices = set()
        counters = Counter()
        refunds = 0

        def record_name(key):
            return records / (digest(key.encode()) + ".json")

        def include(entry):
            nonlocal refunds
            notices.update(entry["issues"])
            for r in entry["rows"]:
                counters[r["kind"]] += 1
                if r["kind"] == "adapter":
                    refunds += r["refund_fe"]

        def process(key, callback=None):
            path = Path(key)
            dest = temporary / path
            if key in done:
                item = done[key]
                required(dest.is_file() and digest(dest.read_bytes()) == item["sha256"], dest, "checkpoint file changed")
                ledger = record_name(key).read_bytes()
                required(digest(ledger) == item["ledger_sha256"], dest, "checkpoint ledger changed")
                include(json.loads(ledger))
                return
            source_bytes = (source / path).read_bytes()
            required(digest(source_bytes) == originals[key], path, "source changed during migration")
            reader.rows = []
            reader.failed = []
            external_chunks = []

            def external(p, codec, label, visit):
                k = p.as_posix()
                required(k in originals, label, "missing external chunk")
                data = (source / p).read_bytes()
                required(digest(data) == originals[k], label, "external chunk changed")
                external_chunks.append((k, edit_nbt(data, codec, label, visit)))

            try:
                converted = callback if callback is not None else transform(path, source_bytes, reader, external)
            except Exception as error:
                raise ValueError(f"{key}: {error}") from error
            changed = digest(converted)
            pending = {"path": key, "sha256": changed}
            if dest.exists():
                required(manifest.get("pending") == pending and digest(dest.read_bytes()) == changed,
                         dest, "unrecognized destination, use a new output")
            entry = dict(source=key, old_sha256=originals[key], target_sha256=changed,
                         rows=reader.rows, issues=reader.failed, external=[k for k, _ in external_chunks])
            ledger = json_data(entry)
            # Checkpoint external records before the owning region. If interrupted, recompute the
            # region and verify written external files instead of modifying them a second time.
            for k, body in external_chunks:
                process(k, body)
            manifest["pending"] = pending
            atomic(checkpoint, json_data(manifest))
            atomic(dest, converted, staging=output)
            atomic(record_name(key), ledger)
            done[key] = dict(sha256=changed, ledger_sha256=digest(ledger))
            manifest.pop("pending")
            atomic(checkpoint, json_data(manifest))
            include(entry)
            if interrupt_after and len(done) == interrupt_after:
                raise InterruptedError("simulated interruption at a file boundary")

        converted_config = {}
        config_records = []

        def original_config(key):
            data = (config / key).read_bytes()
            required(digest(data) == settings[key], key, "source config changed")
            return data

        snapshot = "ecera-common.toml.last-fe.bak"
        backups = ([(True, original_config(snapshot))] if snapshot in settings else
                   ((False, original_config(k)) for k in settings
                    if re.fullmatch(r"ecera-common\.toml\.pre-4-[^/]+\.bak", k)))
        for key in sorted(settings):
            original = original_config(key)
            reader.rows = []
            converted = edit_data(original, "config/" + key, reader,
                                  ecolera_backups=backups if key == "ecera-common.toml" else ())
            config_records.extend(reader.rows)
            converted_config[key] = digest(converted)
            dest = output / "config" / key
            if dest.exists():
                required(dest.is_file() and digest(dest.read_bytes()) == converted_config[key], dest,
                         "config checkpoint changed")
            else:
                atomic(dest, converted, staging=output)
        if settings:
            required(inventory(output / "config") == converted_config, output, "unexpected config file")
        manifest["config_output"] = converted_config
        manifest["config_records"] = config_records
        for k in sorted(originals):
            if k != "session.lock" and not k.endswith(".mcc"):
                process(k)
        referenced = {p for k in done for p in json.loads(record_name(k).read_bytes())["external"]}
        required(referenced == {k for k in originals if k.endswith(".mcc")}, source, "orphan external chunk")
        for k in referenced:
            if k in done:
                item = done[k]
                required(digest((temporary / k).read_bytes()) == item["sha256"] and
                         digest(record_name(k).read_bytes()) == item["ledger_sha256"], k, "changed external chunk")
        required(set(done) == expected, checkpoint, "incomplete file ledger")
        verify_directory(temporary, done)
        required(inventory(source, held_lock=held_lock) == originals and era_config(config) == settings, source,
                 "original directory was modified")
        required(read_jars(old_mods, mc, loader, mods, "3.9.9")[0] == old and
                 read_jars(target_mods, mc, loader, mods, VERSION)[0] == new, output, "mod JAR changed")
        report = dict(minecraft=mc, loader=loader, source_version="3.9.9", target_version=VERSION,
                      source_unchanged=True, files=len(done), config_files=len(converted_config),
                      records=dict(counters), refund_fe=refunds,
                      status="needs_review" if notices else "offline_verified", issues=sorted(notices),
                      notes=["Legacy color 0 remains an undyed wildcard, including indistinguishable old black cables.",
                             "IV adapters become fourth-tier splitters with a limit of 8192 FE/t per branch.",
                             "This is an offline audit. Load and restart a disposable clone before adoption."])
        report_bytes = json_data(report)
        atomic(report_path, report_bytes)
        manifest["report_sha256"] = digest(report_bytes)
        if notices:
            manifest["status"] = "needs_review"
            atomic(checkpoint, json_data(manifest))
            return report
        manifest["status"] = "verified_before_rename"
        atomic(checkpoint, json_data(manifest))
        if temporary != final:
            required(not final.exists(), final, "refusing to replace existing world")
            temporary.rename(final)
        manifest["status"] = "offline_verified"
        atomic(checkpoint, json_data(manifest))
        return report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path, help="stopped source world directory")
    parser.add_argument("output", type=Path, help="new audit directory or matching checkpoint")
    parser.add_argument("--config", type=Path, help="Era configuration directory, defaults to config next to source mods")
    parser.add_argument("--source-mods", type=Path, help="defaults to mods next to the source world")
    parser.add_argument("--target-mods", type=Path, required=True, help="same-platform candidate JAR directory")
    args = parser.parse_args()
    try:
        report = migrate(args.source, args.output, args.source_mods or args.source.parent / "mods", args.target_mods, config=args.config)
    except (OSError, ValueError, KeyError, TypeError, zipfile.BadZipFile) as error:
        print(f"Migration stopped: {error}", file=sys.stderr)
        return 1
    print(json_data(report).decode(), end="")
    return 0 if report["status"] == "offline_verified" else 2


if __name__ == "__main__":
    sys.exit(main())
