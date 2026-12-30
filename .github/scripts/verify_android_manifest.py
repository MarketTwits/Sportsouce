"""Check the merged Android manifest for the chosen distribution channel."""
import argparse
import os
import re
import subprocess
from pathlib import Path
from urllib.parse import urlsplit
import xml.etree.ElementTree as ET
from read_app_version import read_version

ANDROID = "{http://schemas.android.com/apk/res/android}"
CHANNELS = {
    "devGithubRelease": ("github", True),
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


SDK_REDIRECT = "com.vk.id.internal.auth.RedirectUriReceiverActivity"
SDK_AUTH = "com.vk.id.internal.auth.AuthActivity"


def verify_vk_sdk(manifest: ET.Element, variant: str, config: Path) -> None:
    prefix = "SPORTSAUCE_DEV_VK_ID" if variant.startswith("dev") else "SPORTSAUCE_PROD_VK_ID"
    id_key, secret_key = f"{prefix}_CLIENT_ID", f"{prefix}_CLIENT_SECRET"
    if id_key in os.environ or secret_key in os.environ:
        client_id = os.getenv(id_key, "").strip()
        secret = os.getenv(secret_key, "").strip()
    else:
        client_id = read_property(config, "vkid.client.id")
        secret = read_property(config, "vkid.client.secret")
    if bool(client_id) != bool(secret):
        raise ValueError(f"Set both vkid.client.id and vkid.client.secret for {variant}, or leave both empty")
    if client_id and (not re.fullmatch(r"[1-9][0-9]{0,9}", client_id) or int(client_id) > 2_147_483_647):
        raise ValueError(f"Invalid vkid.client.id for {variant}")
    scheme = f"vk{client_id}" if client_id else "vk-disabled"
    activities = manifest.findall("./application/activity")
    receivers = [a for a in activities if a.get(ANDROID + "name") == SDK_REDIRECT]
    auth = [a for a in activities if a.get(ANDROID + "name") == SDK_AUTH]
    if len(receivers) != 1 or len(auth) != 1 or auth[0].get(ANDROID + "exported") != "false":
        raise ValueError(f"Invalid VK ID SDK activities for {variant}")

    receiver = receivers[0]
    filters = receiver.findall("intent-filter")
    data = receiver.findall("intent-filter/data")
    categories = {e.get(ANDROID + "name") for e in receiver.findall("intent-filter/category")}
    if (receiver.get(ANDROID + "enabled") != str(bool(secret)).lower()
            or receiver.get(ANDROID + "exported") != "true" or len(filters) != 1 or len(data) != 1
            or categories != {"android.intent.category.DEFAULT", "android.intent.category.BROWSABLE"}
            or not any(a.get(ANDROID + "name") == "android.intent.action.VIEW" for a in filters[0].findall("action"))
            or data[0].get(ANDROID + "scheme") != scheme or data[0].get(ANDROID + "host") != "vk.ru"
            or data[0].get(ANDROID + "path") != "/blank.html"):
        raise ValueError(f"Invalid native VK ID callback for {variant}")

    metadata = {e.get(ANDROID + "name"): e.get(ANDROID + "value") for e in auth[0].findall("meta-data")}
    expected = {"VKIDClientID": client_id, "VKIDClientSecret": secret,
                "VKIDRedirectScheme": scheme, "VKIDRedirectHost": "vk.ru"}
    if any(metadata.get(key) != value for key, value in expected.items()):
        raise ValueError(f"Invalid VK ID SDK configuration for {variant}")
    actions = {e.get(ANDROID + "name") for e in manifest.findall("./queries/intent/action")}
    if "com.vk.silentauth.action.GET_INFO" not in actions:
        raise ValueError(f"Missing VK ID app discovery for {variant}")


def verify(manifest_path: Path, variant: str, app_version: tuple[str, str], expected_hosts: set[str]) -> None:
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

    version_name, version_code = app_version
    expected_name = version_name + ("-dev" if is_dev else "")
    if (manifest.get(ANDROID + "versionName"), manifest.get(ANDROID + "versionCode")) != (expected_name, version_code):
        raise ValueError(f"Unexpected version in manifest for {variant}. Expected {expected_name} ({version_code})")

    link_hosts = {entry.get(ANDROID + "host") for activity in manifest.findall("./application/activity")
                  if activity.get(ANDROID + "name") != SDK_REDIRECT
                  for entry in activity.findall("intent-filter/data") if entry.get(ANDROID + "host")}
    if link_hosts != expected_hosts:
        raise ValueError(f"Unexpected app links for {variant}: {link_hosts}")

    # VK must never claim all links on the website, including news and start pages.
    website = next(host for host in expected_hosts if f"shop.{host}" in expected_hosts)
    activities = manifest.findall("./application/activity")
    callback = "com.markettwits.sportsouce.auth.flow.api.VkBrowserCallbackActivity"
    tab = "com.markettwits.sportsouce.auth.flow.api.VkAuthTabActivity"
    receivers = [entry for entry in activities if entry.get(ANDROID + "name") == callback]
    tabs = [entry for entry in activities if entry.get(ANDROID + "name") == tab]
    if len(receivers) != 1 or len(tabs) != 1 or tabs[0].get(ANDROID + "exported") != "false":
        raise ValueError(f"Expected one VK ID callback and a private auth tab for {variant}")
    activity = receivers[0]
    filters = activity.findall("intent-filter")
    entries = activity.findall("intent-filter/data")
    categories = {entry.get(ANDROID + "name") for entry in activity.findall("intent-filter/category")}
    if (activity.get(ANDROID + "enabled") == "false" or activity.get(ANDROID + "exported") != "true"
            or activity.get(ANDROID + "taskAffinity") != "" or activity.get(ANDROID + "excludeFromRecents") != "true"
            or len(filters) != 1 or filters[0].get(ANDROID + "autoVerify") != "true" or len(entries) != 1
            or categories != {"android.intent.category.DEFAULT", "android.intent.category.BROWSABLE"}
            or not any(a.get(ANDROID + "name") == "android.intent.action.VIEW" for a in filters[0].findall("action"))
            or entries[0].get(ANDROID + "scheme") != "https" or entries[0].get(ANDROID + "host") != website
            or entries[0].get(ANDROID + "path") != "/blank.html"):
        raise ValueError(f"Unexpected VK ID callback for {variant}")
    for parent in manifest.iter():
        if parent.get(ANDROID + "name") != SDK_AUTH and any(
                entry.get(ANDROID + "name") == "VKIDClientSecret" for entry in parent.findall("meta-data")):
            raise ValueError(f"Unexpected VK ID secret in {variant}")

    for provider in providers:
        if provider.get(ANDROID + "authorities") != f"{package}.selfupdater.files":
            raise ValueError(f"Unexpected updater authority for {variant}")

    ports = [entry.get(ANDROID + "value") for entry in manifest.findall("./application/meta-data")
             if entry.get(ANDROID + "name") == "com.markettwits.selfupdater.DEV_PORT"]
    if is_dev:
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
    hosts = {website, f"shop.{website}"}
    verify(path, args.variant, read_version(), hosts)
    verify_vk_sdk(ET.parse(path).getroot(), args.variant, properties)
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
