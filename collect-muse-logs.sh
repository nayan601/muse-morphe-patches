#!/usr/bin/env bash
# Collects Muse patch logs, device/package info and a screenshot into a local report folder.
# Nothing is uploaded anywhere.
set -euo pipefail

OUT_DIR="${1:-muse-test-report}"

if ! command -v adb >/dev/null 2>&1; then
    echo "ERROR: adb was not found in PATH."
    echo "Install Android platform-tools (https://developer.android.com/tools/releases/platform-tools) and try again."
    exit 1
fi

ADB=(adb)
if [ -n "${ANDROID_SERIAL:-}" ]; then
    ADB+=(-s "$ANDROID_SERIAL")
fi

"${ADB[@]}" start-server >/dev/null

DEVICES="$("${ADB[@]}" devices | awk 'NR > 1 && $2 == "device" { print $1 }')"
if [ -z "$DEVICES" ]; then
    echo "ERROR: No authorized Android device found."
    echo "1. Connect the phone with USB debugging enabled."
    echo "2. Unlock the phone and tap 'Allow' on the USB debugging prompt."
    echo
    adb devices
    exit 1
fi
if [ "$(printf '%s\n' "$DEVICES" | wc -l | tr -d ' ')" -gt 1 ]; then
    echo "ERROR: More than one Android device is connected."
    echo "Set ANDROID_SERIAL to the device serial and run the script again, for example:"
    echo "  ANDROID_SERIAL=XXXXXXXX ./collect-muse-logs.sh"
    adb devices -l
    exit 1
fi

mkdir -p "$OUT_DIR"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG_FILE="$OUT_DIR/muse-log-$STAMP.txt"
SCREENSHOT="$OUT_DIR/muse-screen-$STAMP.png"

echo "Device: $("${ADB[@]}" shell getprop ro.product.manufacturer | tr -d '\r') $("${ADB[@]}" shell getprop ro.product.model | tr -d '\r')"
echo "Clearing old logs..."
"${ADB[@]}" logcat -c
echo
echo "Now test on the phone:"
echo "  1. Open Muse (com.facebook.aura) and sign in if needed."
echo "  2. Go to the devices/glasses/settings screen."
echo "  3. Check whether the glasses connect row/button is shown."
echo "  4. Tap it and try to start the glasses setup flow."
echo "  5. Take a screenshot of the result screen on the phone if it helps."
echo
read -r -p "Press Enter here AFTER you have finished testing..." _

echo "Collecting logs and screenshot..."
{
    echo "Muse Morphe test log"
    echo "Generated: $(date)"
    echo
    echo "=== Device info ==="
    for prop in ro.product.manufacturer ro.product.model ro.product.device ro.build.version.release ro.build.version.sdk ro.product.cpu.abi; do
        printf '%s: ' "$prop"
        "${ADB[@]}" shell getprop "$prop" 2>/dev/null | tr -d '\r' || true
    done
    echo
    echo "=== Muse package info ==="
    "${ADB[@]}" shell dumpsys package com.facebook.aura 2>/dev/null \
        | grep -E 'versionName=|versionCode=|firstInstallTime=|lastUpdateTime=|signatures=|Package \[|codePath=' \
        | head -30 || true
    echo
    echo "=== Current focused activity ==="
    "${ADB[@]}" shell dumpsys activity activities 2>/dev/null \
        | grep -E 'mResumedActivity|topResumedActivity|ResumedActivity' | head -10 || true
    echo
    echo "=== Patch execution logs (tag: MuseMorphe) ==="
    "${ADB[@]}" logcat -d -v time -s MuseMorphe:I 2>&1 || true
    echo
    echo "=== Recent crash buffer ==="
    "${ADB[@]}" logcat -d -v time -b crash -t 400 2>&1 || true
    echo
    echo "=== Recent main logcat (last 8000 lines) ==="
    "${ADB[@]}" logcat -d -v time -t 8000 2>&1 || true
} > "$LOG_FILE"

if "${ADB[@]}" exec-out screencap -p > "$SCREENSHOT" 2>/dev/null && [ -s "$SCREENSHOT" ]; then
    echo "Screenshot saved: $SCREENSHOT"
else
    rm -f "$SCREENSHOT"
    echo "Screenshot could not be captured (phone may be locked); phone screenshots are still useful."
fi

echo
echo "Done."
echo "Report log: $LOG_FILE"
echo
echo "Quick check for patched methods:"
if grep -q "MuseMorphe" "$LOG_FILE"; then
    grep "MuseMorphe" "$LOG_FILE" | tail -20
else
    echo "  No MuseMorphe log lines found. See SETUP_AND_TESTING.md for what this means."
fi
echo
echo "Zip the '$OUT_DIR' folder (or at least send $LOG_FILE and any screenshots) back to us."
