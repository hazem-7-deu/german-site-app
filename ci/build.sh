#!/usr/bin/env bash
# Builds the debug APK, the instrumentation test APK, and publishes the APK as the v1.0 release asset.
set -euo pipefail

gradle :app:assembleDebug :app:assembleDebugAndroidTest --no-daemon --stacktrace

mkdir -p out
cp app/build/outputs/apk/debug/app-debug.apk out/german-site-app-1.0.apk
ls -l out
echo "apk_size_mb=$(du -m out/german-site-app-1.0.apk | cut -f1)"

gh release create v1.0 --title "German study app 1.0" --notes-file RELEASE_NOTES.md || true
gh release upload v1.0 out/german-site-app-1.0.apk --clobber
gh release view v1.0 --json assets --jq '.assets[] | {name, size}'
