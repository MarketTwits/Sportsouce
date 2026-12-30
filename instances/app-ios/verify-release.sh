#!/bin/bash
# Produce a fresh unsigned iPhone archive locally. Never exports an IPA or uploads anything.
set -euo pipefail
cd "$(dirname "$0")/../.."
umask 077
if [ "$#" -ne 0 ] || [ "${OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED:-NO}" = YES ] || [ -n "${XCODE_XCCONFIG_FILE:-}" ]; then
  echo "error: Run verify-release.sh without arguments or Xcode build overrides" >&2
  exit 2
fi
app=instances/app-ios
"$app/verify.sh" --check-config
. "$app/Config/toolchain.sh"
scheme=$(python3 "$app/Config/check-config.py" --scheme prod)
config=$(python3 "$app/Config/check-config.py" --scheme prod --mode Release)
mkdir -p build
dir=$(mktemp -d "$PWD/build/ios-release.XXXXXX")
archive="$dir/SportSauce.xcarchive"
echo "Local unsigned archive and diagnostics: $dir"
if ! xcodebuild -hideShellScriptEnvironment -project "$app/SportSauce.xcodeproj" \
    -scheme "$scheme" -configuration "$config" -destination 'generic/platform=iOS' \
    -derivedDataPath "$dir/dd" -archivePath "$archive" -resultBundlePath "$dir/archive.xcresult" \
    CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO archive >"$dir/archive.log" 2>&1; then
  python3 "$app/Config/diagnostics.py" "$dir/archive.log"
  exit 1
fi
python3 "$app/Config/check-app.py" "$archive/Products/Applications/SportSauce.app" IOS prod
python3 "$app/Config/check-archive.py" "$archive"
echo "Unsigned Release-Prod archive verified. Signing and a device run remain separate checks."
