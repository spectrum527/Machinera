"""Typed, owned-field migration for 3.9.9. Unknown units never become FE implicitly."""

import hashlib
import math
import struct
from fractions import Fraction

from nbt_io import BYTE, INT, LONG, FLOAT, DOUBLE, STRING, LIST, COMPOUND, LONGS, Tag, field, payload

ERA = {"mhera", "ecera", "avera", "trera", "mnera", "cvera", "cpera", "wikiera"}
ADAPTERS = {
    "mhera:" + old + "_energy_adapter": ("mhera:" + target + "_transformer", 1024 << (2 * i), cap)
    for i, (old, target, cap) in enumerate((
        ("lv", "lv", 2560), ("mv", "mv", 10240), ("hv", "hv", 40960),
        ("ev", "ev", 163840), ("iv", "ev", 163840)))
}
STORAGE = {
    "mhera:batbox": 160000, "mhera:cesu": 1200000, "mhera:mfe": 16000000,
    "mhera:mfsu": 160000000, "mhera:re_battery": 40000, "mhera:electric_jetpack": 400000,
    "mhera:quantum_chestplate": 48000000,
    "mhera:advanced_re_battery": 400000, "mhera:energy_crystal": 4000000,
    "mhera:lapotron_crystal": 40000000, "mnera:comm_terminal": 80000,
    "trera:operation_terminal": 40000,
}
NUMERIC = (INT, LONG, FLOAT, DOUBLE)
MAX_LONG = (1 << 63) - 1
SETTINGS = {
    "avera": {
        "StoredEu": "fe", "avera_eu": "fe", "PendingEu": "pending_fe",
        "avera_pending_eu": "pending_fe", "PendingFuelMaxEu": "pending_max_fe_per_tick",
        "avera_pending_max_eu": "pending_max_fe_per_tick",
    },
    "ecera": {
        "Storage": "fe", "StoredEu": "fe", "eu": "fe", "ecera_eu": "fe",
        "PendingEu": "pending_fe", "ecera_pending_eu": "pending_fe",
        "TotalEu": "total_fe", "total_eu": "total_fe",
        "EnergyUsed": "energy_used_fe", "energy_used": "energy_used_fe",
        "EnergyIn": "energy_in_fe", "energy_in": "energy_in_fe",
        "Production": "production_fe", "production": "production_fe",
    },
    "mnera": {"StoredEu": "fe", "stored_eu": "fe", "FuelRem": "fuel_remaining_fe",
              "fuel_rem": "fuel_remaining_fe", "fuel_total": "fuel_total_fe"},
    "trera": {"StoredEu": "fe", "eu": "fe"},
    "mhera": {"stored_energy": "fe", "mhera_energy": "fe", "eu": "fe",
              "credit": "credit_fe", "offer_eu": "offer_fe", "mhera_amplifier": "mhera_amplifier"},
}
INT_FIELDS = {"production_fe", "fuel_remaining_fe",
              "fuel_total_fe", "offer_fe", "mhera_amplifier", "power"}
FIXED_ITEM_KEYS = {"mhera:eu", "mhera:mounted_jetpack", "mhera_mounted_jetpack",
                   "mhera_energy", "EceraEnergy", "ecera:eu", "mnera_energy_eu", "treraTerminalEu"}


def digest(data):
    return hashlib.sha256(data).hexdigest()


def required(condition, where, reason):
    if not condition:
        raise ValueError(f"{where}: {reason}")


def child(obj, key):
    return obj[key].compound() if key in obj else {}


def ensure(obj, key):
    return obj.setdefault(key, Tag(COMPOUND, {})).compound()


def lists(obj, name):
    return obj[name].compounds() if name in obj else []


def scaled(value, where):
    required(type(value) in (int, float) and math.isfinite(value) and value >= 0,
             where, "invalid energy value")
    amount = Fraction(value) * 4
    required(amount <= MAX_LONG, where, "FE exceeds signed long")
    return amount


def rounded_fe(amount):
    """Round the exact nonnegative FE amount once, with ties toward the next whole FE."""
    return math.floor(amount + Fraction(1, 2))


