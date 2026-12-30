"""Materialize the release catalog for Xcode before it resolves project settings."""
import argparse
from pathlib import Path

from read_app_version import CATALOG, read_version

OUTPUT = CATALOG.parents[1] / "instances/app-ios/Config/Versions.xcconfig"


def render(catalog=CATALOG):
    name, dev = read_version("dev", catalog)
    _, prod = read_version("prod", catalog)
    return (
        "// Generated from gradle/libs.versions.toml. Run python3 .github/scripts/sync_ios_versions.py --write\n"
        f"MARKETING_VERSION = {name}\n"
        f"SPORTSAUCE_DEV_BUILD = {dev}\n"
        f"SPORTSAUCE_PROD_BUILD = {prod}\n"
    )


def sync(catalog, output, write=False):
    expected = render(catalog)
    if output.is_file() and output.read_text() == expected:
        return
    if not write:
        raise ValueError("Stale Versions.xcconfig. Run python3 .github/scripts/sync_ios_versions.py --write")
    output.write_text(expected)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    action = parser.add_mutually_exclusive_group(required=True)
    action.add_argument("--check", action="store_true")
    action.add_argument("--write", action="store_true")
    args = parser.parse_args()
    try:
        sync(CATALOG, OUTPUT, args.write)
    except (OSError, KeyError, ValueError) as error:
        raise SystemExit(f"error: {error}")
    print("OK: iOS versions match gradle/libs.versions.toml")
