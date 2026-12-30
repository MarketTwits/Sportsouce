"""Exercise release rejection paths without building, signing or changing local settings."""
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import bundle_checks as checks
import ios_config as ios


class BundleChecks(unittest.TestCase):
    def setUp(self):
        name, code = ios.version("prod")
        identity = dict(CFBundleIdentifier=ios.bundle_ids()["prod"],
                        CFBundleVersion=code, CFBundleShortVersionString=name)
        self.info = dict(identity, CFBundleExecutable=ios.TARGET, CFBundlePackageType="APPL",
                         UIDeviceFamily=[1], CFBundleSupportedPlatforms=["iPhoneOS"], DTPlatformName="iphoneos",
                         DTSDKName="iphoneos26.5", UILaunchScreen={}, SportSauceEnvironment="prod", MinimumOSVersion="15.0")
        self.properties = dict(identity, ApplicationPath=f"Applications/{ios.TARGET}.app", Architectures=["arm64"])
        self.archive = dict(SchemeName=ios.scheme("prod"), ApplicationProperties=self.properties)

    def test_platform(self):
        checks.check_platform(self.info, "IOS")
        for key, wrong in [("CFBundleExecutable", "Other"), ("UIDeviceFamily", [1, 2]),
                           ("DTPlatformName", "iphonesimulator"), ("MinimumOSVersion", "18.5"),
                           ("NSAppTransportSecurity", {"NSAllowsArbitraryLoads": True})]:
            with self.subTest(key=key), self.assertRaises(ValueError):
                checks.check_platform({**self.info, key: wrong}, "IOS")

    def test_archive(self):
        checks.check_metadata(self.archive, self.info)
        for obj, key, wrong in [(self.archive, "SchemeName", ios.scheme("dev")),
                                (self.properties, "ApplicationPath", "Applications/Demo.app"),
                                (self.properties, "Architectures", ["x86_64"]),
                                (self.properties, "CFBundleVersion", "0"),
                                (self.properties, "CFBundleIdentifier", ios.bundle_ids()["dev"]),
                                (self.info, "SportSauceEnvironment", "dev"),
                                (self.info, "DTSDKName", "iphoneos18.5"),
                                (self.info, "DTSDKName", "iphonesimulator26.5")]:
            with self.subTest(key=key), patch.dict(obj, {key: wrong}), self.assertRaises(ValueError):
                checks.check_metadata(self.archive, self.info)

    def test_privacy_reasons(self):
        manifest = checks.plist(ios.APP / "SportSauce/PrivacyInfo.xcprivacy")
        checks.check_privacy(manifest)
        for entry in manifest["NSPrivacyAccessedAPITypes"]:
            with patch.dict(entry, NSPrivacyAccessedAPITypeReasons=[]), self.assertRaises(ValueError):
                checks.check_privacy(manifest)

    def test_privacy_rejects_malformed_and_duplicate_entries(self):
        manifest = checks.plist(ios.APP / "SportSauce/PrivacyInfo.xcprivacy")
        entries = manifest["NSPrivacyAccessedAPITypes"]
        for value in (None, {}, "", entries + [entries[0]], entries + [None]):
            with self.subTest(value=value), self.assertRaises(ValueError):
                checks.check_privacy({"NSPrivacyAccessedAPITypes": value})
        for entry in entries:
            reasons = entry["NSPrivacyAccessedAPITypeReasons"]
            for value in (dict.fromkeys(reasons), reasons * 2, reasons + [None], reasons + [""]):
                with patch.dict(entry, NSPrivacyAccessedAPITypeReasons=value), self.assertRaises(ValueError):
                    checks.check_privacy(manifest)

    def test_bundle_content(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            checks.check_contents(root)
            for name in ("Debug.xctest", "__preview.dylib", "SportSauce.debug.dylib", "secrets.dev.properties",
                         "server.key", "Local.xcconfig", "Fixtures", "embedded.mobileprovision"):
                path = root / name
                path.touch()
                with self.subTest(name=name), self.assertRaises(ValueError):
                    checks.check_contents(root)
                path.unlink()

    def test_resource_content(self):
        with tempfile.TemporaryDirectory() as folder:
            debug, release = Path(folder) / "d", Path(folder) / "r"
            path = Path("test.ttf")
            for root in (debug, release):
                root.mkdir()
                (root / path).write_bytes(b"abc")
            checks.compare_resources(debug, release, [path])
            (release / path).write_bytes(b"xyz")
            with self.assertRaises(ValueError):
                checks.compare_resources(debug, release, [path])

    def test_debug_symbols(self):
        uuid = "00000000-0000-0000-0000-000000000001"
        line = f"UUID: {uuid} (arm64) /path with spaces"
        self.assertEqual(checks.arm64_uuid(line), uuid)
        for output in ("", line.replace("arm64", "x86_64"), line + "\n" + line):
            with self.assertRaises(ValueError):
                checks.arm64_uuid(output)
