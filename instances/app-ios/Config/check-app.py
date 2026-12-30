"""Check the bundle built by Xcode, including distinctions not covered by lipo."""
import re
import subprocess
import sys
import os
from pathlib import Path

from bundle_checks import check_platform, check_privacy, compare_resources, plist
from ios_config import bundle_ids, display_name, icon_name, version


def check(ok, message):
    if not ok:
        raise SystemExit(f"error: {message}")


app = Path(sys.argv[1])
platform, env = sys.argv[2:4]
check(platform in ("IOS", "IOSSIMULATOR") and env in ("dev", "prod"), "Unknown platform or environment")
binary = app / "SportSauce"
check(os.access(binary, os.X_OK), f"Missing executable in {app}")
# In Debug the executable can be a launcher with the actual application in a dylib.
for image in (binary, *app.glob("*.dylib")):
    check(subprocess.check_output(["xcrun", "lipo", "-archs", image], text=True).split() == ["arm64"],
          f"{image.name}: expected arm64 only")
    commands = subprocess.check_output(["xcrun", "vtool", "-arch", "arm64", "-show-build", image], text=True)
    check(re.search(rf"^\s*platform {platform}$", commands, re.M), f"{image.name}: expected {platform}")
    check(re.search(r"^\s*minos 15\.0$", commands, re.M), f"{image.name}: expected iOS 15.0 deployment target")
info = plist(app / "Info.plist")
try:
    check_platform(info, platform)
    check_privacy(plist(app / "PrivacyInfo.xcprivacy"))
except ValueError as error:
    raise SystemExit(f"error: {error}")
check(info.get("SportSauceEnvironment") == env, f"Expected {env} in Info.plist")
name, code = version(env)
check(info.get("CFBundleShortVersionString") == name, "Version does not match versionName")
check(info.get("CFBundleVersion") == code, "Build number does not match the version catalog")
try:
    expected = bundle_ids()[env]
except ValueError as error:
    raise SystemExit(f"error: {error}")
check(info.get("CFBundleIdentifier") == expected, "Unexpected Bundle ID")
check(info.get("CFBundleDisplayName") == display_name(env), "Unexpected display name")
for language, label in [("ru", display_name(env)), ("en", "SportSauce Dev" if env == "dev" else "SportSauce")]:
    strings = app / f"{language}.lproj/InfoPlist.strings"
    check(strings.is_file() and plist(strings).get("CFBundleDisplayName") == label,
          f"Missing or incorrect {language} display name")
icon = info.get("CFBundleIcons", {}).get("CFBundlePrimaryIcon", {})
check(icon.get("CFBundleIconName") == icon_name(env), "Unexpected app icon")
check((app / "Assets.car").stat().st_size, "Empty asset catalog")
root = app / "compose-resources"
resources = {p.relative_to(root) for p in root.rglob("*") if p.is_file() and p.stat().st_size}
required = {"default_start_image.jpeg", "im_club_main_image.jpg", "wallet_animation.json",
            "ic_launcher_black_foreground.xml", "ic_launcher_light_foreground.xml",
            "roboto_ofl.txt", "tabler_icons_mit.txt", "vk_icons_mit.txt",
            "rot_left.xml", "rot_right.xml", "restore.xml", "resize.xml", "flip_hor.xml", "flip_ver.xml"}
required.update(f"roboto_{weight}.ttf" for weight in ("regular", "medium", "semibold", "bold", "extrabold"))
missing = required - {p.name for p in resources}
check(not missing, f"Missing or empty Compose resources: {sorted(missing)}")
if len(sys.argv) > 4:
    other = Path(sys.argv[4])
    check(info["CFBundleIdentifier"] == plist(other / "Info.plist")["CFBundleIdentifier"],
          "Debug and Release have different Bundle IDs")
    previous = other / "compose-resources"
    paths = {p.relative_to(previous) for p in previous.rglob("*") if p.is_file() and p.stat().st_size}
    check(resources == paths, f"Debug/Release resource difference: {sorted(paths ^ resources)}")
    try:
        compare_resources(root, previous, resources)
    except ValueError as error:
        raise SystemExit(f"error: {error}")
print(f"{platform} arm64 {env} build {info['CFBundleVersion']}, {len(resources)} resources")
