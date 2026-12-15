"""Unit-aware data pack and server configuration edits, restricted to Era schemas."""

from fractions import Fraction
import io
import json
from pathlib import PurePosixPath
import re
import zipfile

from nbt_io import LIMIT
from records import ADAPTERS, ERA, required, rounded_fe, scaled

OBSOLETE = {"useLinearTransferModel", "roundEnetLoss", "enableEnetExplosions",
            "enableEnetCableMeltdown", "minerDischargeTier", "massFabricatorTier",
            "matterFabricatorTier", "logGridUpdateIssues", "logEnetApiAccesses",
            "logEnetApiAccessTraces", "logGridUpdatesVerbose", "logGridCalculationIssues"}
ECERA = {prefix + suffix: prefix + suffix for prefix in ("advanced", "hybrid", "ultimate", "quantum")
         for suffix in ("SolarGenDay", "SolarGenNight", "SolarStorage", "HelmetGenDay", "HelmetGenNight")}
ECERA.update({gas + "EnergyPerBucket": gas + "EnergyPerBucket" for gas in ("waterGas", "naturalGas", "biogas")})
ECERA.update({gas + "OutputEuPerTick": gas + "OutputFePerTick" for gas in ("waterGas", "naturalGas", "biogas")})
ECERA.update({"waterGasSolarEuPerTick": "waterGasSolarFePerTick",
              "quantumGeneratorDefaultProduction": "quantumGeneratorDefaultProduction"})
ECERA_EU = {k for k, v in ECERA.items() if k != v} | {"quantumGeneratorDefaultTier"}
ECERA_FE = {v for k, v in ECERA.items() if k != v}
SETTING = re.compile(r"^(\s*)([\w.-]+)\s*=\s*(.*?)(\s*(?:#.*)?\r?\n?)$")
TRERA = {}
for name in ("chunkLoaderStandbyEuPerTick", "commBaseStandbyEuPerTick", "terminalDispatchCostEu",
             "defaultBoatOneWayEu", "droneBand1Eu", "droneBand2Eu", "droneBand3Eu",
             "energyStorageBonusEu", "standbyDrainEuPerTick", "euEquivalent"):
    snake = re.sub(r"(?<!^)(?=[A-Z])", "_", name).lower()
    TRERA[name] = name.replace("Eu", "Fe").replace("euEquivalent", "feEquivalent")
    TRERA[snake] = snake.replace("eu", "fe")
COSTS = {"eu_per_tick": "fe_per_tick", "energy_per_tick": "fe_per_tick",
         "eu_per_tick_per_copy": "fe_per_tick_per_copy", "eu_per_bucket": "fe_per_bucket",
         "eu_per_mb": "fe_per_mb", "eu_cost": "fe_cost", "eu_capacity": "fe_capacity",
         "energyEu": "fe_cost", **TRERA}


def integer_fe(value, where):
    return rounded_fe(scaled(value, where))


def unique(entries):
    result = {}
    for key, value in entries:
        if key in result:
            raise ValueError("duplicate JSON key " + key)
        result[key] = value
    return result


def ecolera_settings(source):
    section = ""
    entries = {}
    for line in source.splitlines():
        if line.strip().startswith("["):
            section = line.strip()
        match = SETTING.match(line)
        if match:
            entries[section, match[2]] = match[3]
    keys = {key for _, key in entries}
    return bool(keys & ECERA_EU), bool(keys & ECERA_FE), entries


def previous_ecolera_values(entries, backups):
    # Only unchanged names can carry an FE value through a 3.x config rewrite.
    kept = set()
    for is_fe, data in backups:
        eu, fe, prior = ecolera_settings(data.decode("utf-8"))
        if eu == fe or fe != is_fe:
            continue
        for field, text in entries.items():
            _, key = field
            if field in prior and ECERA.get(key) == key:
                value = json.loads(prior[field].replace("_", ""))
                amount = value if is_fe else integer_fe(value, key)
                if amount == json.loads(text.replace("_", "")):
                    kept.add(field)
    return kept


