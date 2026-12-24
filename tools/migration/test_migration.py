"""Run with python3 -B -m unittest discover -s tools/migration."""

import io
import json
from pathlib import Path
import struct
import subprocess
import sys
from tempfile import TemporaryDirectory
import unittest
import zipfile

from data_files import edit_data, edit_pack
from migrate import TARGETS, inventory, migrate, read_jars, read_lock, transform
from nbt_io import (BYTE, INT, LONG, DOUBLE, STRING, COMPOUND, LIST, LONGS, Tag, decode,
                    edit_region, encode, field, pack, unpack)
from records import ERA, ADAPTERS, Records
from trade import Snbt


def compound(**values):
    return Tag(COMPOUND, values)


def string(v):
    return Tag(STRING, v)


def integer(v):
    return Tag(INT, v)


def seq(*values):
    return Tag(LIST, list(values), values[0].kind if values else 0)


def legacy(value):
    return Tag(DOUBLE, float(value))


def root(data):
    return decode(unpack(data, 1))[1].value


def region(chunk, codec=2, external=False):
    data = b"" if external else pack(encode("", chunk), codec)
    block = struct.pack(">IB", len(data) + 1, codec + (128 if external else 0)) + data
    return (struct.pack(">I", 513) + bytes(8192 - 4) + block).ljust(12288, b"\0")


def fixture(energy=65536):
    palette = seq(compound(Name=string("minecraft:air")),
                  compound(Name=string("mhera:iv_energy_adapter"), Properties=compound(facing=string("west"))),
                  compound(Name=string("mhera:ev_transformer"), Properties=compound(facing=string("west"))))
    states = compound(palette=palette, data=Tag(LONGS, struct.pack(">Q", 33) + bytes(2040)))
    block = compound(id=string("mhera:power_device"), x=integer(0), y=integer(-16), z=integer(0),
                     eu=legacy(energy), mode=integer(0), credit=legacy(1.25), offer_eu=integer(200))
    other = compound(id=string("mhera:power_device"), x=integer(1), y=integer(-16), z=integer(0),
                     eu=legacy(5), mode=integer(0))
    return compound(xPos=integer(0), zPos=integer(0),
                    sections=seq(compound(Y=Tag(BYTE, -1), block_states=states)),
                    block_entities=seq(block, other))


