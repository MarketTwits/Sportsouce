#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/../.."
umask 077

if [ "${OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED:-NO}" = YES ]; then
  echo "error: Verification requires the Kotlin build phase" >&2
  exit 2
fi
phone=no
release=no
stress=no
config_only=no
for option in "$@"; do
  case "$option" in
    --check-config) [ "$#" -eq 1 ] || exit 2; config_only=yes ;;
    --device) phone=yes ;;
    --release-simulator) release=yes ;;
    --stress) stress=yes; release=yes ;;
    *) echo "Usage: $0 --check-config | [--release-simulator] [--stress] [--device]" >&2; exit 2 ;;
  esac
done

python3 .github/scripts/sync_ios_versions.py --check
python3 instances/app-ios/Config/check-config.py
if [ "$config_only" = yes ]; then exit 0; fi
. instances/app-ios/Config/toolchain.sh
selection=$(python3 instances/app-ios/Config/preflight.py --simulator)
read -r runtime model <<< "$selection"
device="${IOS_SIMULATOR_UDID:-}"
if [ -z "$device" ]; then
  device=$(xcrun simctl create "SportSauce Tests $$" "$model" "$runtime")
  trap 'xcrun simctl delete "$device"' EXIT
fi
echo "iPhone simulator: $device"
xcrun simctl bootstatus "$device" -b

derived="${IOS_DERIVED_DATA:-$PWD/build/ios-derived}"
mkdir -p "$derived"
results=$(mktemp -d "$derived/verification.XXXXXX")
echo "Local test logs: $results"
modules=(auth/auth-service core/build-config core/cache core/cloud core/errors settings/api core/intent/impl deeplink/impl profile/cloud profile/registrations shop/cloud)
if [ "$stress" = yes ]; then modules+=(profile/edit-profile start/start-register start/start-support shop/cart shop/order); fi
tasks=()
for module in "${modules[@]}"; do
  tasks+=(":components:${module//\//:}:linkDebugTestIosSimulatorArm64")
done
started=$SECONDS
./gradlew -Psportsauce.ios=true -Psportsauce.env=dev --max-workers=2 --no-parallel --no-configuration-cache "${tasks[@]}"
total=0
for module in "${modules[@]}"; do
  log="$results/${module//\//-}.log"
  xcrun simctl spawn "$device" "$PWD/components/$module/build/bin/iosSimulatorArm64/debugTest/test.kexe" | tee "$log"
  grep -Eq '^\[ *PASSED *\] [1-9][0-9]* tests?\.' "$log" || { echo "error: No passing tests in $module"; exit 1; }
  count=$(awk '/^\[ *PASSED *\]/ { print $4 }' "$log")
  [ "$count" = "$(awk '/^\[ *OK *\] / { n++ } END { print n+0 }' "$log")" ] || {
    echo "error: Inconsistent Kotlin/Native results for $module"; exit 1
  }
  required=()
  case "$module" in
    auth/auth-service)
      required=(KeychainTest.twoInstallationsHaveIndependentCredentials
                KeychainTest.isolatedSessionSurvivesRecreationAndClearsOnReinstall
                SessionTest.explicitRejectionWinsEvenIfLoginOrProfileLooksValid
                SessionTest.pendingLoginIsInvisibleAndCannotSurviveLogoutOrCancellation
                SessionTest.lateLoginCannotReplaceANewerAccount
                SessionTest.successfulRegistrationKeepsItsPendingProfileSession
                SessionTest.lateRefreshCannotRestoreClearedCredentials
                SessionTest.profileStreamRejectsMissingLockedAndReplacedCredentials
                SessionTest.mismatchedLoginAndRefreshDoNotReplaceCredentials
                SessionTest.phoneLoginSurvivesMissingEmailInProfile
                SessionTest.cancelledLoginDoesNotWriteOrReturnAFailedResult
                SessionTest.latePasswordChangeCannotOverwriteAnotherSession
                SessionTest.lateRegistrationCannotSignInAfterLogout
                SessionTest.expiredServerResponseCannotReplaceCredentials
                TokenManagerTest.rejectsTruncatedAndExtraTokenSections) ;;
    profile/cloud) required=(ProfilePreferencesApiTest.passwordChangeRequiresExplicitServerSuccess) ;;
    profile/edit-profile) required=(SignOutRecoveryTest.failedLogoutCanRetryAndNeverPublishesPrematureSuccess) ;;
    profile/registrations) required=(RegistrationRefreshTest.refreshedPaymentCancelsStaleRedirectAndIgnoresAnotherTap) ;;
    start/start-register)
      required=(RegistrationHandoffTest.retryAfterRefusedHandoffReusesTheRegistration
                RegistrationHandoffTest.finishAfterRefusalNeverReopensPayment
                RegistrationHandoffTest.backAfterRefusalFinishesInsteadOfResubmitting
                RegistrationHandoffTest.initialRequestWithoutPaymentIgnoresUnexpectedPaymentLink) ;;
    shop/cart) required=(PurchasedCartTest.checkoutSubtractsOrderedQuantitiesAndKeepsLaterAdditions) ;;
    shop/order) required=(OrderHandoffTest.storageFailureAfterCreationStillAllowsOpeningTheSameOrder) ;;
    core/intent/impl) required=(OrderUrlTest.orderLinksRequireAnUnambiguousHttpsDestination) ;;
    deeplink/impl) required=(IosWebsiteLinkTest.rejectsAmbiguousPathsAndInvalidIdsBeforeNavigating) ;;
  esac
  if [ "${#required[@]}" -gt 0 ]; then
    for test in "${required[@]}"; do
      grep -E '^\[ *OK *\] ' "$log" | grep -F ".$test " >/dev/null || {
        echo "error: Missing passing test $test"; exit 1
      }
    done
  fi
  total=$((total + count))
