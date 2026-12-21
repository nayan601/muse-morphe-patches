# Agent Setup & Test Runbook — Muse Morphe Patches

This file is written for a coding/device agent helping test the Muse patches on a real Android phone. Follow it in order, use the exact commands, stop when a human action is required, and finish by writing `muse-test-report/TESTER_REPORT.md`.

## Download the test kit from GitHub

- Repository: https://github.com/nayan601/muse-morphe-patches
- Runbook on GitHub: https://github.com/nayan601/muse-morphe-patches/blob/main/AGENT_SETUP.md
- Test-kit release page: https://github.com/nayan601/muse-morphe-patches/releases/tag/test-kit-v1.0.0
- **Direct zip download:**
  https://github.com/nayan601/muse-morphe-patches/releases/download/test-kit-v1.0.0/muse-patch-test-kit-1.0.0.zip

Download and extract the kit with:

```bash
mkdir -p ~/muse-test && cd ~/muse-test
curl -L -o muse-patch-test-kit-1.0.0.zip \
  https://github.com/nayan601/muse-morphe-patches/releases/download/test-kit-v1.0.0/muse-patch-test-kit-1.0.0.zip
unzip -q muse-patch-test-kit-1.0.0.zip
cd muse-patch-test-kit
sha256sum -c SHA256SUMS.txt
export KIT_DIR="$PWD"
```

Alternative using GitHub CLI:

```bash
gh release download test-kit-v1.0.0 \
  --repo nayan601/muse-morphe-patches \
  --pattern muse-patch-test-kit-1.0.0.zip
unzip -q muse-patch-test-kit-1.0.0.zip
cd muse-patch-test-kit
sha256sum -c SHA256SUMS.txt
export KIT_DIR="$PWD"
```

If the direct link is blocked, open the release page in a browser and download `muse-patch-test-kit-1.0.0.zip` from the **Assets** section. All paths below assume you are in the extracted `muse-patch-test-kit` directory (`$KIT_DIR`).

## 0. Mission and key facts

- **App:** Meta Muse, package `com.facebook.aura`, **Android only**.
- **Patches under test:**
  1. `Force country as US` — replaces the SIM/network country resolver with `"us"`.
  2. `Force glasses connect as offered` — makes the glasses feature state return `NOT_SET_UP`.
- **Kit files** (in the extracted kit folder, referred to below as `$KIT_DIR`):
  - `muse-patches-1.0.0-patched.apk` — **preferred test artifact**: Muse `21.0.0.12.138` (version code `1062601645`) already patched and signed with a test key.
  - `muse-patches-1.0.0.mpp` — Morphe patch bundle if patching locally with Morphe Manager/Desktop.
  - `collect-muse-logs.sh` / `collect-muse-logs.bat` — log collectors for a PC with `adb`.
  - `SETUP_AND_TESTING.md` — human-readable tester guide.
  - `SHA256SUMS.txt` — expected checksums.
- **Diagnostic log tag:** `MuseMorphe`. Expected lines when patched code executes:
  - `MuseMorphe: ForceUsCountry: returning us`
  - `MuseMorphe: ForceGlasses: returning NOT_SET_UP`
- The pre-patched APK is built from Muse `21.0.0.12.138`. It uses a different signing key than the official Play Store app.

## 1. Safety and human-only steps

Do **not** attempt these yourself; ask the phone owner and wait:

- Unlocking the phone and tapping **Allow** on the USB debugging prompt.
- Any Play Protect / unknown-app install confirmation.
- Entering the Meta account password, 2FA code, or passkey; never ask for passwords in chat or write them to logs.
- Confirming they can sign back into their Meta account before uninstalling the official Muse app (uninstalling removes local app data/session).
- Physically having the Meta glasses charged, powered on, and nearby for the setup flow.
- Confirming they want to uninstall the official app and install the patched one.

**Never upload logs/screenshots/APK to public sites.** Logs may contain account/device identifiers. Keep the report local and send it only to the owner. Do not modify or wipe unrelated apps/data.

## 2. Verify the kit and ADB connection

```bash
cd "$KIT_DIR"
sha256sum -c SHA256SUMS.txt
adb version
adb devices -l
```

- If `adb` is missing, install Android platform-tools and add `adb` to `PATH`.
- If `adb devices` is empty: ask the human to connect the phone with a USB data cable, enable **Developer options → USB debugging**, unlock the phone, and tap **Allow**.
- If the state is `unauthorized`: ask them to accept the prompt; then run `adb kill-server && adb start-server && adb devices -l`.
- If several devices are listed, set `ANDROID_SERIAL=<serial>` for all commands or pass `adb -s <serial> ...`.

