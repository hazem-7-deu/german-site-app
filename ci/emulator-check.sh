#!/usr/bin/env bash
# Runs inside the booted emulator: switch the network off, install the APK, open it, then run the
# instrumented test that presses a real play button and watches the audio element advance.
set -euo pipefail

adb shell cmd connectivity airplane-mode enable || true
adb shell svc wifi disable || true
adb shell svc data disable || true
echo "airplane_mode_on=$(adb shell settings get global airplane_mode_on)"
echo "--- INTERNET permission (expected: none requested)"
adb shell dumpsys package com.hazem7deu.germansite | grep -i "permission.INTERNET" || echo "none requested"

adb install -r out/german-site-app-1.0.apk
adb shell am start -W -n com.hazem7deu.germansite/.MainActivity
sleep 15
adb exec-out screencap -p > emulator-launch.png

# The APK installed above was built in the build job with that runner's debug keystore; the test
# run builds its own APK with this runner's keystore, so remove the first one to avoid a
# signature clash (INSTALL_FAILED_UPDATE_INCOMPATIBLE).
adb uninstall com.hazem7deu.germansite || true

gradle :app:connectedDebugAndroidTest --no-daemon --stacktrace

adb pull /sdcard/Android/data/com.hazem7deu.germansite/files/. ./screenshots/ || true
ls -l screenshots || true
