"""Install and test ONLY on the disposable device and source tree made by Fixtures/verify.sh."""
import json
import os
import plistlib
import ssl
import subprocess as sp
import sys
import time
import urllib.request
from pathlib import Path

from snapshot import fixture_config

APP = Path(__file__).resolve().parents[1]
ROOT = APP.parents[1]
WORK = ROOT.parent
sys.path.insert(0, str(APP / "Config"))
from diagnostics import summarize
from ios_config import PROJECT, TESTS, bundle_ids, check_matrix, configuration, require, scheme

DD = WORK / "dd"
PRODUCTS = DD / "Build/Products"
DEVICE = os.environ["IOS_SIMULATOR_UDID"]
PORT = int((WORK / "port").read_text())
LOG = WORK / "requests.log"
OFFLINE = WORK / "offline"


def sim(*args):
    return sp.check_output(["xcrun", "simctl", *args], text=True).strip()


def check_isolation():
    require(ROOT.name == "src" and WORK.name.startswith("ios-fixture.") and
            DD == Path(os.environ["IOS_DERIVED_DATA"]), "Expected a temporary fixture tree")
    devices = json.loads(sim("list", "devices", "booted", "-j"))["devices"]
    require(any(d["udid"] == DEVICE and d["name"] == "SportSauce Fixtures " + WORK.name
                for entries in devices.values() for d in entries), "Expected fixture-owned iPhone")
    for name, env in [("secrets.dev.properties", "dev"), ("secrets.properties", "prod")]:
        require((ROOT / name).read_text() == fixture_config(env, PORT), "Expected loopback URLs only")
    require(not (APP / "Config/Local.xcconfig").exists(), "Do not copy developer overrides")
    context = ssl.create_default_context(cafile=str(WORK / "tls/ca.pem"))
    with urllib.request.urlopen(f"https://127.0.0.1:{PORT}/_health", context=context, timeout=5) as response:
        require(response.status == 200 and response.read() == b"SportSauce fixtures", "Wrong test catalogue")


def xcode(label, *args):
    log = WORK / f"{label}.log"
    started = time.monotonic()
    print(f"Xcode {label} ({log.name})", flush=True)
    with log.open("w") as out:
        result = sp.run(["xcodebuild", "-hideShellScriptEnvironment", "-destination", f"id={DEVICE}", *args],
                        cwd=ROOT, stdout=out, stderr=sp.STDOUT)
    print(f"Duration {label}: {time.monotonic() - started:.1f}s", flush=True)
    if result.returncode:
        summarize(log)
        sp.run(["xcrun", "simctl", "io", DEVICE, "screenshot", WORK / (label + ".png")], capture_output=True)
        raise ValueError(f"{label} failed, see {log}")
    return log


def build(label, env, mode="Debug", runner=False):
    check_isolation()
    config = configuration(env, mode)
    flags = ["SWIFT_ACTIVE_COMPILATION_CONDITIONS=$(inherited) SPORTSAUCE_FIXTURES",
             "build-for-testing"] if runner else ["build"]
    xcode(label, "-project", PROJECT, "-scheme", scheme(env), "-configuration", config,
          "-derivedDataPath", DD, *flags)
    app = PRODUCTS / (config + "-iphonesimulator/SportSauce.app")
    debug = PRODUCTS / configuration(env, "Debug")
    compare = [PRODUCTS / (debug.name + "-iphonesimulator/SportSauce.app")] if mode == "Release" else []
    sp.run([sys.executable, APP / "Config/check-app.py", app, "IOSSIMULATOR", env, *compare], check=True)
    return app


def info(app):
    return plistlib.loads((app / "Info.plist").read_bytes())


def install(app, env):
    check_isolation()
    meta = info(app)
    bundle = bundle_ids()[env]
    require(meta["CFBundleIdentifier"] == bundle and meta["SportSauceEnvironment"] == env and
            meta["CFBundleSupportedPlatforms"] == ["iPhoneSimulator"], "Unexpected app or simulator platform")
    sim("install", DEVICE, app)
    return Path(sim("get_app_container", DEVICE, bundle, "data"))