def edit_data(raw, location, report, *, ecolera_backups=()):
    path = PurePosixPath(location.split("!")[-1])
    if path.suffix == ".toml" and path.name.split("-")[0] in ERA:
        output = []
        source = raw.decode("utf-8")
        keep = set()
        has_fe = False
        if path.name == "ecera-common.toml":
            has_eu, has_fe, entries = ecolera_settings(source)
            if not has_eu:
                return raw
            if not has_fe:
                keep = previous_ecolera_values(entries, ecolera_backups)
        section = ""
        keys = set()
        for line in source.splitlines(keepends=True):
            if line.strip().startswith("["):
                section = line.strip()
            m = SETTING.match(line)
            if m:
                indent, key, text, tail = m.groups()
                old = key
                if path.name.startswith("mhera-") and (key in OBSOLETE or key == "euPerChunk"):
                    while output and output[-1].strip().startswith("#"):
                        output.pop()
                    if key in OBSOLETE:
                        report.record(location, "obsolete_setting", key=key)
                        continue
                    # 3.9.9 actually charged 8 EU for an active loader regardless of this dormant setting.
                    key = "chunkLoaderFePerTick"
                    line = f"{indent}{key} = 32{tail}"
                    report.record(location, "inactive_setting", key=old, old=text, new=key, value=32)
                settings = TRERA if path.name.startswith("trera-") else ECERA if path.name.startswith("ecera-") else {}
                if path.name.startswith("ecera-") and key == "quantumGeneratorDefaultTier":
                    report.record(location, "obsolete_setting", key=key)
                    continue
                if key in settings and not (settings[key] == key and (has_fe or (section, key) in keep)):
                    key = settings[key]
                    amount = integer_fe(json.loads(text.replace("_", "")), location + "/" + old)
                    line = f"{indent}{key} = {amount}{tail}"
                    report.record(location, "config", key=old, target=key, value=amount)
                required((section, key) not in keys, location, "duplicate setting " + key)
                keys.add((section, key))
            output.append(line)
        return "".join(output).encode()
    if path.suffix != ".json":
        return raw
    text = raw.decode("utf-8")
    if location == "config/wikiera/bookmarks.json":
        # The five former device IDs remain valid logical anchors for the
        # migration articles. They must not be changed into item references.
        book = json.loads(text, object_pairs_hook=unique)
        required(isinstance(book, dict) and isinstance(book.get("bookmarks"), list), location,
                 "unrecognized bookmark store")
        report.record(location, "bookmarks", count=len(book["bookmarks"]))
        return raw
    if not any(s in text for s in (*COSTS, *ADAPTERS, "energy_unit", "total_energy", "ATM_AUXILIARY_EU", '"energy"')):
        return raw
    source = json.loads(text, object_pairs_hook=unique)
    is_recipe = any(name in path.parts for name in (
        "cvera_profiles", "mhera_recipes", "avera_recipes", "ecera_recipes", "chemical_reaction",
        "molecular_transformer", "mint_recipes", "upgrades", "battery_fuels", "mana_fuels",
        "mnera", "trera", "avera", "ecera", "cvera", "mhera")) or any(
            part.startswith(("mhera_", "ecera_", "trera_", "mnera_", "avera_", "cvera_")) for part in path.parts)
    changed = False

    def walk(value, where, owned):
        nonlocal changed
        if isinstance(value, list):
            for i, element in enumerate(value):
                walk(element, f"{where}[{i}]", owned)
            return
        if not isinstance(value, dict):
            return
        kind = value.get("type", "")
        owned |= isinstance(kind, str) and kind.partition(":")[0] in ERA
        if kind == "machine_recipe":
            required(value.get("energy_unit", "EU") in ("EU", "FE", "KU", "HU"),
                     where, "unknown wiki energy unit")
            if "energy_unit" not in value:
                required("total_energy" not in value, where, "ambiguous legacy wiki total")
            if value.get("energy_unit") == "EU":
                rate = value.get("energy_per_tick", 0)
                ticks = value.get("duration_ticks", 0)
                total = value.get("total_energy", 0)
                for key in ("energy_per_tick", "total_energy"):
                    if key in value:
                        value[key] = integer_fe(value[key], where + "/" + key)
                if value.get("energy_per_tick") and ticks and total:
                    required(type(ticks) is int and Fraction(str(rate)) * ticks == Fraction(str(total)),
                             where, "inconsistent wiki energy")
                    value["total_energy"] = value["energy_per_tick"] * ticks
                value["energy_unit"] = "FE"
                report.record(where, "wiki_recipe", unit="FE")
                changed = True
            elif "energy_unit" not in value and "energy_per_tick" in value:
                required(type(value["energy_per_tick"]) is int and 0 <= value["energy_per_tick"] <= (1 << 31) - 1,
                         where, "ambiguous legacy wiki energy")
                value["energy_unit"] = "EU"
                changed = True
            rate, ticks, total = (value.get(key, 0) for key in ("energy_per_tick", "duration_ticks", "total_energy"))
            required(all(type(n) is int and 0 <= n < (1 << 63) for n in (rate, ticks, total))
                     and ticks < (1 << 31) and rate * ticks < (1 << 63),
                     where, "invalid wiki energy or time")
            required(not rate or not ticks or total in (0, rate * ticks), where, "inconsistent wiki energy")
        elif owned:
            keys = COSTS.copy()
            if any("molecular_transformer" in part for part in path.parts):
                keys["energy"] = "fe_cost"
            for old, new in keys.items():
                if old not in value:
                    continue
                required(new not in value, where, "mixed units for " + old)
                value[new] = integer_fe(value.pop(old), where + "/" + old)
                report.record(where, "recipe", key=old, target=new, value=value[new])
                changed = True
            if value.get("target") == "ATM_AUXILIARY_EU":
                value["target"] = "ATM_AUXILIARY_FE"
                value["value"] = integer_fe(value["value"], where + "/value")
                report.record(where, "atm_fuel", value=value["value"])
                changed = True
        for key, obj in list(value.items()):
            if key in ("item", "block", "id", "machine", "icon") and isinstance(obj, str) and obj in ADAPTERS:
                value[key] = ADAPTERS[obj][0]
                report.record(where, "reference", original=obj, target=value[key])
                changed = True
            elif isinstance(obj, (dict, list)):
                walk(obj, where + "/" + key, owned)

    walk(source, location, is_recipe)
    if changed:
        text = json.dumps(source, ensure_ascii=False, allow_nan=False, indent=2) + "\n"
    report.check_text(text, location)
    return text.encode("utf-8")


def edit_pack(data, where, report):
    result = io.BytesIO()
    changed = False
    with zipfile.ZipFile(io.BytesIO(data)) as src, zipfile.ZipFile(result, "w") as output:
        names = set()
        output.comment = src.comment
        for info in src.infolist():
            name = info.filename
            path = PurePosixPath(name)
            required(name not in names and not path.is_absolute() and ".." not in path.parts
                     and "\\" not in name and info.file_size <= LIMIT, where + "!" + name, "unsafe data pack entry")
            names.add(name)
            contents = src.read(info)
            rewrite = edit_data(contents, where + "!" + name, report)
            changed |= rewrite != contents
            output.writestr(info, rewrite)
    if not changed:
        return data
    with zipfile.ZipFile(io.BytesIO(result.getvalue())) as check:
        required(check.testzip() is None, where, "archive verification failed")
    return result.getvalue()
