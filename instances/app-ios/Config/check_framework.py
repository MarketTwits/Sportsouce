"""Verify the deployment target of every object in the static Kotlin framework."""
import hashlib
import re
import subprocess
import sys
import tempfile
from pathlib import Path


ICU_MEMBER = "libicu.icudtl_dat.o"
# Skiko 0.156.1, iosSimulatorArm64 only. No instructions, relocations or other exports.
ICU_SHA256 = "7a39c7cc5872c00f5129192787feb189fb5ee3a7c6e562de6d7b89561c89076d"


def version(value):
    parts = tuple(map(int, value.split(".")))
    return parts + (0,) * (3 - len(parts))


def check_objects(output, platform, target):
    # otool -lv prints one archive(member): header per object, including duplicate names.
    members = re.split(r"^.*\(([^()\n]+)\):$", output, flags=re.MULTILINE)
    if len(members) == 1:
        raise ValueError("No arm64 objects in SportSauceShared")
    rebuild = False
    for name, commands in zip(members[1::2], members[2::2]):
        build = re.search(r"cmd LC_BUILD_VERSION\s+cmdsize \d+\s+platform (\w+)\s+minos ([\d.]+)", commands)
        if not build:
            raise ValueError(f"{name}: missing LC_BUILD_VERSION")
        actual, minimum = build.groups()
        if name == ICU_MEMBER and actual == platform == "IOSSIMULATOR" and minimum == "18.5":
            rebuild = True
            continue
        if actual != platform or version(minimum) > version(target):
            raise ValueError(f"{name}: built for {actual} {minimum}, expected {platform} {target} or earlier")
    return len(members) // 2, rebuild


def simulator_icu(binary, destination, target, rebuild):
    # Only the verified __TEXT,__const payload is reused. Assemble it for the actual
    # simulator target without modifying the framework, Gradle cache or Mach-O metadata.
    with tempfile.TemporaryDirectory() as work:
        # A fixed upstream version needs no extra symbols in the simulator link input.
        source = ".text\n"
        if rebuild:
            original = subprocess.check_output(["xcrun", "ar", "-p", binary, ICU_MEMBER])
            if hashlib.sha256(original).hexdigest() != ICU_SHA256:
                raise ValueError("Unrecognized Skiko ICU object. Recheck the Compose dependency before linking")
            Path(work, "icu.o").write_bytes(original)
            # Keep the upstream data symbol and 16-byte alignment.
            source = """.section __TEXT,__const
.p2align 4
.globl _icudt_skiko78_dat_skiko
_icudt_skiko78_dat_skiko:
.incbin "icu.o", 472, 1893920
"""
        subprocess.run(["xcrun", "--sdk", "iphonesimulator", "clang", "-target",
                        f"arm64-apple-ios{target}-simulator", "-x", "assembler", "-c", "-",
                        "-o", destination], cwd=work, input=source, text=True, check=True)


if __name__ == "__main__":
    binary, sdk, deployment, derived = sys.argv[1:]
    expected = {"iphoneos": "IOS", "iphonesimulator": "IOSSIMULATOR"}[sdk]
    try:
        output = subprocess.check_output(["xcrun", "otool", "-arch", "arm64", "-lv", binary], text=True)
        count, rebuild = check_objects(output, expected, deployment)
        if sdk == "iphonesimulator":
            simulator_icu(binary, Path(derived) / "SportSauceICU.o", deployment, rebuild)
            if rebuild:
                print(f"SportSauceShared: reassembled Skiko ICU data for {expected} {deployment}")
    except (ValueError, subprocess.CalledProcessError) as error:
        raise SystemExit(f"error: SportSauceShared: {error}")
    print(f"SportSauceShared: checked {count} arm64 objects for {expected} {deployment}")