class RecordTests(unittest.TestCase):
    def test_adapters_both_modes_and_boundary_refunds(self):
        for old, (target, legacy_cap, cap) in ADAPTERS.items():
            values = [0, 1, legacy_cap]
            if old == "mhera:iv_energy_adapter":
                values.extend((163839, 163840, 163841))
            for amount in values:
                for mode in (0, 1):
                    record = Records("forge", ERA)
                    data = {"eu": legacy(amount / 4), "mode": integer(mode)}
                    self.assertEqual(record.adapter(data, old, "item"), target)
                    self.assertEqual(field(data, "fe"), min(cap, amount))
                    self.assertEqual(field(data, "refund_fe", 0), max(0, amount - cap))
                    self.assertEqual(field(data, "mode"), 2 if mode == 0 else 1)

    def test_palette_compaction_does_not_relabel_real_transformers(self):
        for codec in (1, 2, 3):
            record = Records("neoforge", ERA)
            result = edit_region(region(fixture(), codec), Path("r.0.0.mca"), "region", record.visit, None)
            count = struct.unpack_from(">I", result, 8192)[0]
            tag = decode(unpack(result[8197:8196 + count], codec))[1].value
            states = tag["sections"].value[0].value["block_states"].value
            self.assertEqual(len(states["palette"].value), 2)
            self.assertEqual(struct.unpack_from(">Q", states["data"].value)[0], 17)
            self.assertEqual(states["palette"].value[1].value["Properties"].value["facing"].value, "west")
            replaced, original = tag["block_entities"].compounds()
            self.assertEqual(field(replaced, "mode"), 2)
            self.assertEqual(field(original, "mode"), 0)
            self.assertEqual(field(original, "fe"), 20)
            self.assertEqual(field(replaced, "refund_fe"), 98304)
            self.assertEqual(field(replaced, "credit_fe"), 5)
            self.assertEqual(field(replaced, "offer_fe"), 800)

    def test_final_sector_padding_does_not_mask_truncated_records(self):
        def edit(blob):
            return edit_region(blob, Path("r.0.0.mca"), "region", Records("forge", ERA).visit, None)

        unindexed = bytearray(25912)
        struct.pack_into(">I", unindexed, 4096 + 992 * 4, 1234)
        unindexed[-1] = 71
        self.assertEqual(edit(bytes(unindexed)), bytes(unindexed) + bytes(2760))
        full = region(fixture())
        size = 8196 + struct.unpack_from(">I", full, 8192)[0]
        self.assertEqual(edit(full[:size]), edit(full))
        for invalid in (full[:8191], full[:8196], full[:size-1],
                        struct.pack(">I", 514) + full[4:size]):
            with self.assertRaises(ValueError):
                edit(invalid)

    def test_jetpacks_keep_existing_charge_when_capacity_increases(self):
        for loader, container, old, new, prefix in (
            ("forge", "tag", "mhera_energy", "mhera_fe", "mhera_"),
            ("neoforge", "components", "mhera:eu", "mhera:fe", "mhera:"),
        ):
            old_mount = prefix + "mounted_jetpack"
            pack = compound(**{old: legacy(30_000)})
            suit = compound(**{old: legacy(10_000_000), old_mount: legacy(30_000)})
            if loader == "forge":
                gas = compound(Fluid=compound(FluidName=string("mhera:biogas"), Amount=integer(750)))
            else:
                gas = compound(**{"mhera:jetpack_fuel": compound(id=string("mhera:biogas"), amount=integer(750))})
            fuel_data = encode("", gas)
            for item, props in (("electric_jetpack", pack), ("quantum_chestplate", suit), ("jetpack", gas)):
                stack = compound(id=string("mhera:" + item), count=integer(1), **{container: props})
                Records(loader, ERA).visit(stack.value, "players/jetpack.dat")
            self.assertEqual(pack.value[new], Tag(LONG, 120_000))
            self.assertEqual(suit.value[new], Tag(LONG, 40_000_000))
            self.assertEqual(suit.value[old_mount + "_fe"], Tag(LONG, 120_000))
            self.assertNotIn(old_mount + "_high_voltage", suit.value)
            self.assertEqual(encode("", gas), fuel_data)

    def test_offline_player_nested_components_empty_mount_and_charged_stack(self):
        item = compound(id=string("mhera:nano_chestplate"), count=integer(1), components=compound(**{
            "mhera:eu": legacy(1.5), "mhera:mounted_jetpack": legacy(0),
            "minecraft:custom_name": string("原件\x00\U0001f331")}))
        outer = compound(id=string("minecraft:shulker_box"), count=integer(1), components=compound(**{
            "minecraft:container": seq(compound(slot=integer(0), item=item))}))
        player = compound(Inventory=seq(outer))
        record = Records("neoforge", ERA)
        record.visit(player.value, "players/offline.dat")
        components = item.value["components"].value
        self.assertEqual(components["mhera:fe"], Tag(LONG, 6))
        self.assertEqual(components["mhera:mounted_jetpack_fe"], Tag(LONG, 0))
        self.assertEqual(field(components, "minecraft:custom_name"), "原件\x00\U0001f331")
        blob = encode("", player)
        self.assertEqual(encode(*decode(blob)), blob)
        bad = compound(id=string("mhera:re_battery"), count=integer(16),
                       components=compound(**{"mhera:eu": legacy(1)}))
        with self.assertRaises(ValueError):
            record.visit(bad.value, "invalid_stack")

    def test_nested_component_item_without_count_is_a_single_stack(self):
        item = compound(id=string("mhera:re_battery"), components=compound(**{"mhera:eu": legacy(450)}))
        box = compound(id=string("minecraft:shulker_box"), count=integer(1), components=compound(
            **{"minecraft:container": seq(compound(slot=integer(0), item=item))}))
        block = compound(id=string("mhera:power_device"), x=integer(1), y=integer(2), z=integer(3),
                         eu=legacy(50), components=compound())
        reader = Records("neoforge", ERA)
        reader.visit({"bag": box, "block": block}, "playerdata/test.dat")
        self.assertEqual(item.value["components"].value, {"mhera:fe": Tag(LONG, 1800)})
        self.assertEqual(block.value["fe"], Tag(LONG, 200))
        self.assertNotIn("count", item.value)

    def test_all_eight_mods_and_account_invariance(self):
        reader = Records("neoforge", ERA)
        machines = [
            compound(id=string("mnera:atm_machine"), mnera=compound(stored_eu=legacy(12), fuel_rem=integer(3))),
            compound(id=string("trera:smart_port"), trera=compound(eu=legacy(14400), priority=integer(2))),
            compound(id=string("cvera:machine"), cvera=compound(machine=string("juicer"), version=integer(1),
                energy=legacy(123), draw=integer(4), reserve=integer(320), paid=integer(5),
                ticks=integer(80), signature=compound(power=integer(4), ticks=integer(80)))),
            compound(id=string("avera:mana_fluid_generator"), avera_eu=legacy(24),
                     avera_pending_eu=integer(160), avera_pending_max_eu=integer(160)),
            compound(id=string("ecera:molecular_transformer"), total_eu=legacy(2500000000),
                     energy_used=legacy(1250), energy_in=legacy(10)),
            compound(id=string("cpera:eu_adapter"), Energy=compound(energy=integer(98765))),
            compound(id=string("mhera:power_device"), eu=legacy(20),
                     NeoForgeData=compound(mhera_machine_sides=integer(0x3ac))),
        ]
        envelope = compound(machines=seq(*machines), account=compound(balance=Tag(LONG, 552), price=integer(15)),
                            shipment=compound(eta=integer(483), paid=Tag(BYTE, 1), tracking=string("abc")))
        reader.visit(envelope.value, "accounts.dat")
        self.assertEqual(field(machines[0].value["mnera"].value, "fuel_remaining_fe"), 12)
        self.assertEqual(field(machines[1].value["trera"].value, "fe"), 57600)
        kitchen = machines[2].value["cvera"].value
        self.assertEqual((field(kitchen, "draw"), field(kitchen, "paid"), field(kitchen, "reserve")), (16, 5, 1280))
        self.assertEqual(field(kitchen["signature"].value, "power"), 16)
        self.assertEqual(field(machines[3].value, "pending_fe"), 640)
        self.assertEqual(machines[3].value["pending_max_fe_per_tick"], Tag(LONG, 640))
        self.assertEqual(field(machines[4].value, "total_fe"), 10000000000)
        self.assertEqual(field(machines[5].value["Energy"].value, "energy"), 98765)
        self.assertEqual(machines[6].value["NeoForgeData"].value,
                         {"mhera_item_sides": integer(0x3ac), "mhera_fluid_sides": integer(0x3ac)})
        self.assertEqual(field(envelope.value["account"].value, "balance"), 552)
        self.assertEqual(field(envelope.value["shipment"].value, "eta"), 483)
        wiki = json.dumps({"type": "machine_recipe", "energy_unit": "EU", "energy_per_tick": 6}).encode()
        self.assertEqual(json.loads(edit_data(wiki, "recipe.json", reader))["energy_per_tick"], 24)

    def test_warehouse_snbt_and_terminal_aliases(self):
        forge = Records("forge", ERA)
        row = compound(S=integer(3), I=string("mnera:comm_terminal"), C=integer(1),
                       N=string('{mnera_energy_eu:10,energy_eu:10,Binding:[I;1,2,3]}'))
        forge.visit(row.value, "storage")
        data = Snbt(field(row.value, "N")).read()
        self.assertEqual(data["mnera_fe"], Tag(LONG, 40))
        self.assertEqual(len(data["Binding"].value), 12)
        neo = Records("neoforge", ERA)
        row = compound(s=integer(1), i=string("trera:operation_terminal"), c=integer(1),
                       n=string('{id:"trera:operation_terminal",count:1,components:{"minecraft:custom_data":{treraTerminalEu:10.5d}}}'))
        neo.visit(row.value, "storage")
        data = Snbt(field(row.value, "n")).read()["components"].value
        self.assertEqual(data["trera:fe"], Tag(LONG, 42))

    def test_unknown_and_unsafe_records_stop(self):
        for value in [float("nan"), float("inf"), -1, 2**63]:
            with self.assertRaises(ValueError):
                Records("forge", ERA).visit({"id": string("mhera:power_device"), "eu": legacy(value)}, "bad")
        for record in [
            {"id": string("mhera:power_device"), "eu": legacy(20), "fe": Tag(LONG, 8)},
            {"id": string("mnera:comm_terminal"), "Count": integer(1),
             "tag": compound(mnera_energy_eu=integer(1), energy_eu=integer(2))},
            {"foo": string("unparsed:{mhera_energy:1D}")},
            {"id": string("mhera:iv_energy_adapter"), "Count": integer(1),
             "tag": compound(BlockEntityTag=compound(eu=legacy(25), refund_fe=Tag(LONG, 100)))},
        ]:
            with self.assertRaises(ValueError):
                Records("forge", ERA).visit(record, "bad")
        bad = fixture()
        bad.value.pop("block_entities")
        with self.assertRaises(ValueError):
            Records("forge", ERA).visit(bad.value, "missing block entity")
        data = bytearray(region(fixture()))
        data[4:8] = data[0:4]
        with self.assertRaises(ValueError):
            edit_region(bytes(data), Path("r.0.0.mca"), "overlap", lambda *_: None, None)

    def test_wiki_bookmarks_are_stable_and_recipe_units_are_checked(self):
        reader = Records("forge", ERA)
        bookmarks = b'{"bookmarks":[{"anchor":"mhera:iv_energy_adapter#use","color":"#AABBCC"}]}'
        self.assertEqual(edit_data(bookmarks, "config/wikiera/bookmarks.json", reader), bookmarks)
        for recipe in ({"total_energy": 40}, {"energy_unit": "RF"},
                       {"energy_unit": "FE", "energy_per_tick": 3, "duration_ticks": 6, "total_energy": 23}):
            with self.assertRaises(ValueError):
                body = {"type": "machine_recipe", **recipe}
                edit_data(json.dumps(body).encode(), "recipes.json", reader)
        for unit in ("FE", "HU", "KU"):
            body = json.dumps({"type": "machine_recipe", "energy_unit": unit, "energy_per_tick": 10}).encode()
            self.assertEqual(edit_data(body, "recipes.json", reader), body)

    def test_adapter_in_named_container_item_keeps_one_refund(self):
        for loader, key, envelope in (("forge", "tag", "BlockEntityTag"),
                                      ("neoforge", "components", "minecraft:block_entity_data")):
            tag = compound(**{envelope: compound(eu=legacy(65536), mode=integer(1)),
                              "name": string("IV")})
            item = compound(id=string("mhera:iv_energy_adapter"), count=integer(1), **{key: tag})
            reader = Records(loader, ERA)
            reader.visit(item.value, "playerdata/test.dat")
            self.assertEqual(field(item.value, "id"), "mhera:ev_transformer")
            self.assertEqual(field(tag.value, "name"), "IV")
            data = tag.value[envelope].value
            self.assertEqual(data["fe"], Tag(LONG, 163840))
            self.assertEqual(data["refund_fe"], Tag(LONG, 98304))
            self.assertEqual(field(data, "mode"), 1)
            self.assertEqual(len([row for row in reader.rows if row["kind"] == "adapter"]), 1)

    def test_config_and_zip_pack_are_dimension_aware(self):
        reader = Records("forge", ERA)
        config = b"[balance]\neuPerChunk = 1.0\nuuEnergyFactor = 4.0\nminerDischargeTier = 1\n"
        actual = edit_data(config, "serverconfig/mhera-server.toml", reader)
        self.assertEqual(actual, b"[balance]\nchunkLoaderFePerTick = 32\nuuEnergyFactor = 4.0\n")
        entry = "data/example/cvera_profiles/sample/g.json"
        raw = io.BytesIO()
        with zipfile.ZipFile(raw, "w") as archive:
            archive.writestr(entry, '{"fe_per_mb":96,"eu_per_tick_per_copy":16,"ticks":300}')
        with zipfile.ZipFile(io.BytesIO(edit_pack(raw.getvalue(), "pack.zip", reader))) as archive:
            self.assertEqual(json.loads(archive.read(entry)), {"fe_per_mb": 96, "fe_per_tick_per_copy": 64, "ticks": 300})
        with self.assertRaises(ValueError):
            edit_data(b'{"eu_per_tick":16,"fe_per_tick":10}', entry, reader)


