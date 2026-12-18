"""Stage a packaged Dev build and metadata for a loopback updater check."""
import argparse
from hashlib import file_digest
import json
from pathlib import Path
import plistlib
import re
import shutil
import subprocess
import sys
import tempfile
from read_app_version import read_version


EXTENSIONS = {
    "android": "apk",
    "macos-arm64": "dmg",
    "macos-x64": "dmg",
    "windows-arm64": "exe",
    "windows-x64": "exe",
}


def read_mac_bundle(package: Path) -> tuple[str, str, str]:
    with tempfile.TemporaryDirectory(prefix="sportsauce-dmg-") as mount:
        subprocess.run(["hdiutil", "attach", "-readonly", "-nobrowse", "-mountpoint", mount, str(package.resolve())],
                       stdout=subprocess.DEVNULL, check=True)
        try:
            plist = Path(mount) / "SportSauce Dev.app/Contents/Info.plist"
            with plist.open("rb") as source:
                info = plistlib.load(source)
            return info["CFBundleIdentifier"], info["CFBundleShortVersionString"], info["CFBundleVersion"]
        finally:
            subprocess.run(["hdiutil", "detach", mount], stdout=subprocess.DEVNULL, check=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("target", choices=EXTENSIONS)
    parser.add_argument("package", type=Path)
    parser.add_argument("--directory", type=Path, default=Path("tmp/dev-update"))
    parser.add_argument("--version", help="major.minor.patch.build for a package from another revision")
    args = parser.parse_args()
    try:
        release_id = args.version or ".".join(read_version("dev"))
    except (OSError, KeyError, ValueError) as error:
        parser.error(f"Unable to read app version: {error}")
    version = re.fullmatch(r"((?:0|[1-9][0-9]*)(?:\.(?:0|[1-9][0-9]*)){2})\.([1-9][0-9]*)", release_id)
    if not version or args.package.suffix != "." + EXTENSIONS[args.target] or not args.package.is_file():
        parser.error("Provide a numeric release version and a package for the selected target.")
    name, code = version.groups()
    if args.target == "android" and args.package.name != f"Sportsauce-{name}-dev-{code}.apk":
        parser.error(f"Expected the original Dev APK for {release_id}. Rebuild it or pass its version with --version.")
    if args.target.startswith("windows-"):
        major, minor, _ = name.split(".")
        if args.package.name != f"SportSauce Dev-{major}.{minor}.{code}.exe":
            parser.error(f"Expected the original Dev EXE for {release_id}. Rebuild it or pass its version with --version.")
    if args.target.startswith("macos-") and sys.platform == "darwin":
        try:
            bundle_id, bundle_version, bundle_build = read_mac_bundle(args.package)
        except (OSError, KeyError, ValueError, subprocess.CalledProcessError) as error:
            parser.error(f"Unable to inspect the Dev DMG: {error}")
        if (bundle_id, bundle_version, bundle_build) != ("com.markettwits.sportsouce.desktop.dev", name, code):
            parser.error(f"DMG contains {bundle_id} {bundle_version}.{bundle_build}, expected Dev {release_id}. "
                         "Rebuild it or pass its version with --version.")

    args.directory.mkdir(parents=True, exist_ok=True)
    file_name = f"Sportsauce-{name}-{code}.{EXTENSIONS[args.target]}"
    with tempfile.TemporaryDirectory(dir=args.directory) as staging:
        package = Path(staging, file_name)
        shutil.copyfile(args.package, package)
        with package.open("rb") as stream:
            digest = file_digest(stream, "sha256").hexdigest()
        manifest = {
            "environment": "dev",
            "target": args.target,
            "version": release_id,
            "sizeBytes": package.stat().st_size,
            "sha256": digest,
        }
        metadata = Path(staging, f"{args.target}.json")
        metadata.write_text(json.dumps(manifest), encoding="utf-8")
        package.replace(args.directory / file_name)
        metadata.replace(args.directory / metadata.name)


if __name__ == "__main__":
    main()
