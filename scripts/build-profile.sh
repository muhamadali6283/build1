#!/usr/bin/env bash
set -euo pipefail

BUILD_TYPE="${BUILD_TYPE:-release}"
PERF_MODE="${PERF_MODE:-fast}"
ENGINE="${ENGINE:-flutter}"
PROJECT_DIR="${PROJECT_DIR:-project}"
ROOT="$(pwd)"

emit() { echo "apk_path=$1" >> "${GITHUB_OUTPUT:-/dev/null}"; echo "APK: $1"; }

sign_if_needed() {
  local apk="$1"
  case "$apk" in
    *unsigned*)
      local bt; bt="$(ls -d "${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"/build-tools/* | sort -V | tail -n1)"
      keytool -genkeypair -keystore "$ROOT/debug.keystore" -storepass android -keypass android \
        -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1 || true
      local out="${apk/unsigned/signed}"
      "$bt/apksigner" sign --ks "$ROOT/debug.keystore" --ks-pass pass:android --key-pass pass:android \
        --out "$out" "$apk"
      echo "$out" ;;
    *) echo "$apk" ;;
  esac
}

if [ "$ENGINE" = "native" ]; then
  S="$(find "$PROJECT_DIR" -maxdepth 4 \( -name settings.gradle -o -name settings.gradle.kts \) | head -n1)"
  [ -n "$S" ] || { echo "settings.gradle tidak ditemukan di ZIP"; exit 1; }
  cd "$(dirname "$S")"
  [ -f gradlew ] && chmod +x gradlew
  G="./gradlew"; [ -f gradlew ] || G="gradle"
  TASK="assembleRelease"; [ "$BUILD_TYPE" = "debug" ] && TASK="assembleDebug"
  $G "$TASK" --no-daemon --stacktrace || { $G clean --no-daemon || true; $G "$TASK" --no-daemon --stacktrace; }
  APK="$(find . -path '*build/outputs/apk*' -name '*.apk' | grep -i "$BUILD_TYPE" | head -n1)"
  [ -n "$APK" ] || { echo "APK hasil build tidak ditemukan"; exit 1; }
  APK="$(sign_if_needed "$(realpath "$APK")")"
  emit "$APK"
  exit 0
fi

cd "$PROJECT_DIR"
flutter --version
flutter pub get

if [ "$PERF_MODE" = "low" ]; then PLAT="android-arm,android-arm64"; else PLAT="android-arm64"; fi
build() { flutter build apk "--$BUILD_TYPE" --target-platform "$PLAT"; }
build || { echo "Build gagal, coba ulang dengan state bersih..."; flutter clean; flutter pub get; build; }

APK="$(realpath "build/app/outputs/flutter-apk/app-$BUILD_TYPE.apk")"
[ -f "$APK" ] || { echo "APK tidak ditemukan: $APK"; exit 1; }
emit "$APK"
