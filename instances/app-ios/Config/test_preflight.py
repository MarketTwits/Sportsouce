"""Verify exact simulator selection without requiring a local Xcode installation."""
import io
import json
import os
import unittest
from contextlib import redirect_stderr, redirect_stdout
from unittest.mock import patch

import preflight


class WebsiteTest(unittest.TestCase):
    def test_device_opt_in_is_limited_to_the_selected_host(self):
        settings = dict(PLATFORM_NAME="iphoneos", SPORTSAUCE_UNIVERSAL_LINKS="YES",
                        CODE_SIGN_ENTITLEMENTS="Config/Website.entitlements", SPORTSAUCE_LINK_HOST="dev.example")
        preflight.validate_links(settings, "https://dev.example/")
        for value in ("http://dev.example", "https://prod.example", "https://guest@dev.example",
                      "https://dev.example:8443", "https://dev.example/base", "https://dev.example:bad"):
            with self.subTest(value=value), self.assertRaises(SystemExit):
                preflight.validate_links(settings, value)
        for override in (dict(SPORTSAUCE_UNIVERSAL_LINKS="NO"), dict(PLATFORM_NAME="iphonesimulator"),
                         dict(CODE_SIGN_ENTITLEMENTS=""), dict(SPORTSAUCE_UNIVERSAL_LINKS="enabled")):
            with self.subTest(override=override), self.assertRaises(SystemExit):
                preflight.validate_links({**settings, **override}, "https://dev.example")
        preflight.validate_links(dict(PLATFORM_NAME="iphonesimulator"), "https://dev.example")


class SimulatorSelectionTest(unittest.TestCase):
    def setUp(self):
        self.output = io.StringIO()
        self.runtime = {
            "identifier": "com.apple.CoreSimulator.SimRuntime.iOS-15-0",
            "name": "iOS 15.0", "version": "15.0", "buildversion": "19A339",
            "isAvailable": True,
            "supportedDeviceTypes": [{"name": "iPhone 13", "identifier": "iPhone-13"}],
        }

    def select(self, *runtimes, model="iPhone 13"):
        inventory = json.dumps({"runtimes": runtimes})
        with patch.dict(os.environ, {"IOS_RUNTIME": "15.0", "IOS_MODEL": model}, clear=True), \
                patch.object(preflight, "command", side_effect=["Xcode", "26.5", inventory]), \
                redirect_stdout(self.output), redirect_stderr(io.StringIO()):
            preflight.select_device()

    def test_unavailable_reports_host_limit_without_fallback(self):
        other = dict(self.runtime, identifier="com.apple.CoreSimulator.SimRuntime.iOS-26-5", version="26.5")
        unavailable = dict(self.runtime, isAvailable=False, availabilityError="Unsupported host")
        with self.assertRaisesRegex(SystemExit, "installed but unavailable.*Unsupported host"):
            self.select(unavailable, other)
        self.assertEqual(self.output.getvalue(), "")

    def test_absent_reports_installation(self):
        with self.assertRaisesRegex(SystemExit, "Install iOS 15.0"):
            self.select()

    def test_available_build_wins_over_unavailable_build(self):
        self.select(dict(self.runtime, isAvailable=False, identifier=self.runtime["identifier"] + "-old"),
                    self.runtime)
        self.assertEqual(self.output.getvalue(), self.runtime["identifier"] + " iPhone-13\n")

    def test_auto_selection_uses_the_newest_standard_phone_on_that_runtime(self):
        devices = [{"name": "iPad", "identifier": "iPad"},
                   {"name": "iPhone 8", "identifier": "iPhone-8"},
                   {"name": "iPhone 13 Pro", "identifier": "iPhone-13-Pro"}]
        self.select(dict(self.runtime, supportedDeviceTypes=devices + self.runtime["supportedDeviceTypes"]), model="")
        self.assertEqual(self.output.getvalue(), self.runtime["identifier"] + " iPhone-13\n")

    def test_auto_selection_also_works_without_a_numbered_model(self):
        devices = [{"name": "iPhone SE", "identifier": "SE"}]
        self.select(dict(self.runtime, supportedDeviceTypes=devices), model="")
        self.assertEqual(self.output.getvalue(), self.runtime["identifier"] + " SE\n")

    def test_incompatible_explicit_model_never_falls_back(self):
        with self.assertRaisesRegex(SystemExit, "iPhone 17 is not available"):
            self.select(self.runtime, model="iPhone 17")

    def test_auto_selection_rejects_an_ipad_only_runtime(self):
        with self.assertRaisesRegex(SystemExit, "No supported iPhone"):
            self.select(dict(self.runtime, supportedDeviceTypes=[{"name": "iPad"}]), model="")
