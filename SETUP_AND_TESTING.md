# Muse Patches — Tester Setup & Report Guide (Android)

This kit is for testing the **Morphe patches for Meta Muse** (`com.facebook.aura`). It is **Android only**.

The patches make two changes in the Muse app:

1. **Force country as US** — makes the app's SIM/network country lookup return `"us"`.
2. **Force glasses connect as offered** — makes the glasses feature state return `NOT_SET_UP`, so Muse offers the glasses setup flow instead of hiding it.

Diagnostic logging is included in both patches. When the patched code runs, it writes lines tagged **`MuseMorphe`** to Android's log:

- `MuseMorphe: ForceUsCountry: returning us`
- `MuseMorphe: ForceGlasses: returning NOT_SET_UP`

We use those lines, plus a logcat capture and screenshots, to see exactly what happened if something does not work.

---

## 1. What is in this kit

| File | What it is |
|---|---|
| `muse-patches-1.0.0-patched.apk` | **Easiest option:** ready-to-install patched Muse APK, built from Muse `21.0.0.12.138` (version code `1062601645`) and signed with a test key. |
| `muse-patches-1.0.0.mpp` | The Morphe patch bundle, for use with Morphe Manager/Desktop if you prefer to apply the patches yourself. |
| `collect-muse-logs.sh` | One-command log collector for Linux/macOS (needs `adb`). |
| `collect-muse-logs.bat` | One-command log collector for Windows (needs `adb`). |
| `SETUP_AND_TESTING.md` | This guide. |

> **Important:** The patched APK has a different signature than the official Muse app. You must **uninstall the official Muse app first**. This removes the app's local data, so make sure you can sign back into your Meta account (email/phone + password + 2FA).
>
> Do **not** use the Play Store to update Muse during testing — updating replaces the patched app with the official unpatched one.

---

## 2. Install the patched app

### Option A — Install the ready patched APK (recommended)

1. On the phone, enable **Install unknown apps** for your file manager/browser (Settings → Apps → Special app access → Install unknown apps).
2. Uninstall the official Muse app (`com.facebook.aura`), or run:
   ```bash
   adb uninstall com.facebook.aura
   ```
3. Install the patched APK:
   - **From a computer with USB debugging:** connect the phone, then run:
     ```bash
     adb install -r muse-patches-1.0.0-patched.apk
     ```
   - **On the phone:** copy `muse-patches-1.0.0-patched.apk` to the phone and tap it. If Play Protect warns about an unknown app, tap **More details → Install anyway**.
4. If installation fails with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, uninstall Muse completely and install again.

### Option B — Apply the `.mpp` patch yourself with Morphe

1. Copy `muse-patches-1.0.0.mpp` to the device/computer where Morphe Manager or Morphe Desktop is installed.
2. Load the `.mpp` bundle as a local patch source/bundle.
3. Select the Muse app (`com.facebook.aura`), version `21.0.0.12.138` (`1062601645`) matching the APK, and enable both patches:
   - **Force glasses connect as offered**
   - **Force country as US**
4. Patch and install the resulting APK. If it will not install over the official app, uninstall the official Muse first.

---

## 3. Test the app

Have the Meta glasses charged, powered on, and nearby. Keep the Meta AI app logged into the same account if you normally use it.

1. Open **Muse** and sign in with your Meta account.
2. Go to the **devices / glasses / settings** area (where the glasses connect option normally appears).
3. Check:
   - Does a **glasses / connect** row or button appear?
   - If yes, tap it and see whether the setup flow opens.
   - Follow the flow and try connecting/pairing the glasses.
   - If an error appears, take a screenshot of the exact message.
4. Note your network at the time: Wi-Fi or mobile data, and whether a VPN is on. Test on your normal connection first; if you have a US VPN available and want to help, also note the result with it on (separately from the normal result).
5. If the app crashes, reopen it once and note what you were doing.

Take screenshots of:
- the Muse devices/glasses screen (whether or not the glasses row appears),
- any setup screen or error message,
- the wrong/blocked screen, if there is one.

---

## 4. Capture logs for us (USB debugging)

We need the logcat output from the phone after trying the test. A helper script is included.

### One-time phone setup

1. On the phone: **Settings → About phone → tap Build number 7 times** to enable Developer options.
2. **Settings → System → Developer options → USB debugging → ON**.
3. Connect the phone to a computer with a USB data cable.
4. Unlock the phone and tap **Allow** on the *“Allow USB debugging?”* prompt (check *Always allow from this computer* if shown).
5. Install **Android platform-tools (`adb`)** on the computer if it is not already installed.
6. Confirm the computer sees the phone:
   ```bash
   adb devices
   ```
   The phone should be listed with state `device` (not `unauthorized`).

