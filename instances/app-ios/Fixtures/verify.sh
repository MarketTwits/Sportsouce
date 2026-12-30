#!/bin/bash
# Keep the fixture CA and test URLs confined to a disposable simulator and source tree.
set -euo pipefail
umask 077
cd "$(dirname "$0")/../../.."
fixture="$PWD/instances/app-ios/Fixtures"
usage() {
  echo "Usage: $0 [--release-simulator|--stress|--environments|--upgrade PREVIOUS.app [--stress]]" >&2
  exit 2
}
case "${1:-}" in
  ""|--release-simulator|--stress|--environments) [ "$#" -le 1 ] || usage ;;
  --upgrade)
    [ "$#" -eq 2 ] || { [ "$#" -eq 3 ] && [ "$3" = --stress ]; } || usage
    [ -d "$2" ] || usage ;;
  *) usage ;;
esac
unset IOS_SIMULATOR_UDID
unset OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED
python3 .github/scripts/sync_ios_versions.py --check
selection=$(python3 instances/app-ios/Config/preflight.py --simulator)
read -r runtime model <<< "$selection"
mkdir -p build
work=$(mktemp -d "$PWD/build/ios-fixture.XXXXXX")
machine=
server=
cleanup() {
  if [ -n "$server" ]; then kill "$server" 2>/dev/null || true; wait "$server" 2>/dev/null || true; fi
  if [ -n "$machine" ]; then xcrun simctl delete "$machine" || echo "error: Unable to remove temporary simulator" >&2; fi
  python3 - "$work" <<'PY'
from pathlib import Path
import shutil
import sys
work = Path(sys.argv[1])
key = work / "resume-key"
if key.exists():
    key.unlink()
for child in ("src", "tls"):
    path = work / child
    if path.is_dir():
        shutil.rmtree(path)
PY
}
trap cleanup EXIT
mkdir "$work/tls"
bash "$fixture/certificate.sh" "$work/tls" >"$work/certificate.log" 2>&1 || {
  echo "error: Cannot create a short-lived simulator certificate. See $work/certificate.log" >&2
  exit 1
}
python3 "$fixture/server.py" "$work/tls/server.pem" "$work/tls/server.key" \
  --port 0 --port-file "$work/port" --offline "$work/offline" --resume-key-file "$work/resume-key" \
  >"$work/requests.log" 2>&1 &
server=$!
for ((i=0;i<100;i++)); do
  if [ -s "$work/port" ]; then break; fi
  kill -0 "$server"
  sleep 0.1
done
port=$(cat "$work/port")
python3 "$fixture/snapshot.py" "$work/src" "$port"
machine=$(xcrun simctl create "SportSauce Fixtures ${work##*/}" "$model" "$runtime")
xcrun simctl bootstatus "$machine" -b
xcrun simctl keychain "$machine" add-root-cert "$work/tls/ca.pem"
export IOS_SIMULATOR_UDID="$machine"
export IOS_FIXTURE_DEVICE="$machine"
export IOS_DERIVED_DATA="$work/dd"
echo "Test catalogue logs: $work"
case "${1:-}" in
  --environments)
    python3 "$work/src/instances/app-ios/Fixtures/matrix.py" --environments
    exit 0 ;;
  --upgrade)
    python3 "$work/src/instances/app-ios/Fixtures/matrix.py" --upgrade "$2"
    shift 2
    if [ "$#" -eq 0 ]; then exit 0; fi ;;
esac
"$work/src/instances/app-ios/verify.sh" "$@"
grep -q '^dev start$' "$work/requests.log"
if [ "$#" -gt 0 ]; then
  grep -q '^dev start/42$' "$work/requests.log"
  grep -q '^dev poster.jpg$' "$work/requests.log"
fi
if grep -q '^prod ' "$work/requests.log"; then
  echo "error: Dev requested the Prod fixture" >&2
  exit 1
fi
