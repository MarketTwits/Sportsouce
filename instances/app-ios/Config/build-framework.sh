#!/bin/sh
set -eu
cd "$SRCROOT/../.."

case "$CONFIGURATION" in
  Debug-Dev)    expected=dev;  kind=Debug ;;
  Release-Dev)  expected=dev;  kind=Release ;;
  Debug-Prod)   expected=prod; kind=Debug ;;
  Release-Prod) expected=prod; kind=Release ;;
  *) echo "error: Unknown SportSauce configuration"; exit 1 ;;
esac
test "${SPORTSAUCE_ENV:-}" = "$expected" || { echo "error: Unexpected API environment"; exit 1; }
test "${KOTLIN_FRAMEWORK_BUILD_TYPE:-}" = "$kind" || { echo "error: Unexpected Kotlin build type"; exit 1; }
# Compose syncs resources for each requested architecture, even after a successful Native link.
if [ "${PLATFORM_NAME:-}" = iphonesimulator ] && [ "${ARCHS:-}" != arm64 ]; then
  echo "error: This project only defines iosSimulatorArm64. Expected ARCHS=arm64, got '${ARCHS:-unset}'" >&2
  exit 1
fi
build_framework() {
  . instances/app-ios/Config/toolchain.sh
  workers="${SPORTSAUCE_GRADLE_WORKERS:-4}"
  case "$workers" in
    1|2|3|4) ;;
    *) echo "error: SPORTSAUCE_GRADLE_WORKERS must be between 1 and 4"; exit 1 ;;
  esac
  echo "SportSauce Gradle workers: $workers"
  ./gradlew :instances:app-ios:embedAndSignAppleFrameworkForXcode \
    -Psportsauce.ios=true "-Psportsauce.env=$SPORTSAUCE_ENV" "--max-workers=$workers" --no-configuration-cache
}

if [ "${OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED:-NO}" = "YES" ]; then
  if [ "$kind" = Release ] || [ "${ACTION:-}" = install ]; then
    echo "error: Release and Archive require the Kotlin build phase" >&2
    exit 1
  fi
else
  build_framework
fi

exec python3 instances/app-ios/Config/check_framework.py \
  "$SRCROOT/build/xcode-frameworks/$CONFIGURATION/$SDK_NAME/SportSauceShared.framework/SportSauceShared" \
  "$PLATFORM_NAME" "$IPHONEOS_DEPLOYMENT_TARGET" "$DERIVED_FILE_DIR"