def run_test(label, app, env, test, install_kind="repeat"):
    # Keep one Dev-built UI runner. Never enable the Prod scheme's Test action.
    check_isolation()
    run, = PRODUCTS.glob(scheme("dev") + "_*.xctestrun")
    settings = plistlib.loads(run.read_bytes())
    target = settings[TESTS]
    original = target["UITargetAppPath"]
    target["UITargetAppPath"] = str(app)
    if "BundleIdentifiersForCrashReportEmphasis" in target:
        target["BundleIdentifiersForCrashReportEmphasis"] = [
            info(app)["CFBundleIdentifier"] if b == bundle_ids()["dev"] else b
            for b in target["BundleIdentifiersForCrashReportEmphasis"]]
    target["DependentProductPaths"] = [str(app) if p == original else p for p in target["DependentProductPaths"]]
    inputs = target["EnvironmentVariables"]
    meta = info(app)
    inputs.update(FIXTURE_ENV=env, FIXTURE_BUILD=meta["CFBundleVersion"],
                  FIXTURE_VERSION=meta["CFBundleShortVersionString"], FIXTURE_INSTALL=install_kind)
    if test == "testOfflineAndRetry":
        inputs.update(FIXTURE_PORT=str(PORT), FIXTURE_KEY=(WORK / "resume-key").read_text())
    spec = PRODUCTS / "fixture.xctestrun"
    spec.write_bytes(plistlib.dumps(settings))
    try:
        log = xcode(label, "-xctestrun", spec, "-parallel-testing-enabled", "NO",
                    "-only-testing:" + TESTS + "/FixtureTests/" + test,
                    "-resultBundlePath", WORK / (label + ".xcresult"), "test-without-building")
        text = log.read_text()
        require(f" {test}]' passed" in text and "Executed 1 test, with 0 failures" in text,
                f"{label}: expected exactly one passing {test}")
        print(f"OK: {label}: 1 XCTest ({test})", flush=True)
    finally:
        spec.unlink(missing_ok=True)
        sp.run(["xcrun", "simctl", "terminate", DEVICE, bundle_ids()[env]], capture_output=True)


def state_files(data, env):
    cache = data / "Library/Caches/SportSauce"
    item = dict(id="item-" + env, code="example", quantity=3, options=[],
                price=dict(currentPrice="100", previousPrice=None, discount=None),
                visual=dict(imageUrl=[], description="test", displayName="Item " + env))
    return {cache / "sportsouce.shop.cart": [dict(item=item, count=1)],
            cache / "sportsouce.start.search": [dict(value="query-" + env)],
            cache / "filterCached": dict(kindOfSport=[], startSeason=[], startStatus=[], city=[],
                                         sorted={"type": "com.markettwits.sportsouce.start.search.filter.domain."
                                                         "StartFilter.Sorted.FirstBefore"})}


def seed(data, env):
    for path, sample in state_files(data, env).items():
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(sample))


def check_state(env, theme=True, catalogue=True):
    bundle = bundle_ids()[env]
    data = Path(sim("get_app_container", DEVICE, bundle, "data"))
    for path, sample in state_files(data, env).items():
        require(json.loads(path.read_bytes()) == sample, f"{env}: changed {path.name}")
    support = data / "Library/Application Support/SportSauce"
    if theme:
        settings = json.loads((support / "sportsouce.settings").read_bytes())
        expected = "DarkTheme" if env == "dev" else "LightTheme"
        require(settings["theme"]["type"].endswith(expected), f"Incorrect {env} theme")
    if catalogue:
        guest = (support / "sportsouce.guest-welcome-v1").read_text()
        require(f"Профиль {env}" in guest and f"/{env}/guest.json" in guest
                and f"/{env}/poster.jpg" in guest, "Unexpected guest source")
        for file in ("sportsouce.review", "sportsouce.starts.recent"):
            content = (data / "Library/Caches/SportSauce" / file).read_text()
            require(f"Тестовый старт {env}" in content and
                    f"Тестовый старт {'prod' if env == 'dev' else 'dev'}" not in content, file)
    # This installation marker is set by KeychainCredentialStore. Never read or log tokens.
    prefs = data / f"Library/Preferences/{bundle}.plist"
    marker = plistlib.loads(prefs.read_bytes()).get(bundle + ".session.initialized") if prefs.exists() else None
    require(marker is True, f"{env}: missing Keychain installation marker")
    return data


def visit(label, app, env, first=False):
    data = install(app, env)
    if first and env == "prod":
        seed(data, env)
    if not first:
        check_state(env)
    previous = len(LOG.read_text().splitlines())
    run_test(label, app, env, "testEnvironment", "first" if first else "repeat")
    check_state(env)
    routes = LOG.read_text().splitlines()[previous:]
    require(f"{env} start" in routes and f"{env} start/42" in routes and
            all(r.startswith(env + " ") for r in routes), f"{label}: missing or cross-environment requests")
    print(f"OK: {label}: {len(routes)} {env} requests, preserved data", flush=True)


