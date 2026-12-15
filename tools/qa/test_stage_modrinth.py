"""Exercise the CI mirror without contacting third-party servers."""

import hashlib
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch

import stage_modrinth as mirror


class ModrinthMirrorTest(unittest.TestCase):
    def setUp(self):
        folder = TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.repo = Path(folder.name) / "local repo"
        self.cache = Path(folder.name) / "cache"
        self.pin = dict(mirror.read_pins(["1.20.1"])[0], sha256=hashlib.sha256(b"good").hexdigest())
        self.name = f"{self.pin['module']}-{self.pin['version']}.jar"
        self.dest = self.repo / "maven/modrinth" / self.pin["module"] / self.pin["version"] / self.name

    def test_pins_cover_each_platform(self):
        targets = ["1.19.2", "1.20.1", "1.21.1", "26.1.2", "26.2"]
        for target in targets:
            rows = mirror.read_pins([target])
            self.assertEqual(len(rows), 6)
            emi = "TfSvU3a3" if target.startswith("26.") else "emi"
            self.assertEqual({r["module"] for r in rows},
                             {"the-one-probe", "curios", "jade", "jei", "wthit", emi})
            for row in rows:
                self.assertRegex(row["sha256"], r"^[0-9a-f]{64}$")
                self.assertTrue(row["url"].startswith("https://cdn.modrinth.com/data/"))
                self.assertIn(f"/versions/{row['version']}/", row["url"])
        self.assertEqual(len(mirror.read_pins([])), 30)
        with self.assertRaises(ValueError):
            mirror.read_pins(["unknown"])

    @patch.object(mirror, "download")
    def test_verified_cache_needs_no_download(self, download):
        cached = self.cache / self.pin["module"] / self.pin["version"] / "hash" / self.name
        cached.parent.mkdir(parents=True)
        cached.write_bytes(b"good")
        mirror.stage(self.pin, self.repo, self.cache)
        self.assertEqual(self.dest.read_bytes(), b"good")
        cached.unlink()
        mirror.stage(self.pin, self.repo, self.cache)
        download.assert_not_called()

    def test_fallback_after_cdn_failure(self):
        def fetch(url, output):
            if url == self.pin["url"]:
                raise subprocess.CalledProcessError(22, "curl")
            self.assertEqual(url, mirror.MAVEN + "/" + self.dest.relative_to(self.repo).as_posix())
            output.write_bytes(b"good")

        with patch.object(mirror, "download", side_effect=fetch) as download:
            mirror.stage(self.pin, self.repo, self.cache)
        self.assertEqual(download.call_count, 2)
        self.assertEqual(self.dest.read_bytes(), b"good")

    def test_invalid_artifacts_never_published(self):
        def corrupt(url, output):
            output.write_bytes(b"bad")

        with patch.object(mirror, "download", side_effect=corrupt):
            with self.assertRaises(RuntimeError):
                mirror.stage(self.pin, self.repo, self.cache)
        self.assertFalse(self.dest.exists())
