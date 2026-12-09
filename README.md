# Mongo TV Launcher — a custom Google TV home screen

A minimal, clean home screen for Google TV / Android TV, built with
Jetpack Compose for TV. No recommendations, no ads, no "For You" rows —
just your apps in a grid you control, navigable with the remote's D-pad.

This is a **starter project**, built for Tyler on 9 Dec 2026. It has not
been compiled here — the first build happens in GitHub Actions (free)
once it's pushed, or in Android Studio on a laptop.

## What it does

- Lists every launchable app installed on the TV in a grid, with its
  real icon and name, sorted alphabetically
- D-pad friendly: focus is obvious, cards scale up when focused
- A clock and date in the header, and a Settings tile
- Dark, calm look — easy to restyle (colours live in `MainActivity.kt`)

## How GitHub gets it onto the TV

GitHub hosts the source. It can't install source on a TV — it installs
the built app file (APK). The flow is:

1. Push this project to a repo on GitHub (e.g. `F1RE7ECH/mongo-tv-launcher`)
2. GitHub Actions builds the APK automatically on every push
   (`.github/workflows/build-apk.yml`) — no Android Studio needed
3. Push a tag like `v0.1` and Actions attaches the APK to a GitHub
   Release, so the TV can download it from a stable link
4. On the TV, install the APK by sideloading:
   - **Downloader app:** enter the Release APK link, install, allow
     "unknown sources" for Downloader once
   - **Send Files to TV** from your phone, or a USB stick
   - **From a laptop on the same Wi-Fi:** enable Developer Options >
     ADB debugging on the TV, then
     `adb connect <tv-ip>:5555` and `adb install -r mongo-tv-debug.apk`

## Making it the home screen

Google locks the default launcher on Google TV — there is no setting
to pick a different home app. Three levels, easiest first:

1. **Try tonight, no code:** install **Projectivy Launcher** from the
   Play Store on the TV. It's a clean customisable home screen and its
   Home-button override makes it act as the home screen.
2. **Use this launcher with an override:** install this APK, then use
   Projectivy or Launch Manager to intercept the Home button and open
   this launcher instead.
3. **Full takeover (advanced):** with ADB, disable the stock launcher
   so the TV falls back to this one:
   `adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx`
   (Chromecast with Google TV package name — it differs on TVs with
   Google TV built in, so check first.) Keep ADB handy to re-enable it:
   if the custom launcher breaks, you lose your home screen.

## Building it yourself

- Android Studio: open this folder, let it sync, Run on a TV device
  or emulator (API 21+).
- Command line: `gradle assembleDebug` (Gradle 8.9+, JDK 17).
  The APK lands in `app/build/outputs/apk/debug/`.

## Customising

- `MainActivity.kt` holds the whole UI: grid columns, colours,
  header, and the app list. Change `COLUMNS` for a denser grid,
  or filter `apps` to pin favourites at the top.
- To hide an app from the grid, filter it out by package name in
  `loadApps()`.

## Versions

- Kotlin 2.2.10, AGP 9.1.1, Gradle 9.3.1
- Compose BOM 2026.09.00, `androidx.tv:tv-material:1.0.0`,
  `androidx.tv:tv-foundation:1.0.0`, `activity-compose:1.13.0`
- minSdk 21, targetSdk 36, compileSdk 37 — runs on Android 5.0+ TVs
