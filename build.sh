#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [[ -z "$sdk" ]]; then
    echo 'Укажите ANDROID_SDK_ROOT или ANDROID_HOME' >&2
    exit 1
fi
platform="${ANDROID_PLATFORM_JAR:-$sdk/platforms/android-35/android.jar}"
tools="${ANDROID_BUILD_TOOLS:-$sdk/build-tools/35.0.0}"
build="$PWD/build"
key="${APK_KEYSTORE:-$build/diary.jks}"
password="${APK_KEYSTORE_PASSWORD:-android}"

mkdir -p "$build/classes" "$build/dex" "$build/generated"
rm -f "$build/unsigned.apk" "$build/aligned.apk" "$build/diary.apk" "$build/diary.apk.idsig"

"$tools/aapt2" compile --dir res -o "$build/resources.zip"
"$tools/aapt2" link -I "$platform" --manifest AndroidManifest.xml --java "$build/generated" \
    -o "$build/unsigned.apk" "$build/resources.zip"
javac --release 8 -encoding UTF-8 -classpath "$platform" -d "$build/classes" \
    src/ru/local/fooddiary/*.java "$build"/generated/ru/local/fooddiary/R.java
"$tools/d8" --min-api 26 --lib "$platform" --output "$build/dex" \
    "$build"/classes/ru/local/fooddiary/*.class
(cd "$build/dex" && zip -q "$build/unsigned.apk" classes.dex)
"$tools/zipalign" -f -v 4 "$build/unsigned.apk" "$build/aligned.apk" > /dev/null

if [[ ! -f "$key" ]]; then
    keytool -genkeypair -keystore "$key" -storepass "$password" -keypass "$password" \
        -alias diary -keyalg RSA -keysize 2048 -validity 10000 \
        -dname 'CN=Food Diary' >/dev/null
fi
export APK_BUILD_SIGNING_PASSWORD="$password"
"$tools/apksigner" sign --ks "$key" --ks-key-alias diary \
    --ks-pass env:APK_BUILD_SIGNING_PASSWORD --out "$build/diary.apk" "$build/aligned.apk"
"$tools/apksigner" verify --verbose "$build/diary.apk"
