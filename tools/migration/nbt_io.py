"""Lossless Java NBT and Anvil framing. No mod or game class loading."""

import gzip
import re
import struct
import zlib
from dataclasses import dataclass

BYTE, SHORT, INT, LONG, FLOAT, DOUBLE, BYTES, STRING, LIST, COMPOUND, INTS, LONGS = range(1, 13)
NUMBERS = {BYTE: ">b", SHORT: ">h", INT: ">i", LONG: ">q", FLOAT: ">f", DOUBLE: ">d"}
ARRAY_WIDTH = {BYTES: 1, INTS: 4, LONGS: 8}
LIMIT = 64 * 1024 * 1024
SECTOR = 4096
REGION = re.compile(r"r\.(-?\d+)\.(-?\d+)\.mca$")


@dataclass
class Tag:
    kind: int
    value: object
    element: int = 0

    def compound(self):
        if self.kind != COMPOUND:
            raise ValueError("expected an NBT compound")
        return self.value

    def compounds(self):
        if self.kind != LIST or (self.value and self.element != COMPOUND):
            raise ValueError("expected a list of compounds")
        return [tag.value for tag in self.value]


def field(obj, key, default=None):
    return obj[key].value if key in obj else default


def _utf(text):
    # DataOutput.writeUTF encodes Java UTF-16 units individually, including surrogate pairs.
    if any(ord(ch) > 0xffff for ch in text):
        data = text.encode("utf-16-be", "surrogatepass")
        text = "".join(chr(n) for n, in struct.iter_unpack(">H", data))
    data = text.encode("utf-8", "surrogatepass").replace(b"\0", b"\xc0\x80")
    return struct.pack(">H", len(data)) + data


class Reader:
    def __init__(self, data):
        if len(data) > LIMIT:
            raise ValueError("oversized NBT record")
        self.data = data
        self.offset = 0
        self.nodes = 0

    def take(self, size):
        end = self.offset + size
        if size < 0 or end > len(self.data):
            raise ValueError("truncated or invalid NBT length")
        raw = self.data[self.offset:end]
        self.offset = end
        return raw

    def number(self, fmt):
        return struct.unpack(fmt, self.take(struct.calcsize(fmt)))[0]

    def text(self):
        data = self.take(self.number(">H")).replace(b"\xc0\x80", b"\0")
        return data.decode("utf-8", "surrogatepass")

    def tag(self, kind, depth):
        self.nodes += 1
        if depth > 128 or self.nodes > 1_000_000:
            raise ValueError("excessive NBT depth or node count")
        if kind in NUMBERS:
            return Tag(kind, self.number(NUMBERS[kind]))
        if kind in ARRAY_WIDTH:
            return Tag(kind, self.take(self.number(">i") * ARRAY_WIDTH[kind]))
        if kind == STRING:
            return Tag(kind, self.text())
        if kind == LIST:
            element, count = self.number("B"), self.number(">i")
            if element > LONGS or (not element and count) or not 0 <= count <= 1_000_000:
                raise ValueError("invalid NBT list type or length")
            return Tag(kind, [self.tag(element, depth + 1) for _ in range(count)], element)
        if kind == COMPOUND:
            result = {}
            while True:
                child = self.number("B")
                if child == 0:
                    break
                key = self.text()
                if key in result:
                    raise ValueError("duplicate NBT field " + key)
                result[key] = self.tag(child, depth + 1)
            return Tag(kind, result)
        raise ValueError("unsupported NBT type " + str(kind))


def decode(data):
    reader = Reader(data)
    if reader.number("B") != COMPOUND:
        raise ValueError("NBT root must be a named compound")
    name = reader.text()
    root = reader.tag(COMPOUND, 0)
    if reader.offset != len(data):
        raise ValueError("trailing bytes after NBT root")
    return name, root


def payload(tag):
    kind, value = tag.kind, tag.value
    if kind in NUMBERS:
        return struct.pack(NUMBERS[kind], value)
    if kind in ARRAY_WIDTH:
        size, remainder = divmod(len(value), ARRAY_WIDTH[kind])
        if remainder:
            raise ValueError("misaligned NBT array")
        return struct.pack(">i", size) + value
    if kind == STRING:
        return _utf(value)
    if kind == LIST:
        if any(n.kind != tag.element for n in value):
            raise ValueError("heterogeneous NBT list")
        return struct.pack(">Bi", tag.element, len(value)) + b"".join(map(payload, value))
    if kind == COMPOUND:
        return b"".join(bytes([n.kind]) + _utf(k) + payload(n) for k, n in value.items()) + b"\0"
    raise ValueError("invalid NBT output type")


