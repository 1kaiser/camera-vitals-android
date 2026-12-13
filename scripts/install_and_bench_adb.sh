#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK_PATH="$ROOT_DIR/app/build/outputs/apk/debug/app-debug.apk"
PKG="com.example.cameravitals"
BENCH_REMOTE="/sdcard/Android/data/$PKG/files/bench/vitals_bench_result.json"

if command -v adb >/dev/null 2>&1; then
  ADB="adb"
elif [ -n "${ANDROID_HOME:-}" ] && [ -x "$ANDROID_HOME/platform-tools/adb" ]; then
  ADB="$ANDROID_HOME/platform-tools/adb"
elif [ -x "$HOME/Android/Sdk/platform-tools/adb" ]; then
  ADB="$HOME/Android/Sdk/platform-tools/adb"
else
  echo "ERROR: adb not found in PATH, \$ANDROID_HOME, or \$HOME/Android/Sdk/platform-tools."
  exit 1
fi

SERIAL="$($ADB devices | awk 'NR>1 && $2=="device" {print $1; exit}')"
if [ -z "$SERIAL" ]; then
  echo "ERROR: No online ADB device detected. Connect USB or Wireless Debugging first:"
  $ADB devices -l
  exit 1
fi

if [ ! -f "$APK_PATH" ]; then
  echo "Building debug APK..."
  "$ROOT_DIR/gradlew" -p "$ROOT_DIR" --max-workers=3 :app:assembleDebug
fi

echo "Installing $APK_PATH on $SERIAL..."
INSTALL_OUT=""
if ! INSTALL_OUT="$($ADB -s "$SERIAL" install -r "$APK_PATH" 2>&1)"; then
  echo "$INSTALL_OUT"
  if echo "$INSTALL_OUT" | grep -q "INSTALL_FAILED_UPDATE_INCOMPATIBLE"; then
    echo "Signature mismatch detected; uninstalling old $PKG and retrying..."
    $ADB -s "$SERIAL" uninstall "$PKG" || true
    $ADB -s "$SERIAL" install "$APK_PATH"
  elif echo "$INSTALL_OUT" | grep -q "INSTALL_FAILED_USER_RESTRICTED"; then
    echo "ERROR: HyperOS canceled USB/Wireless install. Unlock phone and tap Install when prompted."
    exit 1
  else
    exit 1
  fi
else
  echo "$INSTALL_OUT"
fi

$ADB -s "$SERIAL" shell pm grant "$PKG" android.permission.CAMERA || true
$ADB -s "$SERIAL" shell rm -f "$BENCH_REMOTE"
$ADB -s "$SERIAL" logcat -c
$ADB -s "$SERIAL" shell am start -S -n "$PKG/.MainActivity" --ez run_bench true --es mode dual_rppg

echo "Waiting for on-device benchmark result..."
for i in $(seq 1 25); do
  sleep 1
  if $ADB -s "$SERIAL" shell test -f "$BENCH_REMOTE"; then
    echo "Benchmark ready after ${i}s:"
    $ADB -s "$SERIAL" shell cat "$BENCH_REMOTE"
    echo ""
    break
  fi
done

if [ "${1:-}" = "--screenshots" ]; then
  OUT_DIR="$ROOT_DIR/docs/images"
  mkdir -p "$OUT_DIR"
  for mode in finger_ppg dual_rppg; do
    $ADB -s "$SERIAL" shell am start -S -n "$PKG/.MainActivity" --es mode "$mode"
    sleep 3
    name=$([ "$mode" = "finger_ppg" ] && echo "android_redmi13c_ppg.png" || echo "android_redmi13c_dual.png")
    $ADB -s "$SERIAL" exec-out screencap -p > "$OUT_DIR/$name"
    echo "Captured $OUT_DIR/$name"
  done
fi
