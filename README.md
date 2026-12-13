# German study app (offline Android app of the German site)

A small WebView shell around the site in [hazem-7-deu/german-site](https://github.com/hazem-7-deu/german-site):
the same page, the same order, the same design, with all 1149 recordings bundled in the APK so it
works with no internet.

**Download:** [german-site-app-1.0.apk](https://github.com/hazem-7-deu/german-site-app/releases/latest/download/german-site-app-1.0.apk)
(42 MB, Android 5.0 or newer; built and checked on Android 14)

## What is inside

- `app/src/main/assets/site/` — `index.html`, the `a/` recordings, `fonts.css` + `fonts/`.
  The only change to the site is the Google Fonts `@import` pointing at the bundled `fonts.css`
  instead of `fonts.googleapis.com`, so the design does not fall back to system fonts offline.
- `app/src/main/java/com/hazem7deu/germansite/MainActivity.java` — WebView served through
  `WebViewAssetLoader` on `https://appassets.androidplatform.net/assets/site/index.html`.
- The manifest has **no INTERNET permission**, so the app cannot reach the network at all.
- `app/src/androidTest/.../OfflineSmokeTest.java` — emulator test: page opens, 500+ sentence rows,
  the real play button starts a recording and its `currentTime` advances.

## Build

CI does it: `.github/workflows/build.yml` builds `:app:assembleDebug` on a GitHub runner and uploads
`german-site-app-1.0.apk` to the `v1.0` release, then runs the emulator check with the network off.

Locally (needs JDK 17 and the Android SDK):

```
gradle :app:assembleDebug
```

## Updating the site content

```
tools/sync-site.sh /path/to/german-site
```

It re-copies `index.html` and `a/`, re-applies the local font `@import`, then commit and push;
the workflow rebuilds the APK and replaces the release asset.