done
echo "OK: $total Kotlin/Native tests across ${#modules[@]} modules"
echo "Duration Kotlin/Native: $((SECONDS - started))s"

# Only Dev can run these tests. Prod has a separate, loopback-only fixture suite.
scheme=$(python3 instances/app-ios/Config/check-config.py --scheme dev)
debug_config=$(python3 instances/app-ios/Config/check-config.py --scheme dev --mode Debug)
release_config=$(python3 instances/app-ios/Config/check-config.py --scheme dev --mode Release)
suite=quick
if [ "$release" = yes ]; then suite=release; fi
if [ "$stress" = yes ]; then suite=stress; fi
args=(-hideShellScriptEnvironment -project instances/app-ios/SportSauce.xcodeproj -scheme "$scheme" -derivedDataPath "$derived")
debug="$derived/Build/Products/$debug_config-iphonesimulator/SportSauce.app"

test_simulator() {
  local config="$1" log="$results/$1.log" tests=(-parallel-testing-enabled NO)
  local started=$SECONDS
  local app="$derived/Build/Products/$config-iphonesimulator/SportSauce.app"
  if [ "$stress" = no ]; then
    tests+=(-skip-testing:SportSauceUITests/StabilityTests -skip-testing:SportSauceUITests/LayoutTests)
  fi
  if [ "$release" = no ]; then tests+=(-skip-testing:SportSauceUITests/GuestRouteTests); fi
  echo "Testing $config on iOS Simulator"
  if ! xcodebuild "${args[@]}" -configuration "$config" -destination "id=$device" \
    -resultBundlePath "$results/$config.xcresult" \
    "${tests[@]}" test 2>&1 | tee "$log"; then
    python3 instances/app-ios/Config/diagnostics.py "$log"
    # Do not capture the home screen or other apps on a developer's simulator.
    if [ -z "${IOS_SIMULATOR_UDID:-}" ] || [ "${IOS_FIXTURE_DEVICE:-}" = "$device" ]; then
      xcrun simctl io "$device" screenshot "$results/$config.png" || true
    fi
    return 1
  fi
  python3 instances/app-ios/Config/check-tests.py "$log" "$suite" "${config%%-*}"
  python3 instances/app-ios/Config/check-app.py "$app" IOSSIMULATOR dev "$debug"
  echo "Duration $config: $((SECONDS - started))s"
}

test_simulator "$debug_config"
if [ "$release" = yes ]; then test_simulator "$release_config"; fi
if [ "$phone" = yes ]; then
  echo "Building unsigned Release-Dev for iPhone"
  xcodebuild "${args[@]}" -configuration "$release_config" -destination 'generic/platform=iOS' CODE_SIGNING_ALLOWED=NO build
  app="$derived/Build/Products/$release_config-iphoneos/SportSauce.app"
  python3 instances/app-ios/Config/check-app.py "$app" IOS dev
  du -sh "$app"
fi
echo "SportSauce verification passed"
