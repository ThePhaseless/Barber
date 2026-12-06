<p align="center">
  <img src="docs/logo.svg" width="128" alt="Barber logo">
</p>

<h1 align="center">Barber</h1>

<p align="center">
  <a href="https://github.com/ThePhaseless/Barber/actions/workflows/ci.yml"><img src="https://github.com/ThePhaseless/Barber/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="https://github.com/ThePhaseless/Barber/releases/latest"><img src="https://img.shields.io/github/v/release/ThePhaseless/Barber" alt="Latest release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/ThePhaseless/Barber" alt="Licence"></a>
</p>

Polska wersja: [README.pl.md](README.pl.md)

Barber is an Android app with a switch for every status bar icon. It needs no root, only one permission that you grant once over ADB. The list of hidden icons is stored in `Settings.Secure` under the key `icon_blacklist`, the one System UI Tuner uses.

## Screenshots

<!-- screenshots:start -->
<p align="center">
  <img src="docs/screenshots/list.png" width="270" alt="The list of status bar icons with their switches">
  <img src="docs/screenshots/permission.png" width="270" alt="The dialog with the steps that grant the permission">
</p>
<!-- screenshots:end -->

## Install

Download `barber-<version>.apk` from the latest release and install it. Barber runs on Android 8.0 or later.

https://github.com/ThePhaseless/Barber/releases/latest

Android lets an app change the status bar icons only with the `WRITE_SECURE_SETTINGS` permission, which can only be granted over ADB. You only need to do this once, and the app shows a short version of these steps when it starts without the permission:

1. On the phone, open Settings, then About phone, and tap Build number seven times. This unlocks Developer options.
2. In Developer options, turn on USB debugging.
3. Connect the phone to a computer that has ADB (Android SDK Platform Tools) and allow debugging in the window that appears on the phone.
4. Run this command on the computer:

   ```sh
   adb shell pm grant io.github.thephaseless.barber android.permission.WRITE_SECURE_SETTINGS
   ```

Barber notices the permission by itself and the switches turn on.

On Xiaomi, Redmi and POCO phones, also turn on "USB debugging (Security settings)". On OPPO, OnePlus and realme phones, also turn on "Disable permission monitoring".

Without a computer, an ADB shell on the phone itself, such as LADB or aShell with Shizuku, can run the part of the command after `adb shell`.

## Compatibility

Barber reads the list of icons from the phone itself, so every phone gets its own rows. An icon the app has no name for is listed under "Other" with its system name.

Whether a switch does anything depends on the phone's System UI, and Barber cannot check that. A switch that changes nothing means that System UI on your phone ignores the setting for that icon. What is known so far:

