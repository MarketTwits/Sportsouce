"""Validate the local iOS toolchain without emitting application settings."""
import json
import os
import platform
import re
import subprocess
import sys
from pathlib import Path
from urllib.parse import urlsplit

from ios_config import bundle_ids


def require(ok, message):
    if not ok:
        raise SystemExit("error: " + message)


def command(*args):
    return subprocess.check_output(args, text=True).strip()


def property_value(path, key):
    if not path.is_file():
        return ""
    matches = re.findall(r"^[ \t]*" + re.escape(key) + r"(?:[ \t]*[:=][ \t]*|[ \t]+)(.*)$",
                         path.read_text(encoding="latin-1"), re.MULTILINE)
    return matches[-1].strip() if matches else ""


def validate_links(settings, website):
    option = settings.get("SPORTSAUCE_UNIVERSAL_LINKS", "NO")
    require(option in ("YES", "NO"), "Universal Links must be YES or NO")
    enabled = option == "YES" and settings.get("PLATFORM_NAME") == "iphoneos"
    expected = "Config/Website.entitlements" if enabled else ""
    require(settings.get("CODE_SIGN_ENTITLEMENTS", "") == expected,
            "Check the selected Associated Domains entitlement")
    if enabled:
        try:
            url = urlsplit(website)
            valid = (url.scheme == "https" and url.hostname and url.hostname == settings.get("SPORTSAUCE_LINK_HOST")
                     and url.port in (None, 443) and url.username is None and url.password is None
                     and url.path in ("", "/") and not url.query and not url.fragment)
        except ValueError:
            valid = False
        require(valid, "Universal Links host does not match the selected HTTPS website")


def validate_project():
    try:
        ids = bundle_ids()
    except ValueError as error:
        raise SystemExit(f"error: {error}")
    if os.getenv("TARGET_NAME") == "SportSauce":
        env = os.getenv("SPORTSAUCE_ENV")
        require(env in ids and os.getenv("PRODUCT_BUNDLE_IDENTIFIER") == ids[env],
                "Bundle ID does not match the selected environment")
        path = Path("secrets.dev.properties" if env == "dev" else "secrets.properties")
        validate_links(os.environ, property_value(path, "com.sportsauce.website"))
    require(platform.machine() == "arm64", "SportSauce iOS requires Apple Silicon (arm64)")
    require((Path(os.environ["JAVA_HOME"]) / "bin/javac").is_file(), "Missing javac in JDK 21")
    sdk = property_value(Path("local.properties"), "sdk.dir") or os.getenv("ANDROID_HOME") or os.getenv("ANDROID_SDK_ROOT")
    require(sdk and (Path(sdk.replace(r"\ ", " ")) / "platforms").is_dir(),
            "Set sdk.dir in local.properties or ANDROID_HOME to an installed Android SDK")
    for path in (Path("secrets.dev.properties"), Path("secrets.properties")):
        require(path.is_file(), f"Missing {path}")
        for key in ("com.sportsauce.api.path", "com.sportsauce.website", "com.sportsauce.guest.profile"):
            require(property_value(path, key), f"Missing {key} in {path}")


def select_device():
    print(command("xcodebuild", "-version"), file=sys.stderr)
    print("iOS Simulator SDK", command("xcrun", "--sdk", "iphonesimulator", "--show-sdk-version"), file=sys.stderr)
    data = json.loads(command("xcrun", "simctl", "list", "runtimes", "-j"))
    installed = [r for r in data["runtimes"] if ".iOS-" in r["identifier"]]
    runtimes = {r["identifier"]: r for r in installed if r["isAvailable"]}
    udid = os.getenv("IOS_SIMULATOR_UDID")
    runtime = os.getenv("IOS_RUNTIME")
    model = os.getenv("IOS_MODEL")
    if udid:
        inventory = json.loads(command("xcrun", "simctl", "list", "devices", "available", "-j"))
        matches = [(runtimes[k], d) for k, devices in inventory["devices"].items() if k in runtimes
                   for d in devices if d["udid"].upper() == udid.upper()]
        require(len(matches) == 1, "IOS_SIMULATOR_UDID is not an available iOS simulator")
        selected, device = matches[0]
        options = [d for d in selected["supportedDeviceTypes"] if d["identifier"] == device.get("deviceTypeIdentifier")]
        require(options and options[0]["name"].startswith("iPhone"), "Select an iPhone simulator")
        require(not model or model == options[0]["name"], "IOS_MODEL does not match IOS_SIMULATOR_UDID")
        require(not runtime or runtime == selected["version"], "IOS_RUNTIME does not match IOS_SIMULATOR_UDID")
    else:
        runtime = runtime or "26.5"
        matches = [r for r in runtimes.values() if r["version"] == runtime]
        if not matches:
            for entry in installed:
                if entry["version"] == runtime:
                    reason = entry.get("availabilityError") or "See xcrun simctl list runtimes"
                    raise SystemExit(f"error: iOS {runtime} is installed but unavailable. {reason}")
            raise SystemExit(f"error: Install iOS {runtime} or set IOS_RUNTIME to an available version")
        require(len(matches) == 1, f"Multiple iOS {runtime} runtimes available. Set IOS_SIMULATOR_UDID")
        selected = matches[0]
        phones = [d for d in selected["supportedDeviceTypes"] if d["name"].startswith("iPhone")]
        require(phones, f"No supported iPhone on iOS {runtime}")
        if model:
            options = [d for d in phones if d["name"] == model]
            require(options, f"IOS_MODEL {model} is not available on iOS {runtime}")
        else:
            # Prefer the newest standard size on this runtime, independent of simctl ordering.
            standard = [d for d in phones if re.fullmatch(r"iPhone [0-9]+", d["name"])]
            options = sorted(standard, key=lambda d: int(d["name"].split()[-1]), reverse=True) or phones
    print(f"Selected {options[0]['name']} on {selected['name']} ({selected['buildversion']})", file=sys.stderr)
    print(selected["identifier"], options[0]["identifier"])


if __name__ == "__main__":
    if sys.argv[1:] == ["--simulator"]:
        select_device()
    else:
        validate_project()
