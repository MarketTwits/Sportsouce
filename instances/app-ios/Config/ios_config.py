"""The iOS build matrix. Never print raw Xcode settings or developer overrides."""
import json
import re
import subprocess
import xml.etree.ElementTree as ET
from pathlib import Path

APP = Path(__file__).resolve().parents[1]
PROJECT = APP / "SportSauce.xcodeproj"
CATALOG = APP.parents[1] / "gradle/libs.versions.toml"
TARGET = "SportSauce"
TESTS = "SportSauceUITests"
ENVIRONMENTS = ("dev", "prod")
MODES = ("Debug", "Release")
DEFAULT_ID = "com.markettwits.sportsouce.ios"


def require(ok, message):
    if not ok:
        raise ValueError(message)


def scheme(env):
    require(env in ENVIRONMENTS, "Expected dev or prod")
    return "iOS " + env.title()


def bundle_ids(local=APP / "Config/Local.xcconfig"):
    """Keep local installs stable, even if an old Prod ID had a .prod suffix."""
    overrides = {}
    if local.is_file():
        for line in local.read_text().splitlines():
            key, _, value = line.partition("//")[0].partition("=")
            key = key.strip()
            require(not key.startswith("PRODUCT_BUNDLE_IDENTIFIER"),
                    "Local.xcconfig: migrate PRODUCT_BUNDLE_IDENTIFIER to two existing "
                    "SPORTSAUCE_DEV_BUNDLE_ID and SPORTSAUCE_PROD_BUNDLE_ID values before installing")
            if key in ("SPORTSAUCE_BUNDLE_ID_BASE", "SPORTSAUCE_DEV_BUNDLE_ID", "SPORTSAUCE_PROD_BUNDLE_ID"):
                require(key not in overrides and re.fullmatch(r"[a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)+", value.strip()),
                        f"Local.xcconfig: expected one literal identifier for {key}")
                overrides[key] = value.strip()
    base = overrides.pop("SPORTSAUCE_BUNDLE_ID_BASE", None)
    if overrides:
        require(not base and len(overrides) == 2,
                "Local.xcconfig: set one base OR both Dev and Prod Bundle IDs")
        ids = {env: overrides[f"SPORTSAUCE_{env.upper()}_BUNDLE_ID"] for env in ENVIRONMENTS}
    else:
        ids = {"dev": (base or DEFAULT_ID) + ".dev", "prod": base or DEFAULT_ID}
    require(ids["dev"].lower() != ids["prod"].lower(), "Dev and Prod must use different Bundle IDs")
    return ids


def configuration(env, mode):
    require(env in ENVIRONMENTS and mode in MODES, "Unknown iOS environment or build type")
    return f"{mode}-{env.title()}"


def version(env):
    # The system Python used by Xcode can be 3.9 (no tomllib).
    values = {}
    catalog = CATALOG.read_text()
    for key in ("versionName", "devVersionCode" if env == "dev" else "versionCode"):
        matches = re.findall(rf'^{key}\s*=\s*"([^"]+)"', catalog, re.M)
        require(len(matches) == 1, f"Check {key} in {CATALOG.name}")
        values[key] = matches[0]
    return tuple(values.values())


def display_name(env):
    return "Спорт Союз Дев" if env == "dev" else "Спорт Союз"


def icon_name(env):
    return "AppIconDev" if env == "dev" else "AppIcon"


def validate_scheme(path, env, targets):
    root = ET.parse(path).getroot()
    for action in ("Test", "Launch", "Analyze", "Profile", "Archive"):
        node = root.find(action + "Action")
        mode = "Release" if action in ("Profile", "Archive") else "Debug"
        require(node is not None and node.get("buildConfiguration") == configuration(env, mode),
                f"{path.name}: wrong {action}Action configuration")
    entries = root.findall("BuildAction/BuildActionEntries/BuildActionEntry")
    require(len(entries) == 1 and all(entries[0].get("buildFor" + action) == "YES"
            for action in ("Testing", "Running", "Profiling", "Archiving", "Analyzing")),
            f"{path.name}: BuildAction")
    tests = root.findall("TestAction/Testables/TestableReference")
    require(root.find("TestAction/TestPlans") is None and len(tests) == int(env == "dev")
            and all(t.get("skipped") == "NO" for t in tests),
            f"{path.name}: expected UI tests only in Dev")
    refs = [(entries[0], TARGET), (root.find("LaunchAction/BuildableProductRunnable"), TARGET),
            (root.find("TestAction/MacroExpansion"), TARGET),
            (root.find("ProfileAction/BuildableProductRunnable"), TARGET)]
    refs.extend((t, TESTS) for t in tests)
    for parent, target in refs:
        ref = parent.find("BuildableReference") if parent is not None else None
        product = target + (".app" if target == TARGET else ".xctest")
        require(ref is not None and ref.get("BlueprintIdentifier") == targets[target]
                and ref.get("BlueprintName") == target and ref.get("BuildableName") == product
                and ref.get("ReferencedContainer") == "container:" + PROJECT.name,
                f"{path.name}: invalid reference to {target}")


