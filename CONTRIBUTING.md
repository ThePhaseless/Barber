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
- Renovate proposes dependency updates, so a pull request does not have to raise versions by hand. Minor, patch and digest updates of libraries (Compose, androidx) merge by themselves once CI passes: their code ships in the APK and their lint checks run in the build, which holds no secret. Updates of what decides how CI and the release build run wait for a review: GitHub Actions, the Android Gradle plugin, the Kotlin plugins, the Gradle wrapper, the mise tools and the unit test libraries.

## Release checklist

Once, before the first release, set these in the repository settings under Secrets and variables, Actions.

Secrets:

| Name | Value |
| --- | --- |
| `BARBER_KEYSTORE_BASE64` | The release keystore, base64-encoded: `base64 release.jks` |
| `BARBER_KEYSTORE_PASSWORD` | The keystore's password |
| `BARBER_KEY_PASSWORD` | The key's password |

Variables:

| Name | Value |
| --- | --- |
| `BARBER_KEY_ALIAS` | The alias of the release key in the keystore |
| `BARBER_CERT_SHA256` | The SHA-256 digest of the release certificate: 64 lowercase hex characters, no colons |

To get the value of `BARBER_CERT_SHA256`, run this on an APK signed with the release key and copy what follows `certificate SHA-256 digest:` (build-tools 37 prints `V3.0 Signer: certificate SHA-256 digest:`, older versions `Signer #1 certificate SHA-256 digest:`)

```sh
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

`apksigner` is in the Android SDK, under `build-tools/<version>/`. A local `./gradlew :app:assembleRelease` with the four `BARBER_*` variables from the README writes that APK; any released `barber-<version>.apk` gives the same value.

For every release:

1. Raise `versionCode` by one and set `versionName` in `app/build.gradle.kts`.
2. Merge that change into `main` and wait for CI.
3. Tag the merged commit `v<versionName>`, for example `v1.0.1`, and push the tag. The workflow refuses a tag whose commit is not on `main`, which catches a tag put on a branch by mistake.

The release workflow then runs two jobs. Steps of one job share a runner, so code from the build could reach a later step; the key is therefore used in a second job, on a fresh runner.

The `build` job has no secret and cannot write to the repository:

1. It checks that the tagged commit is on `main` and that the tag equals `versionName`.
2. Gradle runs the unit tests and builds the unsigned, minified `app-release-unsigned.apk`.
3. It hands that one file to the next job as an artifact.

The `release` job is the only one that reads the four secrets. It checks out no code and runs no Gradle, only the tools of the runner image:

1. It decodes the keystore into the runner's temporary directory, checks the APK's alignment with `zipalign` and signs it with `apksigner` as `barber-<versionName>.apk`. It deletes the keystore when the step ends.
2. It compares the certificate of the signed APK with `BARBER_CERT_SHA256` and stops when they differ or the variable is empty.
3. It publishes the GitHub release with the APK, its `.sha256` file and generated notes.

The app's updater reads that release, so every installed copy that checks for updates will offer it.
