# Barber: status bar icons

Polska wersja: [README.pl.md](README.pl.md)

An Android app with one screen: switches decide which icons the status bar shows. Each row has the icon it controls, read from the phone's own System UI, and a preview above the list shows the icons that are switched on. The app stores the list of hidden icons in `Settings.Secure` under the key `icon_blacklist`, the same one System UI Tuner uses. It was made for a Motorola signature 27 phone on Android 17, without root.

## Language

The app is in English and Polish and follows the system language. On Android 13 and later you can also pick its language in the system settings, under System, Languages, App languages.

## Icons

The icons come from the System UI package while the app runs, looked up by drawable name. The names are those of the phone the app was made for. On another phone a row whose drawable is missing has no icon, and its switch still works.

## Building

You need JDK 21 and an Android SDK with accepted licences. The Android plugin downloads the `android-37.1` platform by itself during the first build.

```sh
ANDROID_HOME=$HOME/.local/share/mise/installs/android-sdk/latest ./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`

## Installing

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell pm grant app.statusbaricons android.permission.WRITE_SECURE_SETTINGS
```

The permission is granted once. Without it the app shows the list, but the switches are disabled.

## Undoing the changes

Uninstalling the app leaves the setting in the system. The "Restore defaults" button in the app brings the default icons back, and so does this command:

```sh
adb shell settings delete secure icon_blacklist
```

## Tests

The logic tests run on the computer:

```sh
ANDROID_HOME=$HOME/.local/share/mise/installs/android-sdk/latest ./gradlew :app:testDebugUnitTest
```

Two tests run on the phone. `SecureSettingAccessTest` checks that the app can read and write the setting, and puts the previous value back afterwards. `SystemUiIconsTest` checks that the icon of every row loads from System UI. It needs no permission and passes only on the phone the app was made for.

```sh
ANDROID_HOME=$HOME/.local/share/mise/installs/android-sdk/latest ./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w app.statusbaricons.test/androidx.test.runner.AndroidJUnitRunner
```
