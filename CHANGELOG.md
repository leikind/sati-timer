# Changelog

## 1.1 - 2026-12-25

- Target Android 17 (API 37); the app still runs on Android 8.0 and above
- On tablets and unfolded foldables the app now follows the screen rotation, and the meditation
  continues when the screen rotates
- The screen scrolls when the window is too low to show everything
- Fix a crash after leaving the app when no meditation is running
- Fix the meditation ending when the phone switches between light and dark theme
- Pause and resume a meditation, on the screen and in the notification
- The meditation ends on time when the clock of the phone changes; the preparation lasts the full
  10 seconds
- Pause the audio of other apps when a meditation starts
- Add an About screen with the version, the author and the license
- The copyright holder and publisher is Profy CommV
- Remove the MIT license headers from the source files: `LICENSE.md` covers the whole project
- Replace the `scripts/` folder with `bin/install-phone`, `bin/run-emulator`, `bin/test` and
  `bin/release`, and sign the release build with the upload key
- Add unit tests for the timer and the recent durations; every build runs them first
- Check the code with ktlint, detekt and the Compose Rules in `bin/test`
- Build with Gradle 9.9.4, Android Gradle Plugin 9.5.3 and Kotlin 2.5.0, and update all libraries

## 1.0 - 2026-09-08

- First version
