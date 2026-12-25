# QIMMA Android

QIMMA is an Arabic-first Android app for a 90-day personal-development challenge. It tracks ten daily tasks across five themes, awards 10 points per task, and stores progress locally on the device.

## Features

- Daily challenge day, completion progress, and points out of 100.
- Five challenge themes: marketing and financial independence, physical strength, courage, mental strength, and discipline.
- Challenge-wide task totals, points, completed days, and a seven-day points average.
- Optional daily notification with a user-selected time; Android 13 and later require notification permission.
- Local progress storage, JSON export/import backup, and a confirmed challenge reset.

## Build

The project uses Android Gradle Plugin 8.7.3, Gradle 8.9, Java 17, and Android SDK 35. With Gradle and the Android SDK installed:

```sh
gradle assembleDebug
```

The installable debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The GitHub Actions workflow builds the APK, installs and launches it on an Android 15 emulator, and uploads the APK as a 30-day artifact.

## Install on a phone

Download `app-debug.apk` from the successful **Build and smoke-test QIMMA APK** GitHub Actions run. Open the downloaded APK on the Android phone and approve installation from that source if Android asks. This debug build is signed with the standard debug key; a production release should be signed separately with a securely managed release key.

## Backups

Use **تصدير نسخة احتياطية** to save a JSON copy through Android's document picker. To restore it on this or another device, choose **استعادة نسخة احتياطية** and select that file. Restoring replaces the current challenge data.
