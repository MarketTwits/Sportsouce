import tempfile
import unittest
from pathlib import Path

from sync_ios_versions import render, sync


class SyncVersionsTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.catalog = Path(directory.name) / "versions.toml"
        self.output = Path(directory.name) / "Versions.xcconfig"

    def write_catalog(self, name="1.0.0", dev="1", prod="2"):
        self.catalog.write_text(f'[versions]\nversionName="{name}"\n'
                                f'devVersionCode="{dev}"\nversionCode="{prod}"\n')

    def test_only_selected_value_changes(self):
        self.write_catalog()
        baseline = render(self.catalog).splitlines()
        for index, field, value in [(1, "name", "1.0.1"), (2, "dev", "2"), (3, "prod", "1")]:
            with self.subTest(field=field):
                self.write_catalog(**{field: value})
                lines = render(self.catalog).splitlines()
                self.assertEqual(len(lines), 4)
                self.assertEqual([i for i in range(4) if lines[i] != baseline[i]], [index])
                self.assertTrue(lines[index].endswith(" = " + value))

    def test_check_is_read_only_and_write_idempotent(self):
        self.write_catalog()
        with self.assertRaisesRegex(ValueError, "--write"):
            sync(self.catalog, self.output)
        self.assertFalse(self.output.exists())
        sync(self.catalog, self.output, True)
        stamp = self.output.stat().st_mtime_ns
        sync(self.catalog, self.output, True)
        self.assertEqual(stamp, self.output.stat().st_mtime_ns)
        sync(self.catalog, self.output)
        self.write_catalog(dev="123")
        with self.assertRaisesRegex(ValueError, "--write"):
            sync(self.catalog, self.output)
        self.assertNotIn("123", self.output.read_text())

    def test_invalid_values_do_not_replace_existing_file(self):
        self.output.write_text("last good")
        for code in ["0", "012", "65536", "abc", ""]:
            for key in ["prod", "dev"]:
                self.write_catalog(**{key: code})
                with self.assertRaises(ValueError):
                    sync(self.catalog, self.output, True)
        self.write_catalog(name="1.0-dev")
        with self.assertRaises(ValueError):
            sync(self.catalog, self.output, True)
        self.catalog.write_text('[versions]\nversionName = "1.0.0"\nversionCode = "5"\n')
        with self.assertRaises(ValueError):
            sync(self.catalog, self.output, True)
        self.assertEqual("last good", self.output.read_text())
