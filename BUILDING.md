# Building Backup Master Android

- JDK: 17
- Android Gradle Plugin: 8.7.3
- Kotlin Android plugin: 2.0.21
- Gradle: 8.9
- compileSdk / targetSdk: 35
- minSdk: 26

Run from the `android/` directory:

```bash
gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

No third-party runtime library is used by the app. JUnit 4 is used only for JVM unit tests.
