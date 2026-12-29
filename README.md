# Backup Master

Backup Master has two parts:

- `index.html`: the original offline browser tool for files and project folders that the user selects.
- `android/`: a native Kotlin Android application for listing installed apps and backing up their install APK files to a user-selected folder.

## Native Android app (v1.1.0)

The app lists user-installed applications by default. Choose one or more apps, select a destination folder through Android's Storage Access Framework, and start a backup.

For each selected app, Backup Master copies:

- the base APK;
- every split APK exposed by Android's package metadata;
- a `manifest.json` with package/version information, file sizes, and SHA-256 hashes.

APK files are copied in bounded 64 KiB chunks. Each saved file is read back and verified by size and SHA-256 before the app reports success.

## Important limits

- This is an **APK backup**, not a complete app-data backup. Private databases, login sessions, settings, and internal app files are not included.
- Restoring/installing an APK requires Android's user confirmation. Split APK sets need a compatible multi-package installer; an individual split file cannot be installed by itself.
- Android package visibility is restricted on Android 11+. This build declares `QUERY_ALL_PACKAGES` to provide the app-selection workflow. Google Play restricts this permission to qualifying core use cases, so the current build is intended for direct/private distribution unless Play approval is obtained.
- Some APK paths may be inaccessible or may change during backup. A package is marked successful only after read-back verification.
- `Android/data`, `Android/obb`, and other protected locations remain subject to Android's scoped-storage and document-picker restrictions.

## Build and test

Requirements: JDK 17, Android SDK Platform 35, Build Tools 35.0.0, and Gradle 8.9.

```bash
cd android
gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Project Forge includes a separate workflow at `.github/workflows/backup-master-android.yml` to build, test, install, and launch the app in an Android 15 (API 35) emulator, then upload diagnostic artifacts.

## Privacy

The app has no INTERNET permission and does not upload APKs. The user explicitly chooses the destination directory. The persisted folder permission is stored locally in the app's private preferences.

## License

No license is declared for this repository. Do not assume public visibility grants reuse rights.