class CopyTests(unittest.TestCase):
    def setUp(self):
        self.tmp = TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        folder = Path(self.tmp.name)
        self.source, self.target = folder / "source", folder / "report"
        self.old, self.new = folder / "old", folder / "new"
        self.source.mkdir()
        self.mc = "1.20.1"
        self.setup_metadata("3.9.9")
        for path, version in ((self.old, "3.9.9"), (self.new, "4.0.0")):
            path.mkdir()
            with zipfile.ZipFile(path / "mhera.jar", "w") as jar:
                jar.writestr("META-INF/mods.toml", '[[mods]]\nmodId="mhera"\nversion="' + version +
                             '"\n[[dependencies.mhera]]\nmodId="minecraft"\nversionRange="[1.20.1]"')
        (self.source / "session.lock").write_bytes(b"test")
        (self.source / "region").mkdir()
        (self.source / "region/r.0.0.mca").write_bytes(region(fixture()))
        (self.source / "playerdata").mkdir()
        item = compound(id=string("mhera:re_battery"), Count=Tag(BYTE, 1), tag=compound(mhera_energy=legacy(12)))
        player = compound(EnderItems=seq(item))
        (self.source / "playerdata/offline.dat").write_bytes(pack(encode("", player), 1))

    def setup_metadata(self, version):
        loader, version_loader, number = TARGETS[self.mc]
        mods = [compound(ModId=string(name), ModVersion=string(v)) for name, v in (
            (loader, version_loader), ("minecraft", self.mc), ("mhera", version))]
        world = compound(fml=compound(LoadingModList=seq(*mods)),
                         Data=compound(DataVersion=integer(number), Version=compound(Name=string(self.mc))))
        (self.source / "level.dat").write_bytes(pack(encode("", world), 1))

    def run_copy(self, **kwargs):
        return migrate(self.source, self.target, self.old, self.new, **kwargs)

    def test_ender_storage_selector_and_both_inventories(self):
        storage = self.source / "EnderStorage"
        storage.mkdir()
        (storage / "lock.dat").write_bytes(b"\x01")
        for n in (1, 2):
            battery = compound(id=string("mhera:re_battery"), Count=Tag(BYTE, 1),
                               tag=compound(mhera_energy=legacy(n * 450)))
            data = compound(channel=compound(Items=seq(battery)))
            (storage / f"data{n}.dat").write_bytes(pack(encode("", data), 1))
        before = inventory(self.source)
        self.run_copy()
        self.assertEqual(inventory(self.source), before)
        upgraded = self.target / "world/EnderStorage"
        self.assertEqual((upgraded / "lock.dat").read_bytes(), b"\x01")
        for n in (1, 2):
            channel = root((upgraded / f"data{n}.dat").read_bytes())["channel"].value
            self.assertEqual(channel["Items"].compounds()[0]["tag"].value["mhera_fe"], Tag(LONG, n * 1800))

    def test_ender_storage_selector_is_path_and_format_specific(self):
        reader = Records("forge", ERA)
        path = Path("EnderStorage/lock.dat")
        for selector in (b"", b"\x00", b"\x01"):
            self.assertEqual(transform(path, selector, reader, None), selector)
        for file, bad in ((path, b"\x02"), (path, b"\x00\x01"),
                          (Path("other/lock.dat"), b"\x00"), (Path("EnderStorage/data2.dat"), b"\x01")):
            with self.assertRaises(ValueError):
                transform(file, bad, reader, None)

    def test_resume_and_idempotence(self):
        before = inventory(self.source)
        with self.assertRaises(InterruptedError):
            self.run_copy(interrupt_after=2)
        self.assertFalse((self.target / "world").exists())
        first = self.run_copy()
        after = inventory(self.target)
        self.assertEqual(before, inventory(self.source))
        self.assertEqual(first["refund_fe"], 98304)
        self.assertEqual(first, self.run_copy())
        self.assertEqual(after, inventory(self.target))
        saved = root((self.target / "world/playerdata/offline.dat").read_bytes())
        self.assertEqual(saved["EnderItems"].value[0].value["tag"].value["mhera_fe"], Tag(LONG, 48))
        (self.target / "world/playerdata/offline.dat").write_bytes(b"tampered")
        with self.assertRaises(ValueError):
            self.run_copy()

    def test_rejects_wrong_version_changed_input_and_overlap(self):
        self.setup_metadata("3.2.5")
        with self.assertRaises(ValueError):
            self.run_copy()
        self.setup_metadata("3.9.9")
        with self.assertRaises(ValueError):
            migrate(self.source, self.source / "bad", self.old, self.new)
        with self.assertRaises(InterruptedError):
            self.run_copy(interrupt_after=1)
        (self.source / "new.dat").write_bytes(b"changed")
        with self.assertRaises(ValueError):
            self.run_copy()

    def test_installed_mods_must_match_the_world(self):
        with self.assertRaisesRegex(ValueError, "unverifiable installed mods"):
            read_jars(self.old, self.mc, "forge", {"mhera", "example"}, "3.9.9")
        with zipfile.ZipFile(self.new / "thirdparty.jar", "w") as jar:
            jar.writestr("META-INF/mods.toml", '[[mods]]\nmodId="example"')
        with self.assertRaisesRegex(ValueError, "non-Era"):
            self.run_copy()

    def test_lock_stays_held_while_source_hashes_are_read(self):
        code = ("import fcntl,sys\n"
                "with open(sys.argv[1], 'r+b') as f:\n"
                " try: fcntl.lockf(f,fcntl.LOCK_EX|fcntl.LOCK_NB)\n"
                " except BlockingIOError: sys.exit(2)\n")
        probe = [sys.executable, "-B", "-c", code, str(self.source / "session.lock")]
        with read_lock(self.source) as fp:
            inventory(self.source, held_lock=fp)
            self.assertEqual(subprocess.run(probe).returncode, 2)
        self.assertEqual(subprocess.run(probe).returncode, 0)

    def test_ecolera_rollback_keeps_matching_fe_but_converts_explicit_eu(self):
        config = self.source.parent / "config"
        config.mkdir()
        original = (b"[solar]\nadvancedSolarStorage = 32_000\nadvancedSolarGenDay = 8\n"
                    b"quantumGeneratorDefaultTier = 3\n[gas]\nwaterGasOutputEuPerTick = 32\n")
        rollback = original.replace(b"32_000", b"128000").replace(b"Day = 8", b"Day = 15")
        (config / "ecera-common.toml").write_bytes(rollback)
        (config / "ecera-common.toml.pre-4-512.bak").write_bytes(original)
        self.run_copy()
        converted = (self.target / "config/ecera-common.toml").read_bytes()
        self.assertEqual(converted, b"[solar]\nadvancedSolarStorage = 128000\nadvancedSolarGenDay = 60\n"
                                    b"[gas]\nwaterGasOutputFePerTick = 128\n")
        self.assertEqual(edit_data(converted, "config/ecera-common.toml", Records("forge", ERA)), converted)
        self.assertEqual((config / "ecera-common.toml").read_bytes(), rollback)

    def test_ecolera_fe_snapshot_without_pre_upgrade_config(self):
        config = self.source.parent / "config"
        config.mkdir()
        fe = b"[solar]\nadvancedSolarGenDay = 37\n[gas]\nwaterGasOutputFePerTick = 128\n"
        (config / "ecera-common.toml.last-fe.bak").write_bytes(fe)
        (config / "ecera-common.toml").write_bytes(fe.replace(b"FePerTick = 128", b"EuPerTick = 32"))
        self.run_copy()
        self.assertEqual((self.target / "config/ecera-common.toml").read_bytes(), fe)

    def test_standalone_config_and_receipts_are_checkpointed(self):
        config = self.source.parent / "config"
        config.mkdir()
        body = b'standbyDrainEuPerTick = 2.0\n'
        (config / "trera-common.toml").write_bytes(body)
        (config / "other.toml").write_bytes(body)
        result = self.run_copy()
        self.assertEqual(result["config_files"], 1)
        self.assertEqual((config / "trera-common.toml").read_bytes(), body)
        self.assertEqual((self.target / "config/trera-common.toml").read_bytes(),
                         b'standbyDrainFePerTick = 8\n')
        self.assertFalse((self.target / "config/other.toml").exists())
        self.assertEqual(result, self.run_copy())
        record = next((self.target / "records").glob("*.json"))
        record.write_bytes(b'{}')
        with self.assertRaisesRegex(ValueError, "ledger changed"):
            self.run_copy()

    def test_completed_checkpoint_cannot_omit_a_source_file(self):
        self.run_copy()
        checkpoint = self.target / "manifest.json"
        parsed = json.loads(checkpoint.read_bytes())
        del parsed["files"]["playerdata/offline.dat"]
        checkpoint.write_text(json.dumps(parsed))
        with self.assertRaisesRegex(ValueError, "missing checkpoint file"):
            self.run_copy()

    def test_fractional_balance_is_rounded_and_audited_without_blocking(self):
        (self.source / "region/r.0.0.mca").write_bytes(region(fixture(1.125)))
        report = self.run_copy()
        self.assertEqual(report["status"], "offline_verified")
        self.assertEqual(report["issues"], [])
        row = next(row for ledger in (self.target / "records").glob("*.json")
                   for row in json.loads(ledger.read_bytes())["rows"]
                   if row.get("target") == "fe" and row.get("old_value") == 1.125)
        self.assertEqual((row["value"], row["remainder_fe"]), (5, "-1/2"))
        self.assertTrue((self.target / "world").is_dir())
        self.assertEqual(self.run_copy(), report)

    def test_old_floor_checkpoint_cannot_mix_with_half_up(self):
        with self.assertRaises(InterruptedError):
            self.run_copy(interrupt_after=1)
        checkpoint = self.target / "manifest.json"
        state = json.loads(checkpoint.read_bytes())
        del state["identity"]["integer_fe_rounding"]
        checkpoint.write_text(json.dumps(state))
        with self.assertRaisesRegex(ValueError, "old rounding policy"):
            self.run_copy()

    def test_rounding_boundaries_and_refund(self):
        for eu, fe in [(0.1, 0), (0.125, 1), (0.2, 1), (0.625, 3), (1000000000.125, 4000000001)]:
            record = Records("forge", ERA)
            obj = compound(id=string("mhera:power_device"), eu=legacy(eu), water_fraction=legacy(0.0625))
            record.visit(obj.value, "power")
            self.assertEqual(field(obj.value, "fe"), fe)
            self.assertEqual(field(obj.value, "water_fraction"), 0.25)
        adapter = {"eu": legacy(40960.125)}
        record.adapter(adapter, "mhera:iv_energy_adapter", "adapter")
        self.assertEqual((field(adapter, "fe"), field(adapter, "refund_fe")), (163840, 1))
        config = edit_data(b'{"terminalDispatchCostEu":0.625}', "config/trera/general.json", record)
        self.assertEqual(json.loads(config)["terminalDispatchCostFe"], 3)
        wiki = b'{"type":"machine_recipe","energy_unit":"EU","energy_per_tick":0.2,"duration_ticks":5,"total_energy":1}'
        self.assertEqual(json.loads(edit_data(wiki, "wiki.json", record))["total_energy"], 5)

    def test_rounding_a_valid_transformer_batch_preserves_its_limit(self):
        record = Records("neoforge", ERA)
        for amount in (0.375, 0.5):
            data = compound(id=string("ecera:molecular_transformer"), total_eu=legacy(1),
                            energy_used=legacy(0.625), energy_in=legacy(amount)).value
            if amount == 0.5:
                with self.assertRaises(ValueError):
                    record.visit(data, "invalid")
            else:
                record.visit(data, "valid")
                self.assertEqual((field(data, "energy_used_fe"), field(data, "energy_in_fe")), (3, 1))

    def test_external_chunk(self):
        (self.source / "region/r.0.0.mca").write_bytes(region(fixture(), external=True))
        (self.source / "region/c.0.0.mcc").write_bytes(pack(encode("", fixture()), 2))
        report = self.run_copy()
        result = decode(unpack((self.target / "world/region/c.0.0.mcc").read_bytes(), 2))[1]
        self.assertEqual(report["refund_fe"], 98304)
        self.assertEqual(field(result.value["block_entities"].compounds()[0], "fe"), 163840)


if __name__ == "__main__":
    unittest.main()