Record initial device/package state:

```bash
adb shell getprop ro.product.manufacturer
adb shell getprop ro.product.model
adb shell getprop ro.build.version.release
adb shell getprop ro.build.version.sdk
adb shell getprop ro.product.cpu.abi
adb shell pm path com.facebook.aura 2>/dev/null || echo "Muse not currently installed"
adb shell dumpsys package com.facebook.aura 2>/dev/null | grep -E 'versionName=|versionCode=' || true
```

## 3. Install the patched app (Option A — recommended)

1. Ask the human to confirm they can sign back into Meta and have glasses ready.
2. Uninstall any official/previous Muse install:
   ```bash
   adb uninstall com.facebook.aura
   ```
   If it says `Failure [not installed]`, continue.
3. Install the patched APK:
   ```bash
   adb install muse-patches-1.0.0-patched.apk
   ```
   - If a Play Protect prompt appears, ask the human to tap **More details → Install anyway**. If using the phone UI, they may prefer copying the APK to the phone and installing it there.
   - Success output must say `Success`.
4. Verify the installed version and that the package exists:
   ```bash
   adb shell pm path com.facebook.aura
   adb shell dumpsys package com.facebook.aura | grep -E 'versionName=|versionCode=|firstInstallTime=|lastUpdateTime=' | head -10
   ```
   Expect `versionName=21.0.0.12.138` and `versionCode=1062601645`.
5. Optional sanity check that the installed APK contains the patch logging strings:
   ```bash
   mkdir -p /tmp/muse-apk-check
   APK_ON_PHONE="$(adb shell pm path com.facebook.aura | head -1 | tr -d '\r' | sed 's/^package://')"
   adb pull "$APK_ON_PHONE" /tmp/muse-apk-check/base.apk
   unzip -p /tmp/muse-apk-check/base.apk 'classes*.dex' | strings | grep -E 'ForceUsCountry: returning us|ForceGlasses: returning NOT_SET_UP'
   ```
   Expect both strings to be printed. (If `strings` is unavailable, skip this check.)

### Option B — Apply the `.mpp` patch yourself with Morphe

Use only if the pre-patched APK cannot be installed or the human prefers using Morphe:

1. Install/open **Morphe Manager** or **Morphe Desktop** and load `muse-patches-1.0.0.mpp` as a local patch bundle/source.
2. Select Muse (`com.facebook.aura`) version `21.0.0.12.138` (`1062601645`) and enable both patches:
   - `Force glasses connect as offered`
   - `Force country as US`
3. Patch and install the resulting APK. Uninstall the official Muse first if the signature mismatch blocks installation.
4. Continue with the same verification and log steps below.

## 4. Run the test on the phone (human interaction)

Prepare a clean log window, then let the human do the test:

```bash
adb logcat -c
adb logcat -b crash -c 2>/dev/null || true
adb shell am force-stop com.facebook.aura
```

Now ask the human to:

1. Unlock the phone and open **Muse** (`com.facebook.aura`), signing in with their Meta account / 2FA.
2. Go to the **devices / glasses / settings** screen where the glasses connect option normally appears.
3. Check whether a **glasses / connect** row or button is visible. Take a screenshot if useful.
4. If visible, tap it and try to open the glasses setup flow. Follow it and attempt pairing with the charged, powered-on Meta glasses.
5. If an error appears, screenshot the exact message. If the app crashes, note what they were doing.
6. Note their network state: Wi-Fi vs mobile data, VPN on/off and country if any, and Meta account country if known.
7. When finished, tell the agent to collect logs.

While waiting, do not run `adb logcat -c` again. When the human confirms they are done, capture everything:

