import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

from read_app_version import read_version


class PrepareDevUpdateTest(unittest.TestCase):
    def test_stages_current_catalog_version_and_rejects_mismatched_apk(self):
        version, code = read_version("dev")
        script = Path(__file__).resolve().with_name('prepare_dev_update.py')
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            apk = root / f'Sportsauce-{version}-dev-{code}.apk'
            apk.write_bytes(b'dev package')
            command = [sys.executable, str(script), 'android', str(apk)]
            subprocess.run(command, cwd=root, check=True)
            feed = root / 'tmp/dev-update'
            manifest = json.loads((feed / 'android.json').read_text())
            self.assertEqual(f'{version}.{code}', manifest['version'])
            self.assertEqual(apk.read_bytes(), (feed / f'Sportsauce-{version}-{code}.apk').read_bytes())

            failed = subprocess.run([*command, '--version', '2.1.0.1'], cwd=root, capture_output=True)
            self.assertNotEqual(0, failed.returncode)
            self.assertEqual(manifest, json.loads((feed / 'android.json').read_text()))

    def test_explicit_older_windows_package(self):
        script = Path(__file__).resolve().with_name('prepare_dev_update.py')
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            package = root / 'SportSauce Dev-1.6.18.exe'
            package.write_bytes(b'dev installer')
            subprocess.run([sys.executable, str(script), 'windows-x64', str(package), '--version', '1.6.1.18'],
                           cwd=root, check=True)
            manifest = json.loads((root / 'tmp/dev-update/windows-x64.json').read_text())
            self.assertEqual('1.6.1.18', manifest['version'])
