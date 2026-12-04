# my note

A small Persian Android notes app built with Kotlin and Jetpack Compose.

## Features
- Add, edit, delete, and search notes
- Notes saved locally on the device
- Light and dark themes
- GitHub Actions workflow to build a debug APK

## Build
The GitHub Actions workflow builds the APK on pushes to `main` or can be started manually from the Actions tab.

The APK is uploaded as an artifact named `my-note-debug-apk`.

## Current limitations
This starter stores notes locally on the device. Cloud sync and the system-wide Key Island overlay are not included yet.
