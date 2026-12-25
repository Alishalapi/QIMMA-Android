# QIMMA Android

QIMMA is an Arabic-first Android app for a 90-day personal-development challenge. It tracks ten daily tasks across five weighted themes and stores progress locally on the device.

## Features

- Daily challenge day and weighted points out of 100: marketing/campaign management (25), physical strength (25), courage (15), mental strength (15), and discipline (20).
- Daily notes, yesterday comparison, challenge-wide totals, completed days, and a seven-day points chart.
- Optional daily notification with a user-selected time; Android 13 and later require notification permission.
- Arabic RTL and English LTR interfaces, local offline progress, JSON export/import backup, and a confirmed challenge reset.

## Build

The project uses Android Gradle Plugin 8.7.3, Gradle 8.9, Java 17, and Android SDK 35. With Gradle and the Android SDK installed:

```sh
gradle assembleDebug
```

The installable debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`; the installable release variant is `app/build/outputs/apk/release/app-release.apk`. Release is currently signed with Gradle's standard debug key so it can be installed and tested without storing signing credentials in the repository. That key is ephemeral on GitHub runners, so a stable production signing key must be configured as a protected Actions secret before publishing app updates.

The GitHub Actions workflow builds both APKs, runs instrumentation tests on an Android emulator, installs and launches the app, and uploads each APK as a 30-day artifact even if emulator validation fails after the build. The emulator opts in to software CPU emulation because the GitHub-hosted runner does not expose a hardware accelerator.

## Install on a phone

Download `app-debug.apk` from the successful **Build and smoke-test QIMMA APK** GitHub Actions run. Open the downloaded APK on the Android phone and approve installation from that source if Android asks. This debug build is signed with the standard debug key; a production release should be signed separately with a securely managed release key.

## Backups

Use **تصدير نسخة احتياطية** to save a JSON copy through Android's document picker. To restore it on this or another device, choose **استعادة نسخة احتياطية** and select that file. Restoring replaces the current challenge data.
