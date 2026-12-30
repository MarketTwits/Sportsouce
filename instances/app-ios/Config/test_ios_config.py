"""Regression tests. Mutate copies, never the active Xcode project or local signing file."""
import json
import shutil
import subprocess
import tempfile
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path
from unittest.mock import patch

import ios_config as ios
from diagnostics import summarize


class MatrixTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory(prefix="iOS contract ")
        self.addCleanup(temp.cleanup)
        self.project = Path(temp.name) / ios.PROJECT.name
        shutil.copytree(ios.PROJECT, self.project, ignore=shutil.ignore_patterns("xcuserdata"))
        self.schemes = self.project / "xcshareddata/xcschemes"

    def test_project(self):
        ios.validate_project(self.project)

    def test_swapped_schemes(self):
        dev = self.schemes / (ios.scheme("dev") + ".xcscheme")
        prod = self.schemes / (ios.scheme("prod") + ".xcscheme")
        shutil.copy(prod, dev)
        with self.assertRaisesRegex(ValueError, "configuration"):
            ios.validate_project(self.project)

    def test_wrong_archive(self):
        dev = self.schemes / (ios.scheme("dev") + ".xcscheme")
        tree = ET.parse(dev)
        tree.find("ArchiveAction").set("buildConfiguration", "Release-Prod")
        tree.write(dev)
        with self.assertRaisesRegex(ValueError, "ArchiveAction"):
            ios.validate_project(self.project)

    def test_missing_ui_target(self):
        path = self.project / "project.pbxproj"
        data = json.loads(subprocess.check_output(["plutil", "-convert", "json", "-o", "-", path]))
        objects = data["objects"]
        objects[data["rootObject"]]["targets"] = [
            key for key in objects[data["rootObject"]]["targets"] if objects[key]["name"] != ios.TESTS]
        path.write_text(json.dumps(data))
        with self.assertRaisesRegex(ValueError, "targets"):
            ios.validate_project(self.project)

    def test_invalid_build_or_test_actions(self):
        prod = self.schemes / (ios.scheme("prod") + ".xcscheme")
        original = prod.read_bytes()
        for attribute in ("buildForTesting", "BlueprintIdentifier", "TestPlans"):
            with self.subTest(attribute=attribute):
                root = ET.fromstring(original)
                if attribute == "TestPlans":
                    ET.SubElement(root.find("TestAction"), attribute)
                elif attribute == "BlueprintIdentifier":
                    root.find("TestAction/MacroExpansion/BuildableReference").set(attribute, "OTHER")
                else:
                    root.find(".//BuildActionEntry").set(attribute, "NO")
                prod.write_bytes(ET.tostring(root))
                with self.assertRaises(ValueError):
                    ios.validate_project(self.project)

    def test_targets_without_intents_can_skip_metadata_extraction(self):
        for target in (ios.TARGET, ios.TESTS):
            for source in (ios.APP / target).rglob("*.swift"):
                with self.subTest(source=source.name):
                    self.assertNotRegex(source.read_text(), r"(?m)^\s*(?:\S+\s+)*import\s+AppIntents\b",
                                        "Restore metadata extraction before adding App Intents")

    def test_effective_settings(self):
        config = ios.configuration("dev", "Debug")
        values = ios.settings(config)
        ios.validate_settings("dev", "Debug", values)
        for target in (ios.TARGET, ios.TESTS):
            for key, wrong in [("IPHONEOS_DEPLOYMENT_TARGET", "18.5"), ("LM_SKIP_METADATA_EXTRACTION", "NO")]:
                with self.subTest(target=target, key=key), patch.dict(values[target], {key: wrong}):
                    with self.assertRaisesRegex(ValueError, key):
                        ios.validate_settings("dev", "Debug", values)
        for key, wrong in [("CURRENT_PROJECT_VERSION", "0"), ("SPORTSAUCE_ENV", "prod"),
                           ("ASSETCATALOG_COMPILER_APPICON_NAME", "AppIcon")]:
            with self.subTest(key=key), patch.dict(values[ios.TARGET], {key: wrong}):
                with self.assertRaisesRegex(ValueError, key):
                    ios.validate_settings("dev", "Debug", values)

    def test_release_settings(self):
        values = ios.settings(ios.configuration("prod", "Release"))
        ios.validate_settings("prod", "Release", values)
        for key, wrong in [("ENABLE_TESTABILITY", "YES"), ("DEBUG_INFORMATION_FORMAT", "dwarf"),
                           ("SWIFT_OPTIMIZATION_LEVEL", "-Onone"), ("SWIFT_COMPILATION_MODE", "singlefile"),
                           ("TARGETED_DEVICE_FAMILY", "1,2"), ("SKIP_INSTALL", "YES"),
                           ("DEAD_CODE_STRIPPING", "NO"), ("SWIFT_ACTIVE_COMPILATION_CONDITIONS", "SPORTSAUCE_FIXTURES")]:
            with self.subTest(key=key), patch.dict(values[ios.TARGET], {key: wrong}):
                with self.assertRaises(ValueError):
                    ios.validate_settings("prod", "Release", values)

    def test_same_id(self):
        with patch.object(ios, "settings", return_value={}), \
                patch.object(ios, "validate_settings", return_value="example.same"), \
                self.assertRaisesRegex(ValueError, "different Bundle IDs"):
            ios.check_matrix()

    def test_local_signing(self):
        local = self.project.parent / "Local.xcconfig"
        local.write_text("DEVELOPMENT_TEAM = example\nSPORTSAUCE_JAVA_HOME = /example\n")
        self.assertEqual(ios.bundle_ids(local), {"dev": ios.DEFAULT_ID + ".dev", "prod": ios.DEFAULT_ID})
        local.write_text("SPORTSAUCE_BUNDLE_ID_BASE = example.custom\n")
        self.assertEqual(ios.bundle_ids(local), {"dev": "example.custom.dev", "prod": "example.custom"})
        local.write_text("SPORTSAUCE_DEV_BUNDLE_ID = example.dev\nSPORTSAUCE_PROD_BUNDLE_ID = example.prod")
        self.assertEqual(ios.bundle_ids(local), {"dev": "example.dev", "prod": "example.prod"})

    def test_fail_closed_on_invalid_or_legacy_overrides(self):
        local = self.project.parent / "Local.xcconfig"
        for value in ("PRODUCT_BUNDLE_IDENTIFIER = example.$(SPORTSAUCE_ENV)",
                      "PRODUCT_BUNDLE_IDENTIFIER = example.same",
                      "SPORTSAUCE_BUNDLE_ID_BASE = invalid value",
                      "SPORTSAUCE_PROD_BUNDLE_ID = example.prod",
                      "SPORTSAUCE_DEV_BUNDLE_ID = org.same\nSPORTSAUCE_PROD_BUNDLE_ID = org.SAME"):
            local.write_text(value)
            with self.subTest(value=value), self.assertRaises(ValueError):
                ios.bundle_ids(local)

    def test_no_tests(self):
        log = self.project.parent / "empty.log"
        log.write_text("** TEST SUCCEEDED **\n")
        result = subprocess.run(["python3", ios.APP / "Config/check-tests.py", log, "quick", "Debug"],
                                capture_output=True, text=True)
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("Missing passing tests", result.stderr)

    def test_summary_does_not_copy_assertion_or_path(self):
        log = self.project.parent / "failure.log"
        log.write_text("start\n/private/home/App.swift:42: error: https://example.invalid/?key=private\n"
                       "error: next failure\nTest Case '-[Example.Tests testGuard]' failed (0.01 seconds).")
        with patch("sys.stderr"):
            summarize(log)
        self.assertEqual(log.with_suffix(".summary.txt").read_text(),
                         "First error at line 2 (App.swift:42)\ntestGuard failed\n")


if __name__ == "__main__":
    unittest.main()
