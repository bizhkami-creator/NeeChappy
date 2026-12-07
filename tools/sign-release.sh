#!/usr/bin/env bash
# Align, sign and verify the release APK built by `./gradlew :app:assembleRelease`.
# The key never lives in this repository; point to it with environment variables:
#   NEECHAPPY_KEYSTORE                PKCS12 keystore (alias neechappy)
#   NEECHAPPY_KEYSTORE_PASSWORD_FILE  file holding its password (store and key share it)
# Writes NeeChappy-<versionName>.apk and its .sha256 next to the unsigned APK.
set -euo pipefail
repo_root="$(cd "$(dirname "$0")/.." && pwd)"
: "${NEECHAPPY_KEYSTORE:?set NEECHAPPY_KEYSTORE}"
: "${NEECHAPPY_KEYSTORE_PASSWORD_FILE:?set NEECHAPPY_KEYSTORE_PASSWORD_FILE}"

sdk_dir="${ANDROID_HOME:-$(sed -n 's/^sdk.dir=//p' "$repo_root/local.properties" | sed 's/\\:/:/g')}"
build_tools="$sdk_dir/build-tools/$(ls "$sdk_dir/build-tools" | sort -V | tail -n 1)"
ext=""; [[ -f "$build_tools/apksigner.bat" ]] && ext=".bat"
zipalign="$build_tools/zipalign"
apksigner="$build_tools/apksigner$ext"

out_dir="$repo_root/app/build/outputs/apk/release"
unsigned="$out_dir/app-release-unsigned.apk"
[[ -f "$unsigned" ]] || { echo "Build first: ./gradlew :app:assembleRelease" >&2; exit 1; }
version="$(sed -n 's/^ *versionName = "\(.*\)"/\1/p' "$repo_root/app/build.gradle.kts")"
apk="$out_dir/NeeChappy-$version.apk"

# -P 16 keeps native libraries aligned to 16 KB pages, as GPTWake's release workflow did.
"$zipalign" -P 16 -f 4 "$unsigned" "$out_dir/aligned.apk"
# No --key-pass: apksigner then uses the keystore password for the key, which is what a PKCS12
# keystore needs. Passing the same file twice would make it read a second line instead.
"$apksigner" sign --ks "$NEECHAPPY_KEYSTORE" --ks-key-alias neechappy \
  --ks-pass "file:$NEECHAPPY_KEYSTORE_PASSWORD_FILE" \
  --out "$apk" "$out_dir/aligned.apk"
rm -f "$out_dir/aligned.apk" "$apk.idsig"
"$apksigner" verify --verbose --print-certs "$apk"
"$zipalign" -c -P 16 4 "$apk"
hash="$(sha256sum "$apk" | cut -d' ' -f1)"
printf '%s  %s\n' "$hash" "$(basename "$apk")" > "$apk.sha256"
cat "$apk.sha256"
