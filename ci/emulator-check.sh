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
# the first WebView cold start on a software-rendered emulator is slow; give the page time to paint
sleep 35
adb exec-out screencap -p > emulator-launch.png

# The APK installed above was built in the build job with that runner's debug keystore; the test
# run builds its own APK with this runner's keystore, so remove the first one to avoid a
# signature clash (INSTALL_FAILED_UPDATE_INCOMPATIBLE).
adb uninstall com.hazem7deu.germansite || true

gradle :app:connectedDebugAndroidTest --no-daemon --stacktrace

mkdir -p screenshots
for f in app-01-start app-02-lessons app-03-playing; do
  adb exec-out run-as com.hazem7deu.germansite cat "files/$f.png" > "screenshots/$f.png" 2>/dev/null || true
done
ls -l screenshots || true