class Records:
    def __init__(self, platform, mods):
        self.platform = platform
        self.mods = mods
        self.forge = platform == "forge"
        self.rows = []
        self.seen = set()
        self.adapter_at = {}
        self.failed = []

    def record(self, where, category, **kwargs):
        self.rows.append(dict(location=where, kind=category, **kwargs))

    def convert(self, obj, where, keys, new, *, output=None, cap=None, kind=None, refund=False,
                rounding_limit=None):
        found = [key for key in keys if key in obj]
        if not found:
            return
        output = obj if output is None else output
        key = found[0]
        path = where + "/" + key
        old = obj[key]
        required(all(obj[k].kind in NUMERIC and obj[k].value == old.value for k in found),
                 path, "invalid numeric type or conflicting 3.9.9 aliases")
        amount = scaled(old.value, path)
        kind = kind or (INT if new in INT_FIELDS else LONG)
        if kind == DOUBLE:
            value = float(amount)
            required(Fraction(value) == amount, path, "inexact decimal conversion")
            residue = Fraction(0)
        else:
            value = rounded_fe(amount)
            if rounding_limit is not None:
                value = min(value, rounding_limit)
            residue = amount - value
        if kind == INT:
            required(value <= (1 << 31) - 1, path, "FE exceeds signed int")
        extra = 0
        if cap is not None and value > cap:
            required(refund, path, f"over capacity ({value} > {cap})")
            extra = value - cap
            value = cap
        if new in output and not (obj is output and new in found):
            required(output[new].kind == kind and output[new].value == value, path,
                     "conflicting 3.9.9 and 4.x values")
        if refund:
            required("refund_fe" not in output or output["refund_fe"] == Tag(LONG, extra),
                     path, "conflicting refund")
            if extra:
                output["refund_fe"] = Tag(LONG, extra)
            else:
                output.pop("refund_fe", None)
        for k in found:
            del obj[k]
        output[new] = Tag(kind, value)
        required(Fraction(value) + extra + residue == amount, path, "unreconciled FE conversion")
        self.record(path, "conversion", old_type=old.kind, old_unit="EU", old_value=old.value,
                    target=new, value=value, target_type=kind, refund_fe=extra,
                    remainder_fe=str(residue), input_sha256=digest(payload(old)),
                    output_sha256=digest(payload(output[new])))

    def remap_palette(self, root, location):
        self.adapter_at = {}
        if "sections" not in root or "xPos" not in root or "zPos" not in root:
            return
        for section in lists(root, "sections"):
            states = child(section, "block_states")
            palette = lists(states, "palette")
            old = {i: field(entry, "Name") for i, entry in enumerate(palette)
                   if field(entry, "Name") in ADAPTERS}
            if not old:
                continue
            where = f"{location}/section({field(section, 'Y')})"
            required("Y" in section and len(palette) <= 4096, where, "invalid section")
            bits = max(4, (len(palette) - 1).bit_length())
            per_word = 64 // bits
            if len(palette) > 1:
                required("data" in states and states["data"].kind == LONGS,
                         where, "palette indices missing")
                words = [word[0] for word in struct.iter_unpack(">Q", states["data"].value)]
                required(len(words) == (4096 + per_word - 1) // per_word, where, "palette size mismatch")
            for n in range(4096):
                entry = 0 if len(palette) == 1 else (
                    words[n // per_word] >> (bits * (n % per_word))) & ((1 << bits) - 1)
                required(entry < len(palette), where, "invalid palette index")
                if entry in old:
                    pos = (16 * field(root, "xPos") + n % 16,
                           16 * field(section, "Y") + n // 256,
                           16 * field(root, "zPos") + (n // 16) % 16)
                    required(pos not in self.adapter_at, where, "duplicate section position")
                    self.adapter_at[pos] = old[entry]
            # Multiple old states can map to one new state. Compact the palette and repack
            # the indices so duplicate block states cannot change index decoding on load.
            unique, indices, lookup = [], {}, {}
            for i, state in enumerate(palette):
                if i in old:
                    state["Name"] = Tag(STRING, ADAPTERS[old[i]][0])
                encoded = payload(Tag(COMPOUND, state))
                if encoded not in lookup:
                    lookup[encoded] = len(unique)
                    unique.append(Tag(COMPOUND, state))
                indices[i] = lookup[encoded]
            if len(unique) != len(palette):
                states["palette"] = Tag(LIST, unique, COMPOUND)
                if len(unique) == 1:
                    states.pop("data", None)
                else:
                    new_bits = max(4, (len(unique) - 1).bit_length())
                    width = 64 // new_bits
                    values = [0] * ((4096 + width - 1) // width)
                    for n in range(4096):
                        orig = (words[n // per_word] >> (bits * (n % per_word))) & ((1 << bits) - 1)
                        values[n // width] |= indices[orig] << (new_bits * (n % width))
                    states["data"] = Tag(LONGS, b"".join(struct.pack(">Q", v) for v in values))
            self.record(where, "palette", states=len(old), before=len(palette), after=len(unique))

    def adapter(self, data, old, where, count=1):
        target, legacy_cap, capacity = ADAPTERS[old]
        if "toEu" in data:
            original = data.pop("toEu").value
            required("mode" not in data or field(data, "mode") == original, where, "mode conflict")
        else:
            original = field(data, "mode", 0)
        required(original in (0, 1), where, "unknown adapter mode")
        data["mode"] = Tag(INT, 1 if original else 2)
        if "id" in data:
            required(data["id"].value in (old, "mhera:power_device"), where, "unexpected block entity type")
        data["id"] = Tag(STRING, "mhera:power_device")
        required(not ("fe" in data or "refund_fe" in data) or any(
            k in data for k in ("eu", "mhera_energy", "stored_energy")), where, "unknown adapter balance")
        self.convert(data, where, ("eu", "mhera_energy", "stored_energy"), "fe", cap=capacity, refund=True)
        balance = field(data, "fe", 0)
        refund = field(data, "refund_fe", 0)
        required(balance + refund <= legacy_cap, where, "adapter exceeds its 3.9.9 capacity")
        required(count == 1 or balance + refund == 0, where, "stack of charged adapters")
        self.record(where, "adapter", original=old, target=target, mode=field(data, "mode"),
                    count=count, fe=balance, refund_fe=refund)
        return target

    def machine(self, obj, id_, where):
        mod = id_.split(":")[0]
        if mod not in ERA:
            return
        required(mod in self.mods, where, "unlisted mod " + mod)
        if mod == "cpera" and "Energy" in obj:
            storage = child(obj, "Energy")
            val = field(storage, "energy")
            cap = 1000000 if id_ == "cpera:cabinet" else 100000
            required(type(val) is int and 0 <= val <= cap, where, "invalid native FE")
            self.record(where, "native_fe", id=id_, fe=val)
            return
        if mod == "mnera" and id_.split(":")[1] not in {"mint_machine", "atm_machine"}:
            return
        if mod == "trera" and id_.split(":")[1] not in {"smart_port", "cargo_station", "comm_base_station"}:
            return
        if mod in {"mnera", "trera"} and mod in obj and obj[mod].kind == COMPOUND:
            required(not any(k in obj for k in SETTINGS[mod]), where, "duplicate machine envelopes")
            obj = obj[mod].compound()
            where += "/" + mod
        mappings = SETTINGS.get(mod, {})
        input_limit = None
        if mod == "ecera" and "energy_in_fe" not in obj:
            # Valid paid and buffered fractions may otherwise round above the batch total.
            progress = {new: scaled(obj[old].value, where + "/" + old)
                        for old, new in mappings.items()
                        if old in obj and new in {"energy_used_fe", "energy_in_fe", "total_fe"}}
            if len(progress) == 3 and progress["energy_used_fe"] + progress["energy_in_fe"] <= progress["total_fe"]:
                input_limit = rounded_fe(progress["total_fe"]) - rounded_fe(progress["energy_used_fe"])
        for new in sorted(set(mappings.values())):
            aliases = [old for old, key in mappings.items() if key == new]
            self.convert(obj, where, aliases, new,
                         rounding_limit=input_limit if new == "energy_in_fe" else None)
        if mod == "mhera":
            if id_ == "mhera:power_device":
                for key in ("output", "water_fraction"):
                    self.convert(obj, where, (key,), key, kind=DOUBLE)
            for nested, key in (("machine", "eu"), ("generator", "stored_energy")):
                if nested in obj and obj[nested].kind == COMPOUND:
                    self.convert(child(obj, nested), where + "/" + nested, (key,), "fe")
        if mod == "ecera" and "total_fe" in obj:
            used, total, incoming = (field(obj, k, 0) for k in ("energy_used_fe", "total_fe", "energy_in_fe"))
            required(used <= total and incoming <= total - used, where, "unreconciled transformer progress")

    def kitchen(self, obj, where):
        if "machine" not in obj and "holding" in obj:
            return
        required(field(obj, "version") == 1 and "machine" in obj and "energy" in obj,
                 where, "unsupported Cultivera machine")
        self.convert(obj, where, ("energy",), "fe")
        self.convert(obj, where, ("draw",), "draw")
        self.convert(obj, where, ("reserve",), "reserve")
        if "signature" in obj:
            self.convert(child(obj, "signature"), where + "/signature", ("power",), "power")
        obj["version"] = Tag(INT, 2)
        self.record(where, "kitchen", machine=field(obj, "machine"), paid=field(obj, "paid", 0),
                    ticks=field(obj, "ticks", 0))

    def item(self, obj, id_, where):
        count = field(obj, "count", field(obj, "Count", 1))
        required(type(count) is int and count >= 0, where, "invalid item count")
        owner = id_.partition(":")[0]
        required(owner not in ERA or owner in self.mods, where, "unlisted item mod " + owner)
        key = "tag" if self.forge else "components"
        props = child(obj, key)
        custom = props if self.forge else child(props, "minecraft:custom_data")
        be = "BlockEntityTag" if self.forge else "minecraft:block_entity_data"
        if id_ in ADAPTERS:
            props = ensure(obj, key)
            body = ensure(props, be)
            old_key = "mhera_energy" if self.forge else "mhera:eu"
            if old_key in props:
                required(not any(k in body for k in ("eu", "mhera_energy", "stored_energy")),
                         where, "ambiguous balance in item and block entity")
                body["eu"] = props.pop(old_key)
            obj["id"] = Tag(STRING, self.adapter(body, id_, where, count))
        if id_.startswith("mhera:") and id_ not in ADAPTERS:
            source = "mhera_energy" if self.forge else "mhera:eu"
            dest = "mhera_fe" if self.forge else "mhera:fe"
            self.convert(props, where, (source,), dest, cap=STORAGE.get(id_))
        if id_.startswith("ecera:"):
            self.convert(props, where, ("EceraEnergy" if self.forge else "ecera:eu",),
                         "ecera_fe" if self.forge else "ecera:fe")
        if id_ == "trera:operation_terminal":
            self.convert(custom, where, ("treraTerminalEu",), "trera_fe" if self.forge else "trera:fe",
                         output=props, cap=40000)
        if id_ == "mnera:comm_terminal":
            self.convert(custom, where, ("mnera_energy_eu", "energy_eu"), "mnera_fe" if self.forge else "mnera:fe",
                         output=props, cap=80000)
        self.convert(props, where, ("mhera_mounted_jetpack" if self.forge else "mhera:mounted_jetpack",),
                     "mhera_mounted_jetpack_fe" if self.forge else "mhera:mounted_jetpack_fe", cap=400000)
        if count != 1:
            for name in ("mhera_fe", "mhera:fe", "ecera_fe", "ecera:fe", "mnera_fe", "mnera:fe",
                         "trera_fe", "trera:fe", "mhera_mounted_jetpack_fe", "mhera:mounted_jetpack_fe"):
                required(not field(props, name, 0), where, "charged stack cannot be split safely")
        if "cvera_machine" in custom:
            self.kitchen(child(custom, "cvera_machine"), where + "/cvera_machine")
        if be in props and id_ not in ADAPTERS:
            block = child(props, be)
            if "id" not in block:
                self.machine(block, id_, where + "/" + be)
        self.record(where, "item", id=id_, target=field(obj, "id"), count=count)

    def walk(self, obj, where):
        id_ = field(obj, "id", "")
        if not isinstance(id_, str):
            id_ = ""
        at_block = all(k in obj for k in ("x", "y", "z"))
        # Nested ItemStack.CODEC values omit the default count of one. A block
        # entity can also have a components compound, so exclude both BE forms.
        implicit_one = not self.forge and "components" in obj and not where.endswith("/minecraft:block_entity_data")
        if ":" in id_ and not at_block and ("Count" in obj or "count" in obj
                                             or id_ in ADAPTERS or implicit_one):
            self.item(obj, id_, where)
        elif id_ and ":" in id_:
            if at_block:
                pos = tuple(field(obj, k) for k in ("x", "y", "z"))
                old = self.adapter_at.pop(pos, None)
                if old:
                    self.adapter(obj, old, where + str(pos))
                    id_ = "mhera:power_device"
                elif id_ in ADAPTERS:
                    raise ValueError(f"{where}: retired block entity without matching palette state")
            self.machine(obj, id_, where)
            if id_.startswith("cvera:") and "cvera" in obj:
                self.kitchen(child(obj, "cvera"), where + "/cvera")
        if "mhera_machine_sides" in obj:
            bits = obj.pop("mhera_machine_sides")
            required(bits.kind == INT and 0 <= bits.value <= 4095, where, "invalid face mask")
            for k in ("mhera_item_sides", "mhera_fluid_sides"):
                required(k not in obj or obj[k] == bits, where, "inconsistent face permissions")
                obj[k] = Tag(INT, bits.value)
            self.record(where, "permissions", item=bits.value, fluid=bits.value)
        if ("S" in obj and "I" in obj and "C" in obj) or ("s" in obj and "i" in obj and "c" in obj):
            from trade import warehouse
            warehouse(self, obj, where)
        for key, tag in list(obj.items()):
            path = where + "/" + key
            required(key not in FIXED_ITEM_KEYS and key not in ADAPTERS, path, "unowned legacy field")
            if tag.kind == COMPOUND:
                self.walk(tag.value, path)
            elif tag.kind == LIST:
                self.walk_list(tag, path)
            elif tag.kind == STRING:
                if tag.value in ADAPTERS and key in {"Item", "item", "ItemId", "itemId", "item_id", "Block", "block"}:
                    self.record(path, "reference", before=tag.value, after=ADAPTERS[tag.value][0])
                    tag.value = ADAPTERS[tag.value][0]
                self.check_text(tag.value, path)

    def walk_list(self, tag, where):
        if tag.element not in (LIST, COMPOUND, STRING):
            return
        for i, value in enumerate(tag.value):
            path = f"{where}[{i}]"
            if value.kind == COMPOUND:
                self.walk(value.value, path)
            elif value.kind == LIST:
                self.walk_list(value, path)
            else:
                self.check_text(value.value, path)

    @staticmethod
    def check_text(text, where):
        if "energy_adapter" in text and any(k in text for k in ADAPTERS):
            raise ValueError(f"{where}: unresolved adapter reference")
        if any(k in text for k in ("mhera:eu", "mhera_energy", "mhera_mounted_jetpack\"", "treraTerminalEu", "ecera:eu")):
            raise ValueError(f"{where}: opaque item payload needs a reader")

    def visit(self, root, location):
        self.remap_palette(root, location)
        if "fml" in root and location in ("level.dat", "level.dat_old"):
            fml = child(root, "fml")
            for row in lists(fml, "LoadingModList"):
                if field(row, "ModId") in ERA:
                    required(field(row, "ModVersion") == "3.9.9", location, "unexpected mod version")
                    row["ModVersion"] = Tag(STRING, "4.0.0")
            # Forge saves both the old adapter and its existing replacement in the registry.
            # Drop retired snapshot entries instead of producing duplicate registry names.
            registries = child(fml, "Registries")
            for reg in ("minecraft:block", "minecraft:item"):
                ids = child(registries, reg).get("ids")
                if ids:
                    before = len(ids.value)
                    ids.value = [v for v in ids.value if field(v.compound(), "K") not in ADAPTERS]
                    self.record(location, "registry", registry=reg, removed=before - len(ids.value))
        self.walk(root, location)
        required(not self.adapter_at, location, "missing adapter block entities " + str(list(self.adapter_at)[:10]))
