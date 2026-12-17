from io import BytesIO
import json
from pathlib import Path
import tempfile
import unittest
from zipfile import ZipFile

from audit_release_registry import Route, closure, find_production_jar, unpack


class ChemicalAcquisitionTests(unittest.TestCase):
    def test_pahoehoe_lava_requires_the_pool_recipe_and_its_inputs(self):
        fluid = ('block', 'mhera:pahoehoe_lava')
        pool = ('block', 'mhera:chemical_reaction_pool')
        basalt = ('item', 'mhera:basalt')
        exchanger = ('block', 'mhera:liquid_heat_exchanger')
        registry = {fluid, pool, basalt, exchanger, ('item', 'mhera:pahoehoe_lava_bucket')}
        recipe = {
            'fluid_inputs': [{'fluid': 'minecraft:lava', 'amount': 1000}],
            'item_inputs': [{'item': basalt[1]}, {'item': 'minecraft:blaze_powder'}],
            'fluid_outputs': [{'fluid': fluid[1], 'amount': 1000}],
        }
        with ZipFile(BytesIO(), 'w') as jar:
            prefix = 'com/machinera/mhera/content/'
            jar.writestr(prefix + 'industrial-fluids.tsv', 'path\npahoehoe_lava\n')
            for name in ('processing-tags', 'processing-recipes', 'workshop-recipes'):
                jar.writestr(prefix + name + '.tsv', '')
            available = [Route('test', 'machine', exchanger), Route('test', 'machine', pool)]
            rock = Route('test', 'mined', basalt)
            self.assertNotIn(fluid, closure(unpack(jar, registry) + available + [rock]))
            jar.writestr('data/mhera/chemical_reaction/pahoehoe_lava_from_basalt.json', json.dumps(recipe))
            routes = unpack(jar, registry)
        self.assertNotIn(fluid, closure(routes + available))
        self.assertNotIn(fluid, closure(routes + [rock]))
        self.assertIn(('device', 'chemical_reaction/pahoehoe_lava_from_basalt'),
                      closure(routes + available + [rock])[fluid])


class ReleaseJarDiscoveryTests(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)
        (self.root / 'mods').mkdir()

    def touch(self, name):
        result = self.root / 'mods' / name
        result.touch()
        return result

    def test_old_and_current_versions_are_discovered_without_the_qa_fixture(self):
        for version in ('0.1.0', '1.0.0'):
            for loader, target in (('forge', '1.19.2'), ('neoforge', '26.2')):
                with self.subTest(version=version, loader=loader):
                    production = self.touch(f'mhera-{loader}-{target}-{version}.jar')
                    fixture = self.touch(f'mhera-{loader}-{target}-{version}-qa.jar')
                    sources = self.touch(f'mhera-{loader}-{target}-{version}-sources.jar')
                    javadoc = self.touch(f'mhera-{loader}-{target}-{version}-javadoc.jar')
                    directory = self.root / 'mods' / f'mhera-{loader}-{target}-directory.jar'
                    directory.mkdir()
                    self.assertEqual(production, find_production_jar(self.root))
                    production.unlink()
                    fixture.unlink()
                    sources.unlink()
                    javadoc.unlink()
                    directory.rmdir()

    def test_missing_and_ambiguous_installs_fail_with_diagnostics(self):
        self.touch('another-mod-1.0.0.jar')
        with self.assertRaisesRegex(ValueError, 'found 0'):
            find_production_jar(self.root)
        self.touch('mhera-forge-1.19.2-0.1.0.jar')
        self.touch('mhera-forge-1.19.2-1.0.0.jar')
        with self.assertRaisesRegex(ValueError, 'found 2'):
            find_production_jar(self.root)