def encode(name, root):
    return bytes([COMPOUND]) + _utf(name) + payload(root)


def unpack(data, codec):
    if codec == 3:
        if len(data) > LIMIT:
            raise ValueError("oversized raw stream")
        return data
    if codec not in (1, 2):
        raise ValueError(f"unsupported region compression {codec}, no files were skipped")
    reader = zlib.decompressobj(31 if codec == 1 else 15)
    raw = reader.decompress(data, LIMIT + 1)
    if len(raw) > LIMIT or not reader.eof or reader.unused_data:
        raise ValueError("oversized, truncated or concatenated compressed stream")
    return raw


def pack(data, codec):
    if codec == 1:
        return gzip.compress(data, mtime=0)
    if codec == 2:
        return zlib.compress(data)
    if codec == 3:
        return data
    raise ValueError("unsupported compression")


def edit_nbt(data, codec, location, visit):
    raw = unpack(data, codec)
    name, root = decode(raw)
    if encode(name, root) != raw:
        raise ValueError(f"{location}: source NBT does not round-trip exactly")
    visit(root.compound(), location)
    result = encode(name, root)
    if result == raw:
        return data
    encoded = pack(result, codec)
    if encode(*decode(unpack(encoded, codec))) != result:
        raise ValueError(f"{location}: rewritten NBT cannot be verified")
    return encoded


def edit_region(data, path, location, visit, external):
    """Rebuild affected chunks only. Preserve the original timestamp table, codec and slot order."""
    match = REGION.fullmatch(path.name)
    if match and not data:
        return data  # vanilla may create a zero-byte region before the first chunk save
    if not match or len(data) < 8192:
        raise ValueError(f"{location}: invalid Anvil region")
    # RegionFile can leave its final sector unpadded. Count it for allocation
    # only. Both the chunk header and the payload must fit in the original.
    padding = -len(data) % SECTOR
    rx, rz = map(int, match.groups())
    used = {0, 1}
    output = bytearray(8192)
    output[4096:8192] = data[4096:8192]
    changed = False
    for slot in range(1024):
        offset = slot * 4
        header = struct.unpack_from(">I", data, offset)[0]
        if not header:
            continue
        start, size = header >> 8, header & 255
        x, z = rx * 32 + slot % 32, rz * 32 + slot // 32
        label = f"{location}/chunk({x},{z})"
        occupied = set(range(start, start + size))
        if not size or (start + size) * SECTOR > len(data) + padding or occupied & used:
            raise ValueError(f"{label}: overlapping or invalid Anvil sectors")
        used.update(occupied)
        pos = start * SECTOR
        if pos + 5 > len(data):
            raise ValueError(f"{label}: truncated Anvil chunk header")
        count, method = struct.unpack_from(">IB", data, pos)
        if not 1 <= count <= size * SECTOR - 4:
            raise ValueError(f"{label}: invalid Anvil chunk length")
        if pos + 4 + count > len(data):
            raise ValueError(f"{label}: truncated Anvil chunk data")
        body = data[pos + 5:pos + 4 + count]

        def check_coordinates(root, where):
            if field(root, "xPos", x) != x or field(root, "zPos", z) != z:
                raise ValueError(f"{where}: coordinate mismatch")
            visit(root, where)

        if method & 128:
            if body:
                raise ValueError(f"{label}: invalid external chunk header")
            external(path.with_name(f"c.{x}.{z}.mcc"), method & 127, label, check_coordinates)
        else:
            converted = edit_nbt(body, method, label, check_coordinates)
            changed |= converted != body
            body = converted
        record = struct.pack(">IB", len(body) + 1, method) + body
        sectors = (len(record) + SECTOR - 1) // SECTOR
        if sectors > 255:
            raise ValueError(f"{label}: rewritten chunk needs external storage")
        struct.pack_into(">I", output, offset, ((len(output) // SECTOR) << 8) | sectors)
        output.extend(record)
        output.extend(bytes(sectors * SECTOR - len(record)))
    return bytes(output) if changed else data + bytes(padding)
