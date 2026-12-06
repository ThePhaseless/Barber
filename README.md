# Ikony paska stanu

Aplikacja na Androida z jednym ekranem: przełączniki decydują, które ikony widać na pasku stanu. Listę ukrytych ikon zapisuje w `Settings.Secure` pod kluczem `icon_blacklist`, tym samym, z którego korzysta System UI Tuner. Powstała dla telefonu Motorola signature 27 z Androidem 17, bez roota.

## Budowanie

Potrzebne są JDK 21 i Android SDK z zaakceptowanymi licencjami. Platformę `android-37.1` wtyczka Androida pobiera sama przy pierwszym buildzie.

```sh
ANDROID_HOME=$HOME/.local/share/mise/installs/android-sdk/latest ./gradlew :app:assembleDebug
```

APK powstaje w `app/build/outputs/apk/debug/app-debug.apk`

## Instalacja

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell pm grant app.statusbaricons android.permission.WRITE_SECURE_SETTINGS
```

Uprawnienie nadaje się raz. Bez niego aplikacja pokazuje listę, ale przełączniki są wyłączone.

## Cofanie zmian

Odinstalowanie aplikacji zostawia ustawienie w systemie. Do ikon domyślnych wraca przycisk „Przywróć domyślne” w aplikacji albo polecenie:

```sh
adb shell settings delete secure icon_blacklist
```

## Testy

Testy logiki działają na komputerze:

```sh
ANDROID_HOME=$HOME/.local/share/mise/installs/android-sdk/latest ./gradlew :app:testDebugUnitTest
```

`SecureSettingAccessTest` działa na telefonie i sprawdza, czy aplikacja może czytać i zapisywać ustawienie. Po teście wraca poprzednia wartość.

```sh
ANDROID_HOME=$HOME/.local/share/mise/installs/android-sdk/latest ./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w app.statusbaricons.test/androidx.test.runner.AndroidJUnitRunner
```
