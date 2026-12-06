# Contributing

## Setup

You need JDK 21 and an Android SDK with accepted licences and `ANDROID_HOME` pointing at it. `mise install` installs the JDK, ktlint, actionlint and shellcheck in the versions pinned in `mise.toml`; the SDK is not part of it.

## Checks

CI runs these on every pull request, and a change is merged only when all of them pass:

```sh
ktlint
actionlint
./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease
```

The tests that need a phone are not part of CI. Run them when you change how the app reads System UI or writes the setting:

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell pm grant io.github.thephaseless.barber android.permission.WRITE_SECURE_SETTINGS
adb shell am instrument -w io.github.thephaseless.barber.test/androidx.test.runner.AndroidJUnitRunner
```

## Rules

- ktlint uses the `android_studio` style with 120 columns, set in `.editorconfig`. `ktlint -F` fixes most findings.
- Android lint treats warnings as errors and has no baseline. Fix a finding in the code. Where that is impossible, suppress that one check at the smallest scope and give the reason in a comment on the same line or the line above.
- Logic that needs no phone goes into plain Kotlin functions with a JVM test in `app/src/test`.
- Every string exists in English (`values/`) and Polish (`values-pl/`) under the same name, in the same order. A unit test fails when the names differ.
- Renovate proposes dependency updates, so a pull request does not have to raise versions by hand.

## Release checklist

1. Raise `versionCode` by one and set `versionName` in `app/build.gradle.kts`.
2. Merge that change into `main` and wait for CI.
3. Tag the merged commit `v<versionName>`, for example `v1.0.1`, and push the tag.

The release workflow then checks that the tag equals `versionName`, builds and signs the APK, checks its certificate and publishes the GitHub release with generated notes. The app's updater reads that release, so every installed copy that checks for updates will offer it.
