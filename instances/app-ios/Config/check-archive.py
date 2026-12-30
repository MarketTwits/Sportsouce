"""Inspect the unsigned .xcarchive, including the actual Mach-O and its debug symbols."""
import subprocess
import sys
from pathlib import Path

from bundle_checks import arm64_uuid, check_contents, check_metadata, plist
from ios_config import TARGET, require


def uuid(binary):
    require(binary.is_file(), f"Missing {binary.name} binary or debug symbols")
    return arm64_uuid(subprocess.check_output(["xcrun", "dwarfdump", "--uuid", binary], text=True))


def main(archive):
    products = archive / "Products"
    app = products / "Applications" / (TARGET + ".app")
    require(list(products.rglob("*.app")) == [app], "Expected exactly one app in archive")
    check_metadata(plist(archive / "Info.plist"), plist(app / "Info.plist"))
    check_contents(app)
    symbols = archive / "dSYMs" / (app.name + ".dSYM") / "Contents/Resources/DWARF" / TARGET
    require(uuid(app / TARGET) == uuid(symbols), "The archived dSYM does not match the executable")
    print("OK: Prod archive metadata, bundle contents and matching arm64 dSYM")


if __name__ == "__main__":
    try:
        main(Path(sys.argv[1]))
    except (OSError, ValueError, subprocess.SubprocessError) as error:
        raise SystemExit(f"error: {error}")
