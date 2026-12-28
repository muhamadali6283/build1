#!/usr/bin/env bash
# Env dari workflow: BUILD_TYPE, PERF_MODE, ENGINE, PROJECT_DIR
set -euo pipefail

TYPE="${BUILD_TYPE:-release}"
[ "$TYPE" = "debug" ] || TYPE=release
cd "${PROJECT_DIR:-project}"

if [ "${ENGINE:-flutter}" = "native" ]; then
  S=$(find . -maxdepth 4 \( -name settings.gradle -o -name settings.gradle.kts \) \
      | awk '{print length, $0}' | sort -n | head -n1 | cut -d' ' -f2-)
  [ -n "$S" ] || { echo "settings.gradle tidak ditemukan"; exit 1; }
  cd "$(dirname "$S")"
  TASK="assemble${TYPE^}"
  if [ -f gradlew ]; then
    sed -i 's/\r$//' gradlew
    bash gradlew "$TASK" --stacktrace
  else
    # Tanpa gradlew: pakai Gradle 8.11.1 (cocok untuk AGP 8.7.x)
    V=8.11.1
    curl -fsSL -o /tmp/gradle.zip "https://services.gradle.org/distributions/gradle-$V-bin.zip"
    unzip -q -o /tmp/gradle.zip -d /tmp
    "/tmp/gradle-$V/bin/gradle" "$TASK" --stacktrace
  fi
  APK=$(find . -path "*/outputs/apk/*" -name "*.apk" | head -n1)
else
  if [ "${PERF_MODE:-fast}" = "low" ]; then
    ABI="android-arm,android-arm64"
  else
    ABI="android-arm64"
  fi
  flutter pub get
  flutter build apk "--$TYPE" --target-platform "$ABI"
  APK="build/app/outputs/flutter-apk/app-$TYPE.apk"
fi

[ -n "$APK" ] && [ -f "$APK" ] || { echo "APK tidak ditemukan"; exit 1; }
echo "apk_path=$(realpath "$APK")" >> "$GITHUB_OUTPUT"
