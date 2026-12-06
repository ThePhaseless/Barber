# Barber: ikony paska stanu

English version: [README.md](README.md)

Aplikacja na Androida z jednym ekranem: przełączniki decydują, które ikony widać na pasku stanu. Każdy wiersz pokazuje ikonę, którą steruje, wczytaną z System UI tego telefonu, a podgląd nad listą pokazuje ikony, które są włączone. Listę ukrytych ikon aplikacja zapisuje w `Settings.Secure` pod kluczem `icon_blacklist`, tym samym, z którego korzysta System UI Tuner. Powstała dla telefonu Motorola signature 27 z Androidem 17, bez roota.

## Język

Aplikacja jest po angielsku i po polsku i używa języka systemu. Na Androidzie 13 i nowszych język aplikacji można też wybrać w ustawieniach systemu: System, Języki, Języki aplikacji.

## Ikony

Ikony pochodzą z pakietu System UI i są wczytywane w trakcie działania aplikacji, po nazwie zasobu. Nazwy są z telefonu, dla którego aplikacja powstała. Na innym telefonie wiersz, którego ikony brakuje, zostaje bez ikony, a jego przełącznik działa dalej.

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

Na telefonie działają dwa testy. `SecureSettingAccessTest` sprawdza, czy aplikacja może czytać i zapisywać ustawienie, a po teście przywraca poprzednią wartość. `SystemUiIconsTest` sprawdza, czy ikona każdego wiersza wczytuje się z System UI. Nie wymaga uprawnienia i przechodzi tylko na telefonie, dla którego aplikacja powstała.

```sh
ANDROID_HOME=$HOME/.local/share/mise/installs/android-sdk/latest ./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w app.statusbaricons.test/androidx.test.runner.AndroidJUnitRunner
```