- Motorola signature 27 with Android 17 is the phone Barber was tested on. Seven icons were confirmed to hide there.
- Pixel and other phones close to AOSP, Android 8 to 16, should work, because AOSP's System UI reads `icon_blacklist` ([StatusBarIconController](https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-16.0.0_r1/packages/SystemUI/src/com/android/systemui/statusbar/phone/ui/StatusBarIconController.java)). This comes from reading the source and has not been run on such a phone.
- Samsung One UI is doubtful. One user in a [Samsung Community thread](https://eu.community.samsung.com/t5/discussion/one-ui-7-bluetooth-and-alarm-icon-not-showing-in-status-bar-top/td-p/11605045) reports that removing entries from `icon_blacklist` did not bring the Bluetooth and alarm icons back on One UI 7, so One UI may decide some icons by itself.
- Xiaomi MIUI 13 has mixed reports: in a [Stack Overflow question](https://stackoverflow.com/questions/73070081/hide-icons-status-bar-miui-13) one icon name worked and others did nothing. Nothing is known about HyperOS.

Some rows depend on the Android version:

- Clock. AOSP's clock honours the setting on Android 8 to 15 and on the first Android 16 release. From Android 16 QPR1 and on Android 17 it ignores it. An app cannot tell the two Android 16 builds apart, so Barber lists the Clock row on Android 15 and older only. Motorola builds that carry Motorola's own clock ignore the setting as well and get no Clock row. Where the setting already holds `clock`, for example set over ADB, the row is listed on every phone so that you can remove the entry.
- Speakerphone, Keyboard and Call mute. From Android 14, System UI files the icons that other system services set under a second name ending in `__external`, for example `speakerphone__external`. Barber writes both names for a row and reads both, because Android 14 and later compare the hide list with the second name and Android 13 and older with the first. An `__external` name gets no row of its own. Call mute is listed only where the phone declares that icon or the setting already holds it.
- Vibrate, alarm and call strength. On Pixel and other systems based on AOSP 13 or later, the system itself hides these icons while the status bar is collapsed, whatever the switches say.

On some phones the setting returns to the default after a restart, and the switches then show the default again. The setting also does not apply in a work profile or for another user of the phone.

If you try Barber on another phone, please report what worked and what did not with the issue form:

https://github.com/ThePhaseless/Barber/issues/new/choose

## Updates

When it starts, Barber sends one HTTPS request to `api.github.com` to ask for the latest release, at most once a day, and once more after an installation that was not confirmed. A newer release shows as a card at the top of the list. "Update" downloads the APK from GitHub and compares its SHA-256 with the one GitHub publishes for the file. Android then checks that the APK is signed with the same key as the installed app and asks you to confirm the installation.

If Android's confirmation window does not show, or you left it, the card has two buttons: "Open confirmation" shows the window again and "Cancel" drops the update.

"Check automatically" in the menu turns the daily check off. "Check for updates" in the same menu asks at once.

## Privacy

Barber has no analytics and no accounts. The update check and the download of an update are its only network use. GitHub sees what it sees in any request from an Android app: your IP address and Android's default user agent, which names the Android version and the phone model. Nothing is backed up or moved to a new phone.

## Undoing the changes

"Restore defaults" in the app's menu brings the default icons back after you confirm it, and so does this command:

```sh
adb shell settings delete secure icon_blacklist
```

Uninstalling Barber leaves the setting in the system, so restore the defaults first if you want the icons back.

## Language

The app is in English and Polish and follows the system language. On Android 13 and later you can also pick its language in the system settings, under System, Languages, App languages.

## Building and tests

You need JDK 21 and an Android SDK with accepted licences and `ANDROID_HOME` pointing at it. `mise install` installs the JDK and the linters pinned in `mise.toml`; the SDK is not part of it. The Android plugin downloads the `android-37.1` platform by itself during the first build.

```sh
./gradlew :app:assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest    # logic tests, on the computer
./gradlew :app:lintDebug            # Android lint, warnings are errors
ktlint                              # Kotlin style
```

Four tests run on a phone. `SecureSettingAccessTest` needs the permission; it checks that the app can read and write the setting and puts the previous value back afterwards. `SystemUiIconsTest` checks that the phone's icon list can be read and that every row gets an icon.

```sh
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell pm grant io.github.thephaseless.barber android.permission.WRITE_SECURE_SETTINGS
adb shell am instrument -w io.github.thephaseless.barber.test/androidx.test.runner.AndroidJUnitRunner
```

`./gradlew :app:assembleRelease` builds the minified release APK. It is signed only when these four variables are set: `BARBER_KEYSTORE_FILE`, `BARBER_KEYSTORE_PASSWORD`, `BARBER_KEY_ALIAS` and `BARBER_KEY_PASSWORD`. Without them the APK is unsigned (`app-release-unsigned.apk`); the release workflow builds it that way and signs it afterwards with `apksigner`. [CONTRIBUTING.md](CONTRIBUTING.md) has the rules for changes and the release checklist.

## Licence

Barber is released under the Apache License 2.0, see [LICENSE](LICENSE). The bundled icons and the libraries are listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
