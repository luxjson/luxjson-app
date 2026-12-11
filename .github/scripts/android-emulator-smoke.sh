#!/usr/bin/env bash
set -Eeuo pipefail

DIAGNOSTICS_DIR="${GITHUB_WORKSPACE:-$PWD}/diagnostics"
mkdir -p "$DIAGNOSTICS_DIR"

# Keep the emulator useful even when instrumentation assertions fail:
# capture the test exit code, then independently install and launch the APK.
set +e
gradle --no-daemon connectedDebugAndroidTest --console=plain 2>&1 \
  | tee "$DIAGNOSTICS_DIR/connected-debug-android-test.log"
test_status=${PIPESTATUS[0]}
set -e

APK="${GITHUB_WORKSPACE:-$PWD}/app/build/outputs/apk/debug/app-debug.apk"
if [[ ! -s "$APK" ]]; then
  echo "Debug APK is missing or empty: $APK" >&2
  exit 1
fi

echo "Reconnecting Android Debug Bridge after instrumentation..."
adb start-server >/dev/null 2>&1 || true
for attempt in $(seq 1 30); do
  if adb devices | grep -q "[[:space:]]device$"; then break; fi
  adb reconnect device >/dev/null 2>&1 || true
  sleep 2
done
if ! adb devices | grep -q "[[:space:]]device$"; then
  adb devices -l || true
  echo "No online emulator is available for standalone APK startup." >&2
  exit 1
fi
adb wait-for-device
BOOTED=""
for attempt in $(seq 1 60); do
  BOOTED="$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
  [[ "$BOOTED" == "1" ]] && break
  sleep 2
done
if [[ "$BOOTED" != "1" ]]; then
  echo "Android emulator did not finish booting after instrumentation." >&2
  exit 1
fi
echo "Installing APK: $APK"
ls -lh "$APK"
adb install -r "$APK"
adb logcat -c
adb shell am force-stop com.luxjson
adb shell am start -W -n com.luxjson/.MainActivity
sleep 20

adb exec-out screencap -p > "$DIAGNOSTICS_DIR/luxjson-home.png"
adb shell dumpsys activity activities > "$DIAGNOSTICS_DIR/activities-after-launch.txt"

PID="$(adb shell pidof com.luxjson | tr -d '\r')"
if [[ -z "$PID" ]]; then
  echo "The app process is not running after launch." >&2
  adb logcat -d -t 6000 > "$DIAGNOSTICS_DIR/android-startup.log" || true
  exit 1
fi

if ! adb shell dumpsys activity activities \
  | grep -E "mResumedActivity|topResumedActivity" \
  | grep -q "com.luxjson"; then
  echo "The app process exists but its Activity is not resumed." >&2
  adb logcat -d -t 6000 > "$DIAGNOSTICS_DIR/android-startup.log" || true
  exit 1
fi

adb logcat -d -t 6000 > "$DIAGNOSTICS_DIR/android-startup.log"
if grep -E "FATAL EXCEPTION|Fatal signal|Process: com.luxjson" "$DIAGNOSTICS_DIR/android-startup.log"; then
  echo "A fatal error was detected after launching the standalone APK." >&2
  exit 1
fi

# A failed UI test must remain a failed CI result even when startup succeeds.
exit "$test_status"
