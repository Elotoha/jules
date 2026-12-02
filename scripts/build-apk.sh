#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
: "${sdk:?Définis ANDROID_SDK_ROOT ou ANDROID_HOME vers le SDK Android}"
tools="$sdk/build-tools/35.0.0"
platform="$sdk/platforms/android-35/android.jar"
output=releases/briques-en-piste.apk
key="${BRIQUES_KEYSTORE:-.signing/local-release.p12}"
alias="${BRIQUES_KEY_ALIAS:-briques}"
if [[ -z "${BRIQUES_KEYSTORE:-}" ]]; then
    export BRIQUES_KEY_PASSWORD=android
fi
: "${BRIQUES_KEY_PASSWORD:?Définis BRIQUES_KEY_PASSWORD pour le keystore fourni}"
export BRIQUES_KEY_PASSWORD

mkdir -p build releases
work="$(mktemp -d build/package.XXXXXXXX)"
trap 'rm -rf "$work"' EXIT
unsigned="$work/unsigned.apk"
aligned="$work/aligned.apk"
mkdir -p "$work/classes" "$work/dex" "$work/generated"
"$tools/aapt2" compile --dir app/res -o "$work/resources.zip"
"$tools/aapt2" link -I "$platform" --manifest app/AndroidManifest.xml \
    --java "$work/generated" -o "$unsigned" "$work/resources.zip"
java -m jdk.compiler/com.sun.tools.javac.Main -Xlint:-options -source 8 -target 8 -bootclasspath "$tools/core-lambda-stubs.jar:$platform" \
    -encoding UTF-8 -d "$work/classes" app/src/fr/elotoha/briques/*.java \
    "$work/generated/fr/elotoha/briques/R.java"
mapfile -d '' classes < <(find "$work/classes" -name '*.class' -print0)
"$tools/d8" --min-api 23 --lib "$platform" --output "$work/dex" "${classes[@]}"
(cd "$work/dex" && zip -q "../$(basename "$unsigned")" classes.dex)
"$tools/zipalign" -f -p 4 "$unsigned" "$aligned"

if [[ ! -f "$key" && -z "${BRIQUES_KEYSTORE:-}" ]]; then
    mkdir -p "$(dirname "$key")"
    keytool -genkeypair -keystore "$key" -storetype PKCS12 \
        -storepass:env BRIQUES_KEY_PASSWORD -alias "$alias" \
        -keyalg RSA -keysize 2048 -validity 3650 -dname 'CN=Briques en Piste'
fi
"$tools/apksigner" sign --ks "$key" --ks-key-alias "$alias" \
    --ks-pass env:BRIQUES_KEY_PASSWORD --v4-signing-enabled false \
    --out "$work/signed.apk" "$aligned"
"$tools/apksigner" verify --verbose "$work/signed.apk"
chmod 644 "$work/signed.apk"
mv "$work/signed.apk" "$output"
printf '%s\n' "$output"
