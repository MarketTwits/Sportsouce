"""Check the merged Android manifest for the chosen distribution channel."""
import argparse
import re
import subprocess
from pathlib import Path
from urllib.parse import urlsplit
import xml.etree.ElementTree as ET
from read_app_version import read_version

ANDROID = "{http://schemas.android.com/apk/res/android}"
CHANNELS = {
    "devGithubRelease": ("github", True),
    "devGooglePlayRelease": ("googlePlay", False),
    "prodGithubRelease": ("github", True),
    "prodGooglePlayRelease": ("googlePlay", False),
}


def config_file(root: Path, is_dev: bool) -> Path:
    return root / ("secrets.dev.properties" if is_dev else "secrets.properties")


def read_property(path: Path, key: str) -> str:
    values = re.findall(rf"(?m)^[ \t]*{re.escape(key)}[ \t]*[=:][ \t]*([^\r\n]*)", path.read_text(encoding="iso-8859-1"))
    return values[-1].strip() if values else ""


def configured_host(path: Path, key: str) -> str:
    host = urlsplit(read_property(path, key).replace(r"\:", ":")).hostname
    if not host:
        raise ValueError(f"Invalid or missing {key} in {path.name}")
    return host


def verify(manifest_path: Path, variant: str, app_version: tuple[str, str], website: str) -> None:
    channel, expects_install_permission = CHANNELS[variant]
    manifest = ET.parse(manifest_path).getroot()
    permissions = {entry.get(ANDROID + "name") for entry in manifest.findall("uses-permission")}
    channels = [entry.get(ANDROID + "value") for entry in manifest.findall("./application/meta-data")
                if entry.get(ANDROID + "name") == "com.markettwits.selfupdater.CHANNEL"]
    has_install_permission = "android.permission.REQUEST_INSTALL_PACKAGES" in permissions
    providers = [entry for entry in manifest.findall("./application/provider")
                 if entry.get(ANDROID + "name") == "com.markettwits.selfupdater.thirdparty.api.SelfUpdaterFileProvider"]
    if (has_install_permission != expects_install_permission or channels != [channel]
            or len(providers) != int(expects_install_permission)):
        raise ValueError(f"Invalid distribution manifest: {variant}")

    is_dev = variant.startswith("dev")
    package = "com.markettwits.sportsouce" + (".dev" if is_dev else "")
    if manifest.get("package") != package:
        raise ValueError(f"Unexpected package for {variant}")
    if is_dev and manifest.find("application").get(ANDROID + "label") != "@string/app_name":
        raise ValueError(f"Unexpected app label for {variant}")

    version_name, version_code = app_version
    expected_name = version_name + ("-dev" if is_dev else "")
    if (manifest.get(ANDROID + "versionName"), manifest.get(ANDROID + "versionCode")) != (expected_name, version_code):
        raise ValueError(f"Unexpected version in manifest for {variant}. Expected {expected_name} ({version_code})")

    link_hosts = {entry.get(ANDROID + "host") for entry in manifest.findall("./application/activity/intent-filter/data")
                  if entry.get(ANDROID + "host")}
    if link_hosts != {website}:
        raise ValueError(f"Unexpected app links for {variant}: {link_hosts}")

    shop_routes = {("scheme", "https"), ("host", website), ("path", "/shop"),
                   ("path", "/shop/"), ("pathPrefix", "/shop/product/")}
    for intent in manifest.findall("./application/activity/intent-filter"):
        attributes = {(key, data.get(ANDROID + key)) for data in intent.findall("data")
                      for key in ("scheme", "host", "path", "pathPrefix")}
        if intent.get(ANDROID + "autoVerify") == "true" and shop_routes <= attributes:
            break
    else:
        raise ValueError(f"Missing shop app links for {variant}")

    for provider in providers:
        if provider.get(ANDROID + "authorities") != f"{package}.selfupdater.files":
            raise ValueError(f"Unexpected updater authority for {variant}")

    ports = [entry.get(ANDROID + "value") for entry in manifest.findall("./application/meta-data")
             if entry.get(ANDROID + "name") == "com.markettwits.selfupdater.DEV_PORT"]
    if is_dev and expects_install_permission:
        if len(ports) != 1 or ports[0] is None or (
                ports[0] != "0" and (not ports[0].isdecimal() or not 1024 <= int(ports[0]) <= 65535)):
            raise ValueError(f"Unexpected Dev update port for {variant}")
    elif ports:
        raise ValueError(f"Dev update metadata found in {variant}")


