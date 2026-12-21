@echo off
setlocal EnableExtensions

set "OUT_DIR=%~1"
if "%OUT_DIR%"=="" set "OUT_DIR=muse-test-report"

where adb >nul 2>nul
if errorlevel 1 (
    echo ERROR: adb was not found in PATH.
    echo Install Android platform-tools and add the platform-tools folder to PATH, then try again.
    pause
    exit /b 1
)

adb start-server >nul 2>nul
adb devices | findstr /r /c:"device$" >nul
if errorlevel 1 (
    echo ERROR: No authorized Android device found.
    echo 1. Connect the phone with USB debugging enabled.
    echo 2. Unlock the phone and tap Allow on the USB debugging prompt.
    echo.
    adb devices
    pause
    exit /b 1
)

if not exist "%OUT_DIR%" mkdir "%OUT_DIR%"
for /f "usebackq delims=" %%i in (`powershell -NoProfile -Command "Get-Date -Format yyyyMMdd-HHmmss"`) do set "STAMP=%%i"
if "%STAMP%"=="" set "STAMP=report"

set "LOG_FILE=%OUT_DIR%\muse-log-%STAMP%.txt"
set "SCREENSHOT=%OUT_DIR%\muse-screen-%STAMP%.png"

for /f "usebackq delims=" %%m in (`adb shell getprop ro.product.manufacturer`) do set "BRAND=%%m"
for /f "usebackq delims=" %%m in (`adb shell getprop ro.product.model`) do set "MODEL=%%m"
echo Device: %BRAND% %MODEL%
echo Clearing old logs...
adb logcat -c
echo.
echo Now test on the phone:
echo   1. Open Muse (com.facebook.aura) and sign in if needed.
echo   2. Go to the devices/glasses/settings screen.
echo   3. Check whether the glasses connect row/button is shown.
echo   4. Tap it and try to start the glasses setup flow.
echo   5. Take a screenshot of the result screen on the phone if it helps.
echo.
set /p "DUMMY=Press Enter here AFTER you have finished testing..."

echo Collecting logs and screenshot...
call :capture > "%LOG_FILE%" 2>&1
adb exec-out screencap -p > "%SCREENSHOT%" 2>nul
if errorlevel 1 (
    if exist "%SCREENSHOT%" del "%SCREENSHOT%"
    echo Screenshot could not be captured ^(phone may be locked^); phone screenshots are still useful.
) else (
    echo Screenshot saved: %SCREENSHOT%
)

echo.
echo Done.
echo Report log: %LOG_FILE%
echo Zip the "%OUT_DIR%" folder ^(or at least send %LOG_FILE% and any screenshots^) back to us.
pause
exit /b 0

:capture
echo Muse Morphe test log
echo Generated: %DATE% %TIME%
echo.
echo === Device info ===
adb shell getprop ro.product.manufacturer
adb shell getprop ro.product.model
adb shell getprop ro.product.device
echo ro.build.version.release:
adb shell getprop ro.build.version.release
echo ro.build.version.sdk:
adb shell getprop ro.build.version.sdk
echo ro.product.cpu.abi:
adb shell getprop ro.product.cpu.abi
echo.
echo === Muse package info ===
adb shell dumpsys package com.facebook.aura 2>nul | findstr /r /c:"versionName=" /c:"versionCode=" /c:"firstInstallTime=" /c:"lastUpdateTime=" /c:"signatures=" /c:"Package \[" /c:"codePath="
echo.
echo === Current focused activity ===
adb shell dumpsys activity activities 2>nul | findstr /r /c:"mResumedActivity" /c:"topResumedActivity" /c:"ResumedActivity"
echo.
echo === Patch execution logs (tag: MuseMorphe) ===
adb logcat -d -v time -s MuseMorphe:I
echo.
echo === Recent crash buffer ===
adb logcat -d -v time -b crash -t 400
echo.
echo === Recent main logcat (last 8000 lines) ===
adb logcat -d -v time -t 8000
exit /b 0
