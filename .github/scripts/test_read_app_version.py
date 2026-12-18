from pathlib import Path
import tempfile
import unittest

from read_app_version import read_version


class AppVersionTest(unittest.TestCase):
    def test_build_numbers_are_independent_and_can_coincide(self):
        with tempfile.TemporaryDirectory() as directory:
            catalog = Path(directory) / "libs.versions.toml"
            for prod, dev in (("100", "100"), ("101", "100"), ("101", "65535")):
                catalog.write_text(
                    f'[versions]\nversionName = "2.1.0"\nversionCode = "{prod}"\ndevVersionCode = "{dev}"\n'
                )
                self.assertEqual(("2.1.0", prod), read_version("prod", catalog))
                self.assertEqual(("2.1.0", dev), read_version("dev", catalog))

    def test_missing_or_invalid_number_never_uses_the_other_environment(self):
        with tempfile.TemporaryDirectory() as directory:
            catalog = Path(directory) / "libs.versions.toml"
            for environment, key, other in (("dev", "devVersionCode", "versionCode"),
                                            ("prod", "versionCode", "devVersionCode")):
                for code in (None, "0", "012", "65536", "abc"):
                    with self.subTest(environment=environment, code=code):
                        catalog.write_text(
                            f'[versions]\nversionName = "2.1.0"\n{other} = "123"\n'
                            + (f'{key} = "{code}"\n' if code is not None else "")
                        )
                        with self.assertRaisesRegex(ValueError, key):
                            read_version(environment, catalog)

    def test_unknown_environment_is_rejected(self):
        with self.assertRaises(ValueError):
            read_version("preview")
