#!/usr/bin/env python3
"""Measure the production Web package and report its compressed payload."""
import argparse
import gzip
import json
from pathlib import Path
import re
import subprocess
import time

DIST = Path("instances/app-browser/build/dist/js/productionExecutable")
WEBPACK_TIME = re.compile(r"webpack [^\s]+ compiled[^\n]*? in (\d+) ms")
RUNNABLE_EXTENSIONS = {".js", ".mjs", ".wasm"}


def build():
    started = time.monotonic()
    command = [
        "./gradlew",
        ":instances:app-browser:jsBrowserDistribution",
        "-Psportsauce.env=prod",
        "--console=plain",
        "--no-configuration-cache",
    ]
    with subprocess.Popen(command, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True) as process:
        lines = []
        for line in process.stdout:
            print(line, end="", flush=True)
            lines.append(line)
        if process.wait():
            raise SystemExit(process.returncode)
    return "".join(lines), round(time.monotonic() - started, 2)


def measure(distribution, log, build_seconds):
    if not (distribution / "index.html").is_file():
        raise SystemExit(f"Web distribution missing: {distribution}")

    assets = []
    for path in sorted(distribution.iterdir()):
        if path.is_file() and path.suffix in RUNNABLE_EXTENSIONS:
            content = path.read_bytes()
            assets.append({
                "name": path.name,
                "bytes": len(content),
                "gzipBytes": len(gzip.compress(content, compresslevel=6, mtime=0)),
            })
    if not any(item["name"].endswith(".js") for item in assets) or not any(
        item["name"].endswith(".wasm") for item in assets
    ):
        raise SystemExit(f"Expected JavaScript and Wasm assets in {distribution}")

    webpack_times = WEBPACK_TIME.findall(log)
    return {
        "buildSeconds": build_seconds,
        "webpackSeconds": int(webpack_times[-1]) / 1000 if webpack_times else None,
        "webpackTask": next((line.split("jsBrowserProductionWebpack", 1)[1].strip() or "EXECUTED"
                            for line in log.splitlines()
                            if line.startswith("> Task ") and "jsBrowserProductionWebpack" in line), None),
        "sourceMapRewriteWarning": "Cannot rewrite paths in JavaScript source maps" in log,
        "assets": assets,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument("--build", action="store_true", help="Run the same Gradle command as Web publishing")
    source.add_argument("--build-log", type=Path, help="Reuse an existing plain-console Gradle build log")
    parser.add_argument("--distribution", type=Path, default=DIST)
    parser.add_argument("--output", type=Path)
    args = parser.parse_args()
    log, build_seconds = build() if args.build else (args.build_log.read_text(), None)
    report = measure(args.distribution, log, build_seconds)
    rendering = json.dumps(report, indent=2, ensure_ascii=False) + "\n"
    if args.output:
        args.output.write_text(rendering)
    print(rendering, end="")


if __name__ == "__main__":
    main()
