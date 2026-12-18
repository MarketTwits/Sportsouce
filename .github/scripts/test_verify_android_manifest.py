import tempfile
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

from verify_android_manifest import config_file, configured_host, expected_tracer_token, verify, verify_packaged_tracer, verify_tracer


class VerifyManifestTest(unittest.TestCase):
    def test_dev_app_name_is_localized(self):
        resources = Path(__file__).resolve().parents[2] / "instances/app-android/src/dev/res"
        for folder, expected in (("values", "SportSauce Dev"), ("values-ru", "Спорт Союз Дев")):
            with self.subTest(folder=folder):
                strings = ET.parse(resources / folder / "strings.xml")
                self.assertEqual(expected, strings.findtext("./string[@name='app_name']"))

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

            def write(channel, permission, provider, dev=False, version_code="10425"):
                package = "com.markettwits.sportsouce" + (".dev" if dev else "")
                version_name = "2.1.0-dev" if dev else "2.1.0"
                host = "dev.sportsauce.ru" if dev else "sportsauce.ru"
                label = ' android:label="@string/app_name"'
                manifest.write_text(
                    f'<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="{package}" '
                    f'android:versionName="{version_name}" android:versionCode="{version_code}">'
                    + ('<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES"/>' if permission else '')
                    + f'<application{label}><meta-data android:name="com.markettwits.selfupdater.CHANNEL" android:value="{channel}"/>'
                    + ('<meta-data android:name="com.markettwits.selfupdater.DEV_PORT" android:value="0"/>' if dev and channel == "github" else '')
                    + '<activity><intent-filter android:autoVerify="true">'
                    + f'<data android:scheme="https" android:host="{host}"/>'
                    + '<data android:path="/shop"/><data android:path="/shop/"/>'
                    + '<data android:pathPrefix="/shop/product/"/>'
                    + '</intent-filter></activity>'
                    + (f'<provider android:name="com.markettwits.selfupdater.thirdparty.api.SelfUpdaterFileProvider" '
                       f'android:authorities="{package}.selfupdater.files"/>' if provider else '')
                    + '</application></manifest>',
                    encoding="utf-8",
                )

            for variant, channel, permission in [("prodGithubRelease", "github", True), ("prodGooglePlayRelease", "googlePlay", False)]:
                write(channel, permission, permission)
                verify(manifest, variant, ("2.1.0", "10425"), "sportsauce.ru")
                write(channel, not permission, permission)
                with self.assertRaises(ValueError):
                    verify(manifest, variant, ("2.1.0", "10425"), "sportsauce.ru")
                write("wrong", permission, permission)
                with self.assertRaises(ValueError):
                    verify(manifest, variant, ("2.1.0", "10425"), "sportsauce.ru")
                write(channel, permission, not permission)
                with self.assertRaises(ValueError):
                    verify(manifest, variant, ("2.1.0", "10425"), "sportsauce.ru")

            write("github", True, True)
            valid = manifest.read_text()
            manifest.write_text(valid.replace("</intent-filter>", '<data android:host="obsolete.example"/></intent-filter>'))
            with self.assertRaisesRegex(ValueError, "Unexpected app links"):
                verify(manifest, "prodGithubRelease", ("2.1.0", "10425"), "sportsauce.ru")
            manifest.write_text(valid.replace("/shop/product/", "/product/"))
            with self.assertRaisesRegex(ValueError, "Missing shop app links"):
                verify(manifest, "prodGithubRelease", ("2.1.0", "10425"), "sportsauce.ru")

            write("googlePlay", False, False, version_code="10424")
            with self.assertRaisesRegex(ValueError, "Unexpected version"):
                verify(manifest, "prodGooglePlayRelease", ("2.1.0", "10425"), "sportsauce.ru")

            write("github", True, True, dev=True, version_code="10426")
            verify(manifest, "devGithubRelease", ("2.1.0", "10426"), "dev.sportsauce.ru")
            with self.assertRaises(ValueError):
                verify(manifest, "prodGithubRelease", ("2.1.0", "10425"), "sportsauce.ru")

            write("googlePlay", False, False, dev=True, version_code="10426")
            verify(manifest, "devGooglePlayRelease", ("2.1.0", "10426"), "dev.sportsauce.ru")
            valid = manifest.read_text()
            for invalid in (
                valid.replace(".sportsouce.dev", ".sportsouce"),
                valid.replace("2.1.0-dev", "2.1.0"),
                valid.replace('versionCode="10426"', 'versionCode="10425"'),
                valid.replace("dev.sportsauce.ru", "sportsauce.ru"),
                valid.replace("@string/app_name", "SportSauce Dev"),
                valid.replace("@string/app_name", "Спорт Союз Дев"),
                valid.replace("</application>", '<meta-data android:name="com.markettwits.selfupdater.DEV_PORT" android:value="0"/></application>'),
            ):
                manifest.write_text(invalid)
                with self.assertRaises(ValueError):
                    verify(manifest, "devGooglePlayRelease", ("2.1.0", "10426"), "dev.sportsauce.ru")
            write("github", True, True, dev=True, version_code="10426")
            with self.assertRaises(ValueError):
                verify(manifest, "devGooglePlayRelease", ("2.1.0", "10426"), "dev.sportsauce.ru")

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
