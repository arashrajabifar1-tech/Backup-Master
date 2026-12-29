# Backup Master

Backup Master has two parts:

- `index.html`: the original offline browser tool for files and project folders that the user selects.
- `android/`: a native Kotlin Android application for listing installed apps and backing up their install APK files to a user-selected folder.

## Native Android app (v1.1.0)

The native app uses the Android PackageManager to list applications visible to it. User apps are shown by default; system apps can be included from the switch. Select one or more apps, choose a destination folder through Android's Storage Access Framework, and start a backup.

For every selected app, Backup Master stores:

- the base APK;
- all split APKs exposed by `ApplicationInfo.splitSourceDirs`;
- a `manifest.json` with app/package/version information, file sizes, and SHA-256 hashes.

Files are copied as streams (64 KiB buffer), not loaded fully into memory. After each file is written, the app reads it back and compares its size and SHA-256 digest.

### Important limits

- This is an **APK backup**, not a full app-data backup. Private databases, login sessions, settings, and internal app files are not copied.
- Restoring/installing an APK requires Android's user confirmation. Split APK sets need a compatible multi-package installer; an individual split file cannot be installed by itself.
- Android package visibility is restricted on Android 11+. This build declares `QUERY_ALL_PACKAGES` so the user can choose installed apps. Google Play restricts this permission to qualifying core use cases; this project is intended for direct/private distribution unless Play approval is obtained.
- Some app packages or APK paths may be inaccessible or may change during backup. The app reports failures per package and does not claim a successful copy unless read-back verification passes.
- `Android/data`, `Android/obb`, and other protected locations remain subject to Android's scoped-storage and document-picker restrictions.

## Build and test

Requirements: JDK 17, Android SDK Platform 35, Build Tools 35.0.0, and Gradle 8.9.

```bash
cd android
gradle testDebugUnitTest lintDebug assembleDebug
```

The APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`.

The repository's `Project Forge` workflow `.github/workflows/backup-master-android.yml` can build, test, install, and launch this project in an Android 15 (API 35) emulator. It also uploads the debug APK, unit-test reports, lint report, screenshot, and logcat as a workflow artifact.

## Privacy

The app has no INTERNET permission and does not upload APKs. The user explicitly chooses the destination directory. The persisted folder permission is stored locally in the app's private preferences.

## License

No license is declared for this repository. Do not assume public visibility grants reuse rights.
