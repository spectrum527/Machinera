"""Read sparse Monetera warehouse rows without touching settlement or order fields."""

import json
import re
import struct

from nbt_io import (BYTE, SHORT, INT, LONG, FLOAT, DOUBLE, STRING, COMPOUND, LIST, BYTES, INTS, LONGS,
                    NUMBERS, Tag, field, payload)
from records import ADAPTERS, required

TYPES = {"b": BYTE, "s": SHORT, "l": LONG, "f": FLOAT, "d": DOUBLE}
ARRAYS = {"B": (BYTES, BYTE), "I": (INTS, INT), "L": (LONGS, LONG)}
INTEGER = re.compile(r"[-+]?\d+[bBsSlL]?")
DECIMAL = re.compile(r"[-+]?(?:\d+(?:\.\d*)?|\.\d+)(?:[Ee][-+]?\d+)?[fFdD]?")
TOKEN = re.compile(r"[a-zA-Z0-9._+\-]+")


class Snbt:
    def __init__(self, text):
        self.text = text
        self.index = 0

    def peek(self):
        while self.index < len(self.text) and self.text[self.index].isspace():
            self.index += 1
        return self.text[self.index:self.index + 1]

    def take(self, token):
        if self.peek() != token:
            raise ValueError(f"warehouse SNBT expected {token} at offset {self.index}")
        self.index += 1

    def string(self):
        char = self.peek()
        if char in ('"', "'"):
            self.index += 1
            text = []
            while self.index < len(self.text):
                cur = self.text[self.index]
                self.index += 1
                if cur == char:
                    return "".join(text)
                if cur == "\\":
                    if self.index >= len(self.text):
                        raise ValueError("truncated SNBT escape")
                    cur = self.text[self.index]
                    self.index += 1
                    if cur not in (char, "\\"):
                        raise ValueError("unsupported SNBT escape")
                text.append(cur)
            raise ValueError("unclosed warehouse SNBT string")
        match = TOKEN.match(self.text, self.index)
        if not match:
            raise ValueError(f"invalid SNBT at offset {self.index}")
        self.index = match.end()
        return match.group(0)

    def value(self, depth=0):
        if depth > 80:
            raise ValueError("too many nested warehouse containers")
        ch = self.peek()
        if ch == "{":
            self.take("{")
            obj = {}
            while self.peek() != "}":
                key = self.string()
                self.take(":")
                if key in obj:
                    raise ValueError("duplicate warehouse field " + key)
                obj[key] = self.value(depth + 1)
                if self.peek() != ",":
                    break
                self.take(",")
            self.take("}")
            return Tag(COMPOUND, obj)
        if ch == "[":
            self.take("[")
            values = []
            array = self.peek() if self.text[self.index + 1:self.index + 2] == ";" else None
            if array:
                if array not in ARRAYS:
                    raise ValueError("invalid warehouse SNBT array")
                self.take(array)
                self.take(";")
            while self.peek() != "]":
                values.append(self.value(depth + 1))
                if self.peek() != ",":
                    break
                self.take(",")
            self.take("]")
            if array:
                kind, element = ARRAYS[array]
                if any(t.kind != element for t in values):
                    raise ValueError("invalid warehouse SNBT array entry")
                return Tag(kind, b"".join(payload(t) for t in values))
            return Tag(LIST, values, values[0].kind if values else 0)
        text = self.string()
        if ch not in ('"', "'"):
            if text.lower() in ("true", "false"):
                return Tag(BYTE, int(text.lower() == "true"))
            if INTEGER.fullmatch(text) or DECIMAL.fullmatch(text):
                suffix = TYPES.get(text[-1].lower())
                kind = suffix or (INT if INTEGER.fullmatch(text) else DOUBLE)
                number = int if kind <= LONG else float
                return Tag(kind, number(text[:-1] if suffix else text))
        return Tag(STRING, text)

    def read(self):
        root = self.value()
        if self.peek():
            raise ValueError("trailing warehouse SNBT")
        return root.compound()


def snbt(tag):
    kind, value = tag.kind, tag.value
    if kind == COMPOUND:
        return "{" + ",".join(json.dumps(k, ensure_ascii=False) + ":" + snbt(v)
                              for k, v in value.items()) + "}"
    if kind == LIST:
        return "[" + ",".join(snbt(v) for v in value) + "]"
    if kind == STRING:
        return json.dumps(value, ensure_ascii=False)
    if kind in NUMBERS:
        return str(value) + next((s for s, n in TYPES.items() if n == kind), "")
    for name, (array, element) in ARRAYS.items():
        if kind == array:
            return "[" + name + ";" + ",".join(
                snbt(Tag(element, n)) for n, in struct.iter_unpack(NUMBERS[element], value)) + "]"
    raise ValueError("invalid warehouse SNBT type")


def warehouse(reader, obj, where):
    slot, key, count, data = "SICN" if reader.forge else "sicn"
    if any(k not in obj for k in (slot, key, count)) or obj[key].kind != STRING:
        return
    old = field(obj, key)
    n = field(obj, count)
    raw = field(obj, data, "")
    if not isinstance(raw, str) or ":" not in old:
        return
    if not any(marker in raw for marker in (
            "mhera", "treraTerminalEu", "energy_eu", "EceraEnergy", "ecera:eu", "cvera_machine",
            "mnera_energy_eu", "avera_eu", "StoredEu")) and old not in ADAPTERS:
        return
    if raw.startswith("enchant:"):
        return
    body = Snbt(raw).read() if raw else {}
    if reader.forge:
        item = {"id": Tag(STRING, old), "Count": Tag(INT, n), "tag": Tag(COMPOUND, body)}
    else:
        item = body or {"id": Tag(STRING, old), "count": Tag(INT, 1)}
        required(field(item, "id") == old, where, "warehouse ID mismatch")
        saved_count = item.get("count")
        item["count"] = Tag(INT, n)
    reader.walk(item, where + "/warehouse")
    obj[key].value = field(item, "id")
    if reader.forge:
        result = item["tag"]
    else:
        if saved_count:
            item["count"] = saved_count
        else:
            item.pop("count", None)
        result = Tag(COMPOUND, item)
    encoded = snbt(result)
    required(Snbt(encoded).read() == result.value, where, "warehouse SNBT round-trip failure")
    obj[data] = Tag(STRING, encoded)
