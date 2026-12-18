#!/usr/bin/env python3
"""Write the shared name and environment's build number as GitHub Actions outputs."""
import argparse
from pathlib import Path
import re
import tomllib


CATALOG = Path(__file__).resolve().parents[2] / "gradle/libs.versions.toml"
CODE_KEYS = {"prod": "versionCode", "dev": "devVersionCode"}


def read_version(environment: str, catalog: Path = CATALOG) -> tuple[str, str]:
    if environment not in CODE_KEYS:
        raise ValueError(f"Unknown app environment: {environment}")
    code_key = CODE_KEYS[environment]
    with catalog.open("rb") as source:
        versions = tomllib.load(source)["versions"]
    name, code = versions.get("versionName"), versions.get(code_key)
    if not isinstance(name, str) or not re.fullmatch(r"(?:0|[1-9][0-9]*)(?:\.(?:0|[1-9][0-9]*)){2}", name):
        raise ValueError("versionName must be a major.minor.patch string")
    if not isinstance(code, str) or not re.fullmatch(r"[1-9][0-9]{0,4}", code) or int(code) > 65535:
        raise ValueError(f"{code_key} must be a numeric string between 1 and 65535")
    return name, code


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--environment", choices=CODE_KEYS, required=True)
    args = parser.parse_args()
    try:
        name, code = read_version(args.environment)
    except (OSError, KeyError, ValueError) as error:
        raise SystemExit(f"Unable to read app version: {error}") from error
    print(f"version_name={name}")
    print(f"version_code={code}")
    print(f"release_id={name}.{code}")


if __name__ == "__main__":
    main()
