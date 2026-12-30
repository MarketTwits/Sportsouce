import tempfile
import unittest
from unittest.mock import patch
import xml.etree.ElementTree as ET
from pathlib import Path

from verify_android_manifest import config_file, configured_host, expected_tracer_token, verify, verify_packaged_tracer, verify_tracer, verify_vk_sdk


class VerifyManifestTest(unittest.TestCase):
    def test_website_uses_only_the_matching_environment(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / 'secrets.properties').write_text('com.sportsauce.website=https://prod.example\n')
            (root / 'secrets.dev.properties').write_text(r'com.sportsauce.website=https\://preview.example' + '\n')
            key = 'com.sportsauce.website'
            self.assertEqual('preview.example', configured_host(config_file(root, True), key))
            self.assertEqual('prod.example', configured_host(config_file(root, False), key))

    def test_channel_and_permission_are_checked_independently(self):
        with tempfile.TemporaryDirectory() as directory:
            manifest = Path(directory) / "AndroidManifest.xml"

            def write(channel, permission, provider, dev=False, version_code="10425", vk_hosts=None):
                package = "com.markettwits.sportsouce" + (".dev" if dev else "")
                version_name = "2.1.0-dev" if dev else "2.1.0"
                hosts = ["dev.sportsauce.ru", "shop.dev.sportsauce.ru"] if dev else ["sportsauce.ru", "shop.sportsauce.ru"]
                if vk_hosts is None:
                    vk_hosts = [hosts[0]]
                manifest.write_text(
                    f'<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="{package}" '
                    f'android:versionName="{version_name}" android:versionCode="{version_code}">'
                    + ('<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES"/>' if permission else '')
                    + f'<application><meta-data android:name="com.markettwits.selfupdater.CHANNEL" android:value="{channel}"/>'
                    + ('<meta-data android:name="com.markettwits.selfupdater.DEV_PORT" android:value="0"/>' if dev else '')
                    + '<activity><intent-filter>' + ''.join(f'<data android:host="{host}"/>' for host in hosts)
                    + '</intent-filter></activity>'
                    + '<activity android:name="com.markettwits.sportsouce.auth.flow.api.VkAuthTabActivity" android:exported="false"/>'
                    + ''.join('<activity android:name="com.markettwits.sportsouce.auth.flow.api.VkBrowserCallbackActivity" '
                              'android:exported="true" android:taskAffinity="" android:excludeFromRecents="true">'
                              '<intent-filter android:autoVerify="true">'
                              '<action android:name="android.intent.action.VIEW"/>'
                              '<category android:name="android.intent.category.DEFAULT"/>'
                              '<category android:name="android.intent.category.BROWSABLE"/>'
                              '<data android:scheme="https" '
                              f'android:host="{host}" android:path="/blank.html"/></intent-filter></activity>'
                              for host in vk_hosts)
                    + (f'<provider android:name="com.markettwits.selfupdater.thirdparty.api.SelfUpdaterFileProvider" '
                       f'android:authorities="{package}.selfupdater.files"/>' if provider else '')
                    + '</application></manifest>',
                    encoding="utf-8",
                )

            for variant, channel, permission in [("prodGithubRelease", "github", True), ("prodGooglePlayRelease", "googlePlay", False)]:
                write(channel, permission, permission)
                verify(manifest, variant, ("2.1.0", "10425"), {"sportsauce.ru", "shop.sportsauce.ru"})
                write(channel, not permission, permission)
                with self.assertRaises(ValueError):
                    verify(manifest, variant, ("2.1.0", "10425"), {"sportsauce.ru", "shop.sportsauce.ru"})
                write("wrong", permission, permission)
                with self.assertRaises(ValueError):
                    verify(manifest, variant, ("2.1.0", "10425"), {"sportsauce.ru", "shop.sportsauce.ru"})
                write(channel, permission, not permission)
                with self.assertRaises(ValueError):
                    verify(manifest, variant, ("2.1.0", "10425"), {"sportsauce.ru", "shop.sportsauce.ru"})

            write("googlePlay", False, False, version_code="10424")
            with self.assertRaisesRegex(ValueError, "Unexpected version"):
                verify(manifest, "prodGooglePlayRelease", ("2.1.0", "10425"), {"sportsauce.ru", "shop.sportsauce.ru"})

            for vk_hosts in ([], ["shop.sportsauce.ru"], ["sportsauce.ru", "sportsauce.ru"]):
                write("googlePlay", False, False, vk_hosts=vk_hosts)
                with self.assertRaisesRegex(ValueError, "VK ID callback"):
                    verify(manifest, "prodGooglePlayRelease", ("2.1.0", "10425"), {"sportsauce.ru", "shop.sportsauce.ru"})

            write("googlePlay", False, False)
            valid = manifest.read_text()
            for old, new in [
                ('android:path="/blank.html"', 'android:pathPrefix="/"'),
                ('android:exported="false"', 'android:exported="true"'),
                ('android:exported="true"', 'android:exported="false"'),
                ('android:taskAffinity=""', ''),
                ('android.intent.category.BROWSABLE', 'android.intent.category.LAUNCHER'),
                ('<application>', '<application><meta-data android:name="VKIDClientSecret" android:value="test"/>'),
            ]:
                manifest.write_text(valid.replace(old, new))
                with self.assertRaisesRegex(ValueError, "VK ID"):
                    verify(manifest, "prodGooglePlayRelease", ("2.1.0", "10425"), {"sportsauce.ru", "shop.sportsauce.ru"})

            write("github", True, True, dev=True)
            verify(manifest, "devGithubRelease", ("2.1.0", "10425"), {"dev.sportsauce.ru", "shop.dev.sportsauce.ru"})
            with self.assertRaises(ValueError):
                verify(manifest, "prodGithubRelease", ("2.1.0", "10425"), {"sportsauce.ru", "shop.sportsauce.ru"})


    @patch.dict("os.environ", {}, clear=True)
    def test_native_vk_requires_matching_callback_credentials_and_provider_discovery(self):
        xml = """<manifest xmlns:android="http://schemas.android.com/apk/res/android">
            <queries><intent><action android:name="com.vk.silentauth.action.GET_INFO"/></intent></queries>
            <application>
                <activity android:name="com.vk.id.internal.auth.AuthActivity" android:exported="false">
                    <meta-data android:name="VKIDClientID" android:value="42"/>
                    <meta-data android:name="VKIDClientSecret" android:value="test-credential"/>
                    <meta-data android:name="VKIDRedirectHost" android:value="vk.ru"/>
                    <meta-data android:name="VKIDRedirectScheme" android:value="vk42"/>
                </activity>
                <activity android:name="com.vk.id.internal.auth.RedirectUriReceiverActivity"
                          android:exported="true" android:enabled="true">
                    <intent-filter>
                        <action android:name="android.intent.action.VIEW"/>
                        <category android:name="android.intent.category.DEFAULT"/>
                        <category android:name="android.intent.category.BROWSABLE"/>
                        <data android:host="vk.ru" android:scheme="vk42" android:path="/blank.html"/>
                    </intent-filter>
                </activity>
            </application>
        </manifest>"""
        with tempfile.TemporaryDirectory() as directory:
            config = Path(directory) / "secrets.dev.properties"
            config.write_text("vkid.client.id=42\nvkid.client.secret=test-credential\n")
            verify_vk_sdk(ET.fromstring(xml), "devGithubRelease", config)
            for before, after in [("vk42", "vk43"), ("vk.ru", "sportsauce.ru"), ("GET_INFO", "OTHER"),
                                  ("test-credential", "wrong"), ('enabled="true"', 'enabled="false"')]:
                with self.assertRaises(ValueError) as failure:
                    verify_vk_sdk(ET.fromstring(xml.replace(before, after)), "devGithubRelease", config)
                self.assertNotIn("test-credential", str(failure.exception))
            for partial in ("vkid.client.id=42", "vkid.client.secret=test-credential"):
                config.write_text(partial)
                with self.assertRaisesRegex(ValueError, "Set both") as failure:
                    verify_vk_sdk(ET.fromstring(xml), "devGithubRelease", config)
                self.assertNotIn("test-credential", str(failure.exception))
            for invalid in ("0", "042", "-1", "abc", "2147483648"):
                config.write_text(f"vkid.client.id={invalid}\nvkid.client.secret=test-credential\n")
                with self.assertRaisesRegex(ValueError, "Invalid vkid.client.id"):
                    verify_vk_sdk(ET.fromstring(xml), "devGithubRelease", config)

            disabled = (xml.replace('enabled="true"', 'enabled="false"').replace("test-credential", "")
                        .replace("vk42", "vk-disabled").replace('value="42"', 'value=""'))
            for empty in ("", "vkid.client.id=\nvkid.client.secret=\n"):
                config.write_text(empty)
                verify_vk_sdk(ET.fromstring(disabled), "devGithubRelease", config)
                with self.assertRaisesRegex(ValueError, "VK ID"):
                    verify_vk_sdk(ET.fromstring(xml), "devGithubRelease", config)
            config.write_text("vkid.client.id=43\nvkid.client.secret=other\n")
            with patch.dict("os.environ", SPORTSAUCE_DEV_VK_ID_CLIENT_ID="42"):
                with self.assertRaisesRegex(ValueError, "Set both"):
                    verify_vk_sdk(ET.fromstring(xml), "devGithubRelease", config)
                with patch.dict("os.environ", SPORTSAUCE_DEV_VK_ID_CLIENT_SECRET="test-credential"):
                    verify_vk_sdk(ET.fromstring(xml), "devGithubRelease", config)
                    with self.assertRaisesRegex(ValueError, "VK ID"):
                        verify_vk_sdk(ET.fromstring(xml), "prodGithubRelease", config)

    def test_tracer_checks_environment_without_exposing_credentials(self):
        with tempfile.TemporaryDirectory() as directory:
            source = Path(directory) / "TracerApplicationManifest.java"

            def write(package, disabled, token):
                source.write_text(
                    f'public boolean isDisabled() {{ return {disabled}; }}'
                    f'public String applicationId() {{ return "{package}"; }}'
                    f'public String appToken() {{ return "{token}"; }}',
                    encoding="utf-8",
                )

            write("com.markettwits.sportsouce.dev", "true", "0" * 43)
            verify_tracer(source, "devGithubRelease", None)
            write("com.markettwits.sportsouce.dev", "true", "fixture")
            with self.assertRaises(ValueError):
                verify_tracer(source, "devGithubRelease", None)
            write("com.markettwits.sportsouce.dev", "false", "fixture")
            verify_tracer(source, "devGithubRelease", "fixture")
            with self.assertRaises(ValueError):
                verify_tracer(source, "devGithubRelease", "prod-fixture")

            write("com.markettwits.sportsouce", "false", "fixture")
            verify_tracer(source, "prodGithubRelease", "fixture")
            verify_tracer(source, "prodGooglePlayRelease", "fixture")
            write("com.markettwits.sportsouce", "false", "")
            with self.assertRaises(ValueError):
                verify_tracer(source, "prodGithubRelease", "fixture")

    def test_dev_tracer_credentials_are_optional_as_a_pair(self):
        with tempfile.TemporaryDirectory() as directory:
            config = Path(directory) / "secrets.dev.properties"
            config.write_text("tracer.application.token=\ntracer.plugin.token=\n")
            self.assertIsNone(expected_tracer_token(config, True))
            with self.assertRaises(ValueError):
                expected_tracer_token(config, False)
            config.write_text("tracer.application.token=fixture\ntracer.plugin.token=\n")
            with self.assertRaises(ValueError):
                expected_tracer_token(config, True)
            config.write_text("tracer.application.token=fixture\ntracer.plugin.token=plugin-fixture\n")
            self.assertEqual("fixture", expected_tracer_token(config, True))


    def test_packaged_tracer_resources_detect_shrunk_disable_flag(self):
        token = "0" * 43
        resources = (f'    resource 0x7f0f00a5 string/tracer_app_token\n      () "{token}"\n'
                     '    resource 0x7f050002 bool/tracer_is_disabled\n      () true\n')
        verify_packaged_tracer(resources, "devGithubRelease", None)
        verify_packaged_tracer(resources.replace("() true", "() false").replace(token, "fixture"),
                               "devGithubRelease", "fixture")
        with self.assertRaises(ValueError):
            verify_packaged_tracer(resources.split("    resource 0x7f050002")[0], "devGithubRelease", None)
        with self.assertRaises(ValueError):
            verify_packaged_tracer(resources.replace("() true", "() false"), "devGithubRelease", None)
        with self.assertRaises(ValueError):
            verify_packaged_tracer(resources.replace("() true", "() false"), "devGithubRelease", "other")


if __name__ == "__main__":
    unittest.main()