def validate_project(project=PROJECT):
    data = json.loads(subprocess.check_output(
        ["plutil", "-convert", "json", "-o", "-", project / "project.pbxproj"]))
    objects = data["objects"]
    root = objects[data["rootObject"]]
    targets = {objects[key]["name"]: key for key in root["targets"]}
    require(set(targets) == {TARGET, TESTS}, "Expected app and UI test targets")
    configs = {configuration(env, mode) for env in ENVIRONMENTS for mode in MODES}
    for owner in [root, *(objects[key] for key in targets.values())]:
        group = objects[owner["buildConfigurationList"]]
        names = [objects[key]["name"] for key in group["buildConfigurations"]]
        require(group["defaultConfigurationName"] == "Debug-Dev", "Default must be Debug-Dev")
        require(set(names) == configs and len(names) == len(configs),
                f"{owner.get('name', 'Project')}: invalid configurations")
    folder = project / "xcshareddata/xcschemes"
    require({path.stem for path in folder.glob("*.xcscheme")} == {scheme(e) for e in ENVIRONMENTS},
            "Unexpected shared schemes")
    for env in ENVIRONMENTS:
        validate_scheme(folder / (scheme(env) + ".xcscheme"), env, targets)


def settings(config):
    # Query both targets in a single process. No dependency resolution or Gradle phase.
    result = subprocess.run(["xcodebuild", "-project", PROJECT, "-alltargets", "-configuration", config,
                             "-sdk", "iphonesimulator", "-showBuildSettings", "-json"],
                            capture_output=True, timeout=90)
    require(result.returncode == 0, f"{config}: cannot read Xcode settings")
    targets = {item["target"]: item["buildSettings"] for item in json.loads(result.stdout)}
    require({TARGET, TESTS} <= targets.keys(), f"{config}: missing Xcode target")
    return targets


def validate_settings(env, mode, targets):
    config = configuration(env, mode)
    name, number = version(env)
    app = targets[TARGET]
    for target in (TARGET, TESTS):
        values = targets[target]
        common = dict(CONFIGURATION=config, ARCHS="arm64", IPHONEOS_DEPLOYMENT_TARGET="15.0",
                      SWIFT_VERSION="5.0", PRODUCT_NAME=target, LM_SKIP_METADATA_EXTRACTION="YES")
        for key, value in common.items():
            require(values.get(key) == value, f"{config} {target}: check {key}")
        debug = "DEBUG" in values.get("SWIFT_ACTIVE_COMPILATION_CONDITIONS", "").split()
        require(debug == (mode == "Debug"), f"{config} {target}: Swift DEBUG mismatch")
    require(targets[TESTS].get("TEST_TARGET_NAME") == TARGET, f"{config}: TEST_TARGET_NAME")
    expected = dict(SPORTSAUCE_ENV=env, KOTLIN_FRAMEWORK_BUILD_TYPE=mode, SKIP_INSTALL="NO",
                    TARGETED_DEVICE_FAMILY="1", DEAD_CODE_STRIPPING="YES",
                    MARKETING_VERSION=name, CURRENT_PROJECT_VERSION=number,
                    APP_DISPLAY_NAME=display_name(env), ASSETCATALOG_COMPILER_APPICON_NAME=icon_name(env))
    if mode == "Release":
        expected.update(ENABLE_TESTABILITY="NO", DEBUG_INFORMATION_FORMAT="dwarf-with-dsym",
                        SWIFT_OPTIMIZATION_LEVEL="-O", SWIFT_COMPILATION_MODE="wholemodule")
    require("SPORTSAUCE_FIXTURES" not in app.get("SWIFT_ACTIVE_COMPILATION_CONDITIONS", "").split(),
            f"{config}: fixture tests must not be enabled in the application")
    for key, value in expected.items():
        require(app.get(key) == value, f"{config}: check {key}")
    identifier = app.get("PRODUCT_BUNDLE_IDENTIFIER", "")
    require(identifier and identifier != targets[TESTS].get("PRODUCT_BUNDLE_IDENTIFIER"),
            f"{config}: invalid app Bundle ID")
    return identifier


def check_matrix():
    validate_project()
    expected = bundle_ids()
    ids = {}
    for env in ENVIRONMENTS:
        for mode in MODES:
            config = configuration(env, mode)
            identifier = validate_settings(env, mode, settings(config))
            require(ids.setdefault(env, identifier) == identifier, f"{config}: inconsistent Bundle ID")
            print(f"{scheme(env)} | {config} | {env} | {mode} | {' / '.join(version(env))} | arm64")
    require(ids["dev"].lower() != ids["prod"].lower(), "Dev and Prod must use different Bundle IDs")
    for env in ENVIRONMENTS:
        require(ids[env] == expected[env], f"{env}: unexpected PRODUCT_BUNDLE_IDENTIFIER")
    return ids
