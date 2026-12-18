#!/usr/bin/env python3
"""Verify the actual APK identity consumed by the GitHub updater."""
import argparse
from pathlib import Path
import re
import subprocess


def verify(aapt: str, apk: Path, version: str, build: str, *, dev: bool = False) -> None:
    if not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+", version) or not re.fullmatch(r"[1-9][0-9]*", build):
        raise ValueError("Invalid expected version")
    package_name = "com.markettwits.sportsouce" + (".dev" if dev else "")
    version_name = version + ("-dev" if dev else "")
    if apk.name != f"Sportsauce-{version_name}-{build}.apk" or not apk.is_file():
        raise ValueError("Unexpected or missing GitHub APK")
    result = subprocess.run([aapt, "dump", "badging", str(apk)], capture_output=True, text=True, check=True)
    package_lines = [line for line in result.stdout.splitlines() if line.startswith("package: ")]
    if len(package_lines) != 1:
        raise ValueError("Expected exactly one APK package declaration")
    attributes = re.findall(r"([A-Za-z][A-Za-z0-9]*)='([^']*)'", package_lines[0])
    names = [name for name, _ in attributes]
    if len(names) != len(set(names)):
        raise ValueError("Duplicate APK package attribute")
    values = dict(attributes)
    if (values.get("name") != package_name or values.get("versionCode") != build
            or values.get("versionName") != version_name):
        raise ValueError("APK package identity does not match release version")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--aapt", required=True)
    parser.add_argument("--apk", required=True, type=Path)
    parser.add_argument("--version", required=True)
    parser.add_argument("--build", required=True)
    parser.add_argument("--dev", action="store_true")
    args = parser.parse_args()
    verify(args.aapt, args.apk, args.version, args.build, dev=args.dev)


if __name__ == "__main__":
    main()
