"""Generate an isolated fixture project without carrying over a developer's configs."""
import os
import shutil
import subprocess
import sys
from pathlib import Path


def fixture_config(env, port):
    base = f'https://127.0.0.1:{port}/{env}/'
    return (f'com.sportsauce.api.path={base}\n'
            f'com.sportsauce.website=https://{env}.example.invalid\n'
            f'com.sportsauce.guest.profile={base}guest.json\n')


def snapshot(destination, port):
    destination.mkdir(mode=0o700, exist_ok=False)
    sources = subprocess.check_output([
        'git', 'ls-files', '-co', '--exclude-standard', '-z', '--',
        'gradle', 'gradle.properties', 'gradlew', 'settings.gradle.kts', 'build.gradle.kts',
        '.github/scripts/read_app_version.py', '.github/scripts/sync_ios_versions.py',
        'build-logic', 'components', 'instances', 'kotlin-js-store', 'tools',
    ])
    for rel in sources.split(b'\0'):
        if not rel:
            continue
        path = Path(os.fsdecode(rel))
        if not path.is_file():
            continue
        if path.is_symlink() or 'xcuserdata' in path.parts or 'build' in path.parts:
            raise ValueError(f'Unexpected path in snapshot: {path}')
        if path.name.startswith('secrets.') or path.name in ('local.properties', 'Local.xcconfig') or \
                path.suffix.lower() in ('.jks', '.pem', '.key', '.p8', '.p12', '.mobileprovision', '.keystore', '.ipa'):
            raise ValueError(f'Exclude local settings and keys from Git before copying: {path}')
        target = destination / path
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(path, target)
    for name, env in [('secrets.dev.properties', 'dev'), ('secrets.properties', 'prod')]:
        (destination / name).write_text(fixture_config(env, port))


if __name__ == '__main__':
    snapshot(Path(sys.argv[1]), int(sys.argv[2]))
