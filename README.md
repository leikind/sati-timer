# Sati Timer

A simple meditation timer app for Android.

## About

Sati Timer is a minimalist meditation app designed to provide a peaceful and distraction-free meditation experience.

## Screenshots

<img src="docs/1.png" width="300" alt="Screenshot 1"> <img src="docs/2.png" width="300" alt="Screenshot 2"> <img src="docs/3.png" width="300" alt="Screenshot 3">


## Android Compatibility

This app is built for **Android 8.0+ (API level 26 and above)**.

## Build

You need JDK 21 and the Android SDK with platform `android-37.2`
(`sdkmanager "platforms;android-37.2"`). Set `ANDROID_HOME`, or write `sdk.dir=...` in
`local.properties`.

```sh
./gradlew assembleDebug
```

This runs the unit tests first, so a failing test stops the build before you can install it. The APK
is at `app/build/outputs/apk/debug/app-debug.apk`.

Checks: `bin/test` runs ktlint, detekt, the unit tests and Android Lint.

## Code style and checks

- **ktlint** with the `ktlint_official` style and the Compose Rules checks formatting and Compose
  usage. `./gradlew ktlintFormat` fixes most findings by itself. Settings are in `.editorconfig`.
- **detekt** with the Compose Rules looks for code smells: long or complex functions, magic numbers,
  swallowed exceptions. Settings are in `config/detekt/detekt.yml`. `config/detekt/baseline.xml`
  lists the findings that existed when detekt was added; only new findings fail the check. Fix one
  and run `./gradlew detektBaseline` to drop it from the list.
- **Android Lint** checks Android-specific issues.

## Install on your phone

1. On the phone, turn on Developer options (Settings › About phone › tap Build number 7 times),
   then turn on USB debugging in Settings › System › Developer options.
2. Connect the phone with USB and accept the prompt on the phone. `adb devices` must list it.
3. Install, or update over an older version, and start the app:

   ```sh
   bin/install-phone
   ```

   With more than one phone connected, pass its serial from `adb devices`:
   `bin/install-phone <serial>`.

Installing over the old version keeps your durations and total meditation time. Uninstalling the app
deletes them.

## Run in the emulator

```sh
bin/run-emulator [avd-name]
```

It uses the emulator that is already running, or starts the AVD you name (default: the first one in
`emulator -list-avds`), waits for it to boot, then builds, installs and starts the app.

## Release for Google Play

```sh
bin/release
```

It runs the tests and builds `app/build/outputs/bundle/release/app-release.aab`, signed with your
upload key. The first time, it explains how to create the key and a `keystore.properties` file
pointing to it. Git ignores that file and any `*.jks`; keep the key and its passwords safe and
outside the project. Raise `versionCode` in `app/build.gradle.kts` before each upload.

## Code

The timer calculation and the list of recent durations are in `core/`: pure Kotlin, no Android, and
unit tested in `app/src/test`. `SatiTimerService` reads the clock, `SystemClock.elapsedRealtime()`,
and shows the result.

## Version

Current version: **1.1** — see [CHANGELOG.md](CHANGELOG.md).

## License

This project is licensed under the [PolyForm Noncommercial License 1.0.0](LICENSE.md): you may use,
modify and share it for noncommercial purposes only. Copyright (c) 2025 Profy CommV.

Made by Yuri Leikind, published by Profy CommV (<http://profy.be>).

---

*Created for mindful meditation practice* 🧘‍♂️
