#!/usr/bin/env python3
"""Write the app version from the Gradle catalog as GitHub Actions outputs."""
from pathlib import Path
import re
import tomllib


CATALOG = Path(__file__).resolve().parents[2] / "gradle/libs.versions.toml"


def read_version(catalog: Path = CATALOG) -> tuple[str, str]:
    with catalog.open("rb") as source:
        versions = tomllib.load(source)["versions"]
    name, code = versions.get("versionName"), versions.get("versionCode")
    if not isinstance(name, str) or not re.fullmatch(r"(?:0|[1-9][0-9]*)(?:\.(?:0|[1-9][0-9]*)){2}", name):
        raise ValueError("versionName must be a major.minor.patch string")
    if not isinstance(code, str) or not re.fullmatch(r"[1-9][0-9]{0,4}", code) or int(code) > 65535:
        raise ValueError("versionCode must be a numeric string between 1 and 65535")
    return name, code


def main() -> None:
    try:
        name, code = read_version()
    except (OSError, KeyError, ValueError) as error:
        raise SystemExit(f"Unable to read app version: {error}") from error
    print(f"version_name={name}")
    print(f"version_code={code}")
    print(f"release_id={name}.{code}")


if __name__ == "__main__":
    main()