### Run the collector (Linux/macOS)

From the folder containing the kit files:

```bash
chmod +x collect-muse-logs.sh
./collect-muse-logs.sh
```

### Run the collector (Windows)

Open Command Prompt in the folder containing the kit files and run:

```bat
collect-muse-logs.bat
```

### What the script does

1. It clears the old logcat buffer.
2. It asks you to test on the phone: open Muse, go to the glasses screen, try the connect flow, and take screenshots.
3. When you return and press **Enter**, it saves a `muse-test-report` folder containing:
   - `muse-log-YYYYMMDD-HHMMSS.txt` — device info, Muse version, `MuseMorphe` patch logs, crash buffer, and a logcat snapshot.
   - `muse-screen-YYYYMMDD-HHMMSS.png` — a screenshot of the phone screen at that moment.
4. It does **not** upload anything; files stay on the computer.

### Manual log collection (if you prefer not to use the script)

```bash
adb logcat -c
# Now reproduce the issue in Muse on the phone.
adb logcat -d -v time -s MuseMorphe:I > muse-patches.txt
adb logcat -d -v time > muse-full-log.txt
```

You can watch the patch logs live while testing:

```bash
adb logcat -s MuseMorphe:I
```

### No computer available?

Use the phone's built-in bug report after reproducing the issue:

**Settings → System → Developer options → Take bug report / Bug report** (wording varies by phone).

Save/share the bug report file along with your screenshots. Also take screenshots/video of exactly what happens in Muse.

---

## 5. What to send back

Please send:

- **Phone details:** manufacturer, model, Android version.
- **Muse version:** e.g. `21.0.0.12.138` (or version code `1062601645`) — the log file includes this.
- **Install method:** Option A (ready patched APK) or Option B (Morphe `.mpp`).
- **Test results:**
  1. Did Muse launch without crashing? Yes / No
  2. Did the glasses/connect row appear? Yes / No (screenshot)
  3. Did tapping it open the setup flow? Yes / No / error text (screenshot)
  4. Did glasses pairing/connection work? Yes / No + exact error message (screenshot)
  5. Network: Wi-Fi/mobile, VPN on/off and country; Meta account country if known.
- **Log report:** the `muse-test-report` folder (zip it) — or at least the `muse-log-*.txt` file.
- **Screenshots** of the glasses screen / setup flow / any errors.

Quick interpretation of the log lines:

- `MuseMorphe: ForceUsCountry: returning us` → the country patch executed.
- `MuseMorphe: ForceGlasses: returning NOT_SET_UP` → the glasses-state patch executed.
- **No `MuseMorphe` lines at all** → either the official app is still installed instead of the patched one, or the app did not call those methods during your test. Tell us exactly which screen you reached.

To zip the report (Linux/macOS):

```bash
zip -r muse-test-report.zip muse-test-report
```

> **Privacy:** logs can contain device identifiers, account IDs, or other personal details. Review before posting them publicly, and never share passwords or 2FA codes. Send the report privately to the person who gave you this kit.

---

## 6. Common problems

| Problem | Fix |
|---|---|
| `adb: no devices found` / `unauthorized` | Unlock the phone, replug the USB data cable, tap **Allow** on the USB debugging prompt. On Windows, install the phone maker's USB driver. Then run `adb kill-server && adb start-server && adb devices`. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Official Muse is still installed (or another patched build with a different key). Run `adb uninstall com.facebook.aura` and install again. |
| `INSTALL_FAILED_INVALID_APK` / parse error | The APK copy is incomplete/corrupted. Re-copy the file; check that its size/SHA-256 match the checksums below. |
| App crashes immediately | Run `adb logcat -d -b crash` and send the output. Also tell us the phone model and Android version. |
| No `MuseMorphe` lines in the log | Confirm the patched APK is installed (uninstall official Muse, reinstall patched APK). Then open the glasses/settings screen once more while capturing logs. |
| Play Protect blocks install | Tap **More details → Install anyway**; temporarily disable Play Protect scanning if needed for the test. |

---

## 7. File checksums (SHA-256)

After downloading/copying the kit, you can verify integrity:

```bash
sha256sum muse-patches-1.0.0-patched.apk muse-patches-1.0.0.mpp
```

Expected values are included with the kit (`SHA256SUMS.txt`).
