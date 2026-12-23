#!/usr/bin/env bash
# Called only by the Android build jobs, after configure-sportsauce and setup-build.
set -euo pipefail

check_baseline_profile() {
  local archive=$1 path size
  case "$archive" in
    *.apk) path=assets/dexopt/baseline.prof ;;
    *.aab) path=BUNDLE-METADATA/com.android.tools.build.profiles/baseline.prof ;;
  esac
  # Dependencies can contribute a binary profile even if the app rules are missing.
  if [[ ! -s instances/app-android/src/main/baseline-prof.txt ]]; then
    echo "::warning::SportSauce Baseline Profile rules are missing or empty"
  fi
  if ! size=$(unzip -p "$archive" "$path" 2>/dev/null | wc -c) || (( size == 0 )); then
    echo "::warning::Missing or empty $path in ${archive##*/}"
  fi
}

distribution=$1
platform=$2
case "$distribution:$platform" in
  dev:android|dev:both|prod:android) channel=Github ;;
  dev:android-play-bundle|dev:android-play-internal|prod:android-play-internal) channel=GooglePlay ;;
  *) echo "::error::Unsupported Android build combination"; exit 1 ;;
esac

name=$VERSION_NAME
notes=.github/whatsnew
config=secrets.properties
flavor=Prod
dev_flag=
if [[ "$distribution" == dev ]]; then
  name+=-dev
  notes+=/dev
  config=secrets.dev.properties
  flavor=Dev
  dev_flag=--dev
  certificate=BF:15:28:0C:F8:55:21:2C:2F:F7:E9:7B:79:BD:A0:27:EA:B8:D3:BA:A8:D5:7D:51:AC:1F:7C:B0:AA:C6:BC:57
else
  certificate=E5:75:0F:05:4D:DF:3C:D2:24:B4:02:AC:6A:55:82:23:66:DF:6D:9E:88:39:4E:66:7D:FC:B1:62:1F:C9:CA:9E
fi

required=(KEYSTORE_BASE64 STORE_PASSWORD64 KEY_ALIAS64 KEY_PASSWORD64)
if [[ "$distribution" == prod || "$channel" == GooglePlay || -n "$TRACER_APPLICATION_TOKEN$TRACER_PLUGIN_TOKEN" ]]; then
  required+=(TRACER_APPLICATION_TOKEN TRACER_PLUGIN_TOKEN)
fi
for key in "${required[@]}"; do
  if [[ -z "${!key:-}" ]]; then
    echo "::error::Missing $key for $distribution $channel"
    exit 1
  fi
done

umask 077
keystore=$(mktemp "$RUNNER_TEMP/sportsauce-$distribution.XXXXXXXX")
# Gradle decodes the three *64 properties. Restore the original config even on failure.
cp "$config" "$keystore.properties"
trap 'rm -f "$keystore"; mv -f "$keystore.properties" "$config"' EXIT
printf '%s' "$KEYSTORE_BASE64" | base64 --decode > "$keystore"
test -s "$keystore"
printf '%s\n' \
  "storeFile=$keystore" \
  "storePassword64=$STORE_PASSWORD64" \
  "keyAlias64=$KEY_ALIAS64" \
  "keyPassword64=$KEY_PASSWORD64" \
  "tracer.application.token=$TRACER_APPLICATION_TOKEN" \
  "tracer.plugin.token=$TRACER_PLUGIN_TOKEN" >> "$config"

variant="${distribution}${channel}Release"
outputs=instances/app-android/build/outputs
if [[ "$channel" == Github ]]; then
  ./gradlew ":instances:app-android:assemble${flavor}${channel}Release" --no-configuration-cache
  apk="$outputs/apk/${distribution}Github/release/Sportsauce-$name-$VERSION_CODE.apk"
  python3 .github/scripts/verify_android_manifest.py "$variant" --verify-tracer \
    --apk "$apk" --aapt2 "$ANDROID_BUILD_TOOLS/aapt2"
  "$ANDROID_BUILD_TOOLS/apksigner" verify "$apk"
  check_baseline_profile "$apk"
  python3 .github/scripts/verify_github_apk.py ${dev_flag:+"$dev_flag"} --aapt "$ANDROID_BUILD_TOOLS/aapt" \
    --apk "$apk" --version "$VERSION_NAME" --build "$VERSION_CODE"
  printf 'Android %s · build %s · %s\n' "$name" "$VERSION_CODE" "$GITHUB_SHA" >> "$GITHUB_STEP_SUMMARY"
  exit 0
fi

args=(":instances:app-android:bundle${flavor}${channel}Release" --no-configuration-cache)
if [[ "$platform" == android-play-bundle ]]; then
  args+=(-x :instances:app-android:uploadTracerMappingForDevGooglePlayRelease)
fi
./gradlew "${args[@]}"
python3 .github/scripts/verify_android_manifest.py "$variant" --verify-tracer
python3 .github/scripts/verify_play_updater_mapping.py "$outputs/mapping/$variant/mapping.txt"
aab="$outputs/bundle/$variant/app-android-$distribution-googlePlay-release.aab"
jarsigner -verify "$aab"
check_baseline_profile "$aab"
keytool -J-Duser.language=en -printcert -jarfile "$aab" > "$RUNNER_TEMP/upload-cert.txt"
grep -Fq "SHA256: $certificate" "$RUNNER_TEMP/upload-cert.txt" || {
  echo "::error::Unexpected $distribution upload certificate"
  exit 1
}

python3 .github/scripts/generate_update_notes.py --google-play --source "$notes" \
  --version "$VERSION_NAME" --output "$RUNNER_TEMP/play-notes"
dest="play-$distribution"
mkdir -p "$dest/whatsnew"
cp "$aab" "$dest/"
cp "$RUNNER_TEMP/play-notes/whatsnew-ru-RU" "$dest/whatsnew/"
if [[ "$distribution" == prod ]]; then
  cp "$RUNNER_TEMP/play-notes/whatsnew-en-US" "$dest/whatsnew/"
fi
{
  printf 'AAB %s · build %s · %s\n\n' "$name" "$VERSION_CODE" "$GITHUB_SHA"
  printf 'SHA-256 · %s\n\n' "$(shasum -a 256 "$aab" | cut -d ' ' -f1)"
  if [[ "$platform" == android-play-bundle ]]; then
    echo 'Verification only. Google Play deployment and Tracer mapping upload are disabled.'
  fi
} >> "$GITHUB_STEP_SUMMARY"