```bash
mkdir -p muse-test-report
STAMP="$(date +%Y%m%d-%H%M%S)"
{
  echo "Muse Morphe test log"
  echo "Generated: $(date)"
  echo
  echo "=== Device info ==="
  for prop in ro.product.manufacturer ro.product.model ro.product.device ro.build.version.release ro.build.version.sdk ro.product.cpu.abi; do
    printf '%s: ' "$prop"
    adb shell getprop "$prop" | tr -d '\r'
  done
  echo
  echo "=== Muse package info ==="
  adb shell dumpsys package com.facebook.aura | grep -E 'versionName=|versionCode=|firstInstallTime=|lastUpdateTime=|signatures=|Package \[|codePath=' | head -30
  echo
  echo "=== Current focused activity ==="
  adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity|ResumedActivity' | head -10
  echo
  echo "=== Patch execution logs (tag: MuseMorphe) ==="
  adb logcat -d -v time -s MuseMorphe:I
  echo
  echo "=== Recent crash buffer ==="
  adb logcat -d -v time -b crash -t 400
  echo
  echo "=== Recent main logcat (last 8000 lines) ==="
  adb logcat -d -v time -t 8000
} > "muse-test-report/muse-log-$STAMP.txt" 2>&1

# Screenshot of current phone screen (may fail if phone is locked)
adb exec-out screencap -p > "muse-test-report/muse-screen-$STAMP.png" || true
if [ ! -s "muse-test-report/muse-screen-$STAMP.png" ]; then rm -f "muse-test-report/muse-screen-$STAMP.png"; fi

# Quick patch-log check
grep -E 'MuseMorphe|FATAL EXCEPTION|AndroidRuntime' "muse-test-report/muse-log-$STAMP.txt" | tail -40 || true
```

On Linux/macOS/Windows with `adb`, `collect-muse-logs.sh` or `collect-muse-logs.bat` does the same capture interactively.

If the app crashed, also check the crash buffer:

```bash
adb logcat -d -b crash -v time | tail -200
```

## 5. Interpret the results

| Observation | Meaning / next step |
|---|---|
| Both `ForceUsCountry: returning us` and `ForceGlasses: returning NOT_SET_UP` appear | Both patched methods executed. Judge UI/pairing outcome from human observations and screenshots. |
| Only `ForceUsCountry: returning us` appears | Country patch ran; glasses-state method was not reached during the test (or app state avoids it). Report exactly which screens were opened. |
| No `MuseMorphe` lines at all | Official unpatched app may still be installed, or the app did not call these methods. Re-check installed APK strings/signature and repeat capture while navigating to the glasses screen. |
| App crashes at launch or during setup | Include crash buffer snippet and phone/Android version; do not keep retrying blindly. |
| Glasses row appears and setup opens | Patches worked at the app level. Record whether server/pairing succeeds or shows an error. |
| Glasses row appears but setup doesn't open / error shown | Capture exact error text/screenshot and logcat; this is useful finding for next patch iteration. |

## 6. Produce the report

Write `muse-test-report/TESTER_REPORT.md` using this exact template:

```markdown
# Muse Morphe Test Report

- Date/time and timezone:
- Tester:
- Device make/model:
- Android version (SDK):
- ABI:
- Muse version / versionCode:
- Install method: pre-patched APK / Morphe .mpp
- SHA256SUMS check passed: yes/no
- App launch result: OK / crashes (describe)
- Glasses/connect row visible: yes/no/not sure
- Tapping it opens setup flow: yes/no + exact error text
- Glasses pairing/connection result: success/failed/not attempted + exact error
- Network during test: Wi-Fi/mobile; VPN on/off + country
- Meta account country (if known):
- Patch log markers observed:
  - ForceUsCountry: yes/no
  - ForceGlasses: yes/no
- Crash logs present: yes/no
- Key observations (timeline of screens):
- Files attached: muse-log-*.txt, screenshots, TESTER_REPORT.md
```

Then zip the report folder and tell the owner where it is:

```bash
zip -r muse-test-report.zip muse-test-report
ls -lh muse-test-report.zip
```

Send back:
1. `muse-test-report.zip` (logs, screenshots, report)
2. Confirmation of the final answers in `TESTER_REPORT.md`
3. Any additional phone screenshots/video of the glasses screen or error dialogs.

Remind the human to review logs before sharing publicly; logs can contain device/account identifiers. Never include passwords or 2FA codes in the report.

## 7. Optional — rebuild from source (for maintainers)

If the agent has the source repo on a machine with JDK 21 and Gradle:

```bash
cd muse-morphe-patches
gradle clean :patches:buildAndroid :patches:generatePatchesList --no-daemon
# Bundle: patches/build/libs/patches-1.0.0.mpp
```

If the Gradle wrapper cannot download its distribution, use an installed/extracted Gradle 9.9.4 binary instead of `./gradlew`. The pre-patched test APK in this kit was produced by applying the `.mpp` to Muse `21.0.0.12.138` with the Morphe patcher and signing it with a test key. If a future test build is signed with a different key, uninstall the previous build before installing it. (On Windows without `sha256sum`, use Git Bash/WSL or verify with PowerShell `Get-FileHash`.)
