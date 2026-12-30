"""Rules shared by the simulator, unsigned iPhone build and release archive."""
import plistlib
import re

from ios_config import TARGET, bundle_ids, require, scheme, version


def plist(path):
    with path.open("rb") as stream:
        return plistlib.load(stream)


def check_platform(info, platform):
    expected = {"IOS": "iPhoneOS", "IOSSIMULATOR": "iPhoneSimulator"}[platform]
    require(info.get("CFBundleExecutable") == TARGET and info.get("CFBundlePackageType") == "APPL",
            "Wrong app executable or package type")
    require(info.get("CFBundleSupportedPlatforms") == [expected] and
            info.get("DTPlatformName") == expected.lower(), f"Expected {expected} bundle")
    require(info.get("UIDeviceFamily") == [1], "Expected iPhone target")
    require(info.get("MinimumOSVersion") == "15.0", "Unexpected deployment target")
    require(info.get("UILaunchScreen") is not None, "Missing launch screen")
    require(not info.get("NSAppTransportSecurity"), "Unexpected transport security overrides")


def check_privacy(manifest):
    expected = {"UserDefaults": {"CA92.1"}, "FileTimestamp": {"C617.1", "3B52.1"},
                "SystemBootTime": {"35F9.1"}}
    entries = manifest.get("NSPrivacyAccessedAPITypes") if isinstance(manifest, dict) else None
    require(isinstance(entries, list), "Expected an array of privacy API declarations")
    declared = {}
    for entry in entries:
        require(isinstance(entry, dict), "Invalid privacy declaration")
        name = entry.get("NSPrivacyAccessedAPIType")
        reasons = entry.get("NSPrivacyAccessedAPITypeReasons")
        require(isinstance(name, str) and name.startswith("NSPrivacyAccessedAPICategory") and name not in declared,
                "Missing or duplicate privacy category")
        require(isinstance(reasons, list) and reasons and
                all(isinstance(reason, str) and reason.strip() for reason in reasons) and
                len(set(reasons)) == len(reasons), "Invalid or duplicate privacy API reasons")
        declared[name] = set(reasons)
    for category, reasons in expected.items():
        require(reasons.issubset(declared.get("NSPrivacyAccessedAPICategory" + category, set())),
                "Missing privacy declaration or reason for " + category)


def compare_resources(first, second, paths):
    for path in paths:
        require((first / path).read_bytes() == (second / path).read_bytes(),
                f"Different Debug/Release resource content in {path.name}")


def check_metadata(metadata, info):
    expected = bundle_ids()["prod"]
    name, code = version("prod")
    properties = metadata.get("ApplicationProperties", {})
    require(metadata.get("SchemeName") == scheme("prod"), "Expected Prod archive scheme")
    require(properties.get("ApplicationPath") == f"Applications/{TARGET}.app", "Wrong archive application")
    require(properties.get("Architectures") == ["arm64"], "Wrong archive architectures")
    for key, value in (("CFBundleIdentifier", expected), ("CFBundleVersion", code),
                       ("CFBundleShortVersionString", name)):
        require(properties.get(key) == value and info.get(key) == value, f"Wrong archive {key}")
    require(info.get("SportSauceEnvironment") == "prod", "Expected production app")
    sdk = re.fullmatch(r"iphoneos(\d+)(?:\.\d+)*", info.get("DTSDKName", ""))
    require(sdk and int(sdk[1]) >= 26, "Build the release archive with iOS SDK 26 or newer")


def check_contents(app):
    for entry in app.rglob("*"):
        name = entry.name.lower()
        require(not entry.is_symlink() and
                not name.endswith((".xctest", ".debug.dylib", ".xcconfig", ".properties", ".pem", ".key",
                                   ".p8", ".p12", ".cer", ".mobileprovision")) and
                name not in ("__preview.dylib", "fixtures", "xctest.framework", ".git", "_codesignature"),
                "Unexpected test, debug, signing or private files in the unsigned archive")


def arm64_uuid(output):
    matches = re.findall(r"^UUID: ([0-9a-fA-F-]{36}) \(arm64\) ", output, re.M)
    require(len(matches) == 1, "Expected exactly one arm64 UUID")
    return matches[0].upper()