def expected_tracer_token(path: Path, is_dev: bool) -> str | None:
    application = read_property(path, "tracer.application.token")
    plugin = read_property(path, "tracer.plugin.token")
    if not application and not plugin and is_dev:
        return None
    if not application or not plugin:
        raise ValueError(f"Set both Tracer tokens in {path.name}")
    return application


def verify_tracer(source: Path, variant: str, expected_token: str | None) -> None:
    generated = source.read_text(encoding="utf-8")
    is_disabled = re.search(r"boolean isDisabled\(\)\s*\{\s*return (true|false);", generated)
    expects_disabled = expected_token is None
    if is_disabled is None or (is_disabled[1] == "true") != expects_disabled:
        raise ValueError(f"Unexpected Tracer state for {variant}")

    package = "com.markettwits.sportsouce" + (".dev" if variant.startswith("dev") else "")
    application_id = re.search(r'String applicationId\(\)\s*\{\s*return "([^"]+)";', generated)
    if application_id is None or application_id[1] != package:
        raise ValueError(f"Unexpected Tracer application ID for {variant}")

    app_token = re.search(r'String appToken\(\)\s*\{\s*return "([^"]*)";', generated)
    if app_token is None or app_token[1] != ("0" * 43 if expects_disabled else expected_token):
        raise ValueError(f"Unexpected Tracer application token for {variant}")


def verify_packaged_tracer(resources: str, variant: str, token: str | None) -> None:
    def default_value(name: str) -> str:
        value = re.search(
            rf"(?m)^[ \t]*resource 0x[0-9a-f]+ {re.escape(name)}[^\n]*\n[ \t]+\(\)[ \t]+([^\r\n]+)",
            resources,
        )
        if value is None:
            raise ValueError(f"Missing packaged Tracer resource {name} for {variant}")
        return value[1].strip()

    expected_flag = "true" if token is None else "false"
    if default_value("bool/tracer_is_disabled") != expected_flag:
        raise ValueError(f"Unexpected packaged Tracer state for {variant}")
    expected_token = "0" * 43 if token is None else token
    if default_value("string/tracer_app_token") != f'"{expected_token}"':
        raise ValueError(f"Unexpected packaged Tracer application token for {variant}")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("variant", choices=CHANNELS)
    parser.add_argument("--verify-tracer", action="store_true")
    parser.add_argument("--apk", type=Path)
    parser.add_argument("--aapt2")
    args = parser.parse_args()
    if (args.apk or args.aapt2) and not (args.apk and args.aapt2 and args.verify_tracer):
        parser.error("--apk and --aapt2 require each other and --verify-tracer")
    task = "process" + args.variant[0].upper() + args.variant[1:] + "MainManifest"
    path = Path("instances/app-android/build/intermediates/merged_manifest") / args.variant / task / "AndroidManifest.xml"
    root = Path(__file__).resolve().parents[2]
    is_dev = args.variant.startswith("dev")
    properties = config_file(root, is_dev)
    website = configured_host(properties, "com.sportsauce.website")
    verify(path, args.variant, read_version("dev" if is_dev else "prod"), website)
    if args.verify_tracer:
        source = (Path("instances/app-android/build/generated/source/tracerManifest") / args.variant
                  / "com/markettwits/sportsouce/TracerApplicationManifest.java")
        token = expected_tracer_token(config_file(root, is_dev), is_dev)
        verify_tracer(source, args.variant, token)
        if args.apk:
            resources = subprocess.run(
                [args.aapt2, "dump", "resources", str(args.apk)], capture_output=True, text=True, check=True,
            ).stdout
            verify_packaged_tracer(resources, args.variant, token)


if __name__ == "__main__":
    main()