def recovery(app):
    data = install(app, "dev")
    seed(data, "dev")
    OFFLINE.touch()
    run_test("offline", app, "dev", "testOfflineAndRetry")
    require(not OFFLINE.exists(), "Retry did not reconnect")
    cache = check_state("dev", theme=False, catalogue=False) / "Library/Caches/SportSauce"
    image = (ROOT / "components/core/ui/src/commonMain/composeResources/drawable/default_start_image.jpeg").read_bytes()
    require(any(p.stat().st_size == len(image) and p.read_bytes() == image
                for p in cache.parent.rglob("*") if p.is_file()), "Missing cached image")
    OFFLINE.touch()
    try:
        run_test("cached", app, "dev", "testCachedFeed")
    finally:
        OFFLINE.unlink(missing_ok=True)
    data = check_state("dev", theme=False, catalogue=False)
    # Only corrupt files on this fresh, owned device.
    settings = data / "Library/Application Support/SportSauce/sportsouce.settings"
    settings.parent.mkdir(parents=True, exist_ok=True)
    settings.write_text('{"theme":')
    (data / "Library/Caches/SportSauce/sportsouce.review").write_text('{"actualStarts":[')
    run_test("recovery", app, "dev", "testCachedFeed")
    # XCTest may reinstall the target. Re-resolve the data directory after each run.
    data = check_state("dev", theme=False, catalogue=False)
    review = data / "Library/Caches/SportSauce/sportsouce.review"
    require(review.is_file() and "Тестовый старт dev" in review.read_text(),
            "The corrupt feed was not replaced")
    require(all(line.startswith("dev ") for line in LOG.read_text().splitlines()),
            "Unexpected requests during Dev recovery")


def session(dev):
    for label, test in (("session", "testSessionAfterRestartAndLogout"),
                        ("phone", "testPhoneSessionBeforeReinstall")):
        previous = len(LOG.read_text().splitlines())
        run_test(label, dev, "dev", test)
        routes = LOG.read_text().splitlines()[previous:]
        require(routes.count("dev session-created") == 1 and "dev authentication" in routes and
                all(r.startswith("dev ") for r in routes), "Expected one Dev session and authenticated profile")
    check_isolation()
    sim("uninstall", DEVICE, bundle_ids()["dev"])
    install(dev, "dev")
    previous = len(LOG.read_text().splitlines())
    run_test("reinstall", dev, "dev", "testGuestAfterReinstall")
    routes = LOG.read_text().splitlines()[previous:]
    require("dev session-created" not in routes and "dev authentication" not in routes and
            all(r.startswith("dev ") for r in routes), "Unexpected session after reinstall")


def environments():
    dev = build("dev1", "dev", runner=True)
    recovery(dev)
    visit("dev1-ui", dev, "dev", True)
    for index, env in enumerate(("prod", "dev", "prod", "dev"), start=2):
        label = f"{env}{index}"
        visit(label + "-ui", build(label, env), env, index == 2)
    require(check_state("dev") != check_state("prod"), "Shared containers")
    release = build("release-prod", "prod", "Release")
    visit("release-prod-ui", release, "prod")
    check_state("dev")
    session(dev)


def upgrade(baseline):
    require(baseline.is_dir() and baseline.suffix == ".app", "Expected a previous Debug-Dev simulator .app")
    debug = build("dev", "dev", runner=True)
    for label, app in [("baseline", baseline), ("debug", debug), ("release", None), ("return", debug)]:
        if app is None:
            app = build("release", "dev", "Release")
        data = install(app, "dev")
        if label == "baseline":
            seed(data, "dev")
        else:
            check_state("dev", catalogue=False)
        run_test("upgrade-" + label, app, "dev", "testInstalledVersion", label)
        check_state("dev", catalogue=False)
        print(f"OK: installed {label} over previous container" if label != "baseline" else "OK: baseline", flush=True)


if __name__ == "__main__":
    try:
        check_isolation()
        check_matrix()
        if sys.argv[1:] == ["--environments"]:
            environments()
        elif len(sys.argv) == 3 and sys.argv[1] == "--upgrade":
            upgrade(Path(sys.argv[2]).resolve())
        else:
            raise ValueError("Expected --environments or --upgrade PREVIOUS.app")
    except (ValueError, KeyError, OSError, sp.SubprocessError) as error:
        raise SystemExit(f"error: {error}")
