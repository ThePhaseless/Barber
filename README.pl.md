<p align="center">
  <img src="docs/logo.svg" width="128" alt="Logo Barbera">
</p>

<h1 align="center">Barber</h1>

<p align="center">
  <a href="https://github.com/ThePhaseless/Barber/actions/workflows/ci.yml"><img src="https://github.com/ThePhaseless/Barber/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="https://github.com/ThePhaseless/Barber/releases/latest"><img src="https://img.shields.io/github/v/release/ThePhaseless/Barber" alt="Najnowsze wydanie"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/ThePhaseless/Barber" alt="Licencja"></a>
</p>

English version: [README.md](README.md)

Barber to aplikacja na Androida z przełącznikiem dla każdej ikony paska stanu. Nie wymaga roota, tylko jednego uprawnienia, które nadajesz raz przez ADB. Listę ukrytych ikon zapisuje w `Settings.Secure` pod kluczem `icon_blacklist`, tym samym, z którego korzysta System UI Tuner.

## Zrzuty ekranu

<!-- screenshots:start -->
<p align="center">
  <img src="docs/screenshots/list.png" width="270" alt="Lista ikon paska stanu z przełącznikami">
  <img src="docs/screenshots/permission.png" width="270" alt="Okno z krokami nadawania uprawnienia">
</p>
<!-- screenshots:end -->

## Instalacja

Pobierz `barber-<wersja>.apk` z najnowszego wydania i zainstaluj. Barber działa na Androidzie 8.0 i nowszych.

https://github.com/ThePhaseless/Barber/releases/latest

Android pozwala aplikacji zmieniać ikony paska stanu tylko z uprawnieniem `WRITE_SECURE_SETTINGS`, które można nadać tylko przez ADB. Wystarczy zrobić to raz, a aplikacja pokazuje skróconą wersję tych kroków, gdy startuje bez uprawnienia:

1. W telefonie otwórz Ustawienia, potem Informacje o telefonie, i dotknij siedem razy pozycji Numer kompilacji. To odblokuje Opcje programisty.
2. W Opcjach programisty włącz Debugowanie USB.
3. Podłącz telefon do komputera, na którym jest ADB (Android SDK Platform Tools), i zezwól na debugowanie w oknie, które pojawi się na telefonie.
4. Uruchom na komputerze to polecenie:

   ```sh
   adb shell pm grant io.github.thephaseless.barber android.permission.WRITE_SECURE_SETTINGS
   ```

Barber sam zauważy uprawnienie i przełączniki się włączą.

W telefonach Xiaomi, Redmi i POCO włącz też „Debugowanie USB (ustawienia zabezpieczeń)”. W telefonach OPPO, OnePlus i realme włącz też „Wyłącz monitorowanie uprawnień”.

Bez komputera część polecenia po `adb shell` uruchomi powłoka ADB w samym telefonie, na przykład LADB albo aShell z Shizuku.

## Zgodność

Barber czyta listę ikon z samego telefonu, więc każdy telefon ma własne wiersze. Ikona, dla której aplikacja nie ma nazwy, trafia do grupy „Inne” pod nazwą systemową.

To, czy przełącznik coś zmienia, zależy od interfejsu systemu (System UI) w telefonie, a Barber nie potrafi tego sprawdzić. Przełącznik, który nic nie zmienia, oznacza, że System UI w Twoim telefonie pomija ustawienie dla tej ikony. Co wiadomo do tej pory:

- Motorola signature 27 z Androidem 17 to telefon, na którym Barber był testowany. Potwierdzono na nim ukrywanie siedmiu ikon.
- Pixel i inne telefony bliskie AOSP, Android od 8 do 16, powinny działać, bo System UI z AOSP czyta `icon_blacklist` ([StatusBarIconController](https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-16.0.0_r1/packages/SystemUI/src/com/android/systemui/statusbar/phone/ui/StatusBarIconController.java)). Wynika to z lektury kodu, nikt nie uruchomił aplikacji na takim telefonie.
- Samsung One UI stoi pod znakiem zapytania. Jeden użytkownik w [wątku na Samsung Community](https://eu.community.samsung.com/t5/discussion/one-ui-7-bluetooth-and-alarm-icon-not-showing-in-status-bar-top/td-p/11605045) pisze, że na One UI 7 usunięcie wpisów z `icon_blacklist` nie przywróciło ikon Bluetootha i budzika, więc One UI może o części ikon decydować samo.
- Xiaomi MIUI 13 ma mieszane opinie: w [pytaniu na Stack Overflow](https://stackoverflow.com/questions/73070081/hide-icons-status-bar-miui-13) jedna nazwa ikony zadziałała, a inne nie zrobiły nic. O HyperOS nic nie wiadomo.

Niektóre wiersze zależą od wersji Androida:

- Zegar. Zegar z AOSP respektuje ustawienie na Androidzie od 8 do 15 i w pierwszym wydaniu Androida 16. Od Androida 16 QPR1 i na Androidzie 17 je pomija. Aplikacja nie potrafi odróżnić tych dwóch wydań Androida 16, więc Barber pokazuje wiersz „Zegar” tylko na Androidzie 15 i starszych. Wersje systemu Motoroli z własnym zegarem Motoroli też pomijają ustawienie i nie mają tego wiersza. Jeśli ustawienie zawiera już wpis `clock`, na przykład dodany przez ADB, wiersz jest na liście w każdym telefonie, żeby dało się ten wpis usunąć.
- Tryb głośnomówiący, Klawiatura i Wyciszenie rozmowy. Od Androida 14 System UI zapisuje ikony ustawiane przez inne usługi systemu pod drugą nazwą, z końcówką `__external`, na przykład `speakerphone__external`. Barber zapisuje i odczytuje obie nazwy wiersza, bo Android 14 i nowsze porównują listę ukrytych ikon z drugą nazwą, a Android 13 i starsze z pierwszą. Nazwa z końcówką `__external` nie ma osobnego wiersza. Wiersz „Wyciszenie rozmowy” jest na liście tylko tam, gdzie telefon deklaruje tę ikonę albo ustawienie już ją zawiera.
- Wibracje, budzik i siła sygnału połączeń. W Pixelach i innych systemach opartych na AOSP 13 lub nowszym system sam ukrywa te ikony, gdy pasek stanu jest zwinięty, bez względu na przełączniki.

W niektórych telefonach ustawienie wraca do domyślnego po ponownym uruchomieniu, a przełączniki znów pokazują wtedy stan domyślny. Ustawienie nie działa też w profilu służbowym ani u innego użytkownika telefonu.

Jeśli sprawdzisz Barbera na innym telefonie, zgłoś w formularzu, co zadziałało, a co nie:

https://github.com/ThePhaseless/Barber/issues/new/choose

## Aktualizacje

Przy starcie Barber wysyła jedno zapytanie HTTPS do `api.github.com` o najnowsze wydanie, najwyżej raz na dobę i jeszcze raz po instalacji, której nie potwierdzono. Nowsze wydanie pojawia się jako karta na górze listy. „Aktualizuj” pobiera APK z GitHuba i porównuje jego SHA-256 z tym, które GitHub publikuje dla pliku. Potem Android sprawdza, czy APK jest podpisany tym samym kluczem co zainstalowana aplikacja, i prosi o potwierdzenie instalacji.

Jeśli okno potwierdzenia Androida się nie pokaże albo je zamkniesz, karta ma dwa przyciski: „Otwórz potwierdzenie” pokazuje okno ponownie, a „Anuluj” porzuca aktualizację.

„Sprawdzaj automatycznie” w menu wyłącza codzienne sprawdzanie. „Sprawdź aktualizacje” w tym samym menu pyta od razu.

## Prywatność

Barber nie ma analityki ani kont. Z sieci korzysta tylko przy sprawdzaniu i pobieraniu aktualizacji. GitHub widzi wtedy to, co przy każdym zapytaniu z aplikacji na Androida: Twój adres IP i domyślny identyfikator klienta (user agent) Androida, który podaje wersję Androida i model telefonu. Nic nie trafia do kopii zapasowej ani na nowy telefon.

## Cofanie zmian

Do ikon domyślnych wraca pozycja „Przywróć domyślne” w menu aplikacji, po potwierdzeniu, albo to polecenie:

```sh
adb shell settings delete secure icon_blacklist
```

Odinstalowanie Barbera zostawia ustawienie w systemie, więc jeśli chcesz odzyskać ikony, najpierw przywróć domyślne.

## Język

Aplikacja jest po angielsku i po polsku i używa języka systemu. Na Androidzie 13 i nowszych język aplikacji można też wybrać w ustawieniach systemu: System, Języki, Języki aplikacji.

## Budowanie i testy

Potrzebne są JDK 21 i Android SDK z zaakceptowanymi licencjami, wskazany przez `ANDROID_HOME`. `mise install` instaluje JDK i lintery przypięte w `mise.toml`; SDK do nich nie należy. Platformę `android-37.1` wtyczka Androida pobiera sama przy pierwszym buildzie.

```sh
./gradlew :app:assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest    # testy logiki, na komputerze
./gradlew :app:lintDebug            # Android lint, ostrzeżenia są błędami
ktlint                              # styl Kotlina
```

Na telefonie działają cztery testy. `SecureSettingAccessTest` wymaga uprawnienia; sprawdza, czy aplikacja może czytać i zapisywać ustawienie, a po teście przywraca poprzednią wartość. `SystemUiIconsTest` sprawdza, czy da się odczytać listę ikon telefonu i czy każdy wiersz dostaje ikonę.

```sh
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell pm grant io.github.thephaseless.barber android.permission.WRITE_SECURE_SETTINGS
adb shell am instrument -w io.github.thephaseless.barber.test/androidx.test.runner.AndroidJUnitRunner
```

`./gradlew :app:assembleRelease` buduje zminifikowany APK wydania. Jest podpisany tylko wtedy, gdy ustawione są cztery zmienne: `BARBER_KEYSTORE_FILE`, `BARBER_KEYSTORE_PASSWORD`, `BARBER_KEY_ALIAS` i `BARBER_KEY_PASSWORD`. Bez nich APK zostaje niepodpisany (`app-release-unsigned.apk`); workflow wydania buduje go właśnie tak i podpisuje potem narzędziem `apksigner`. Zasady zmian i lista kroków wydania są w [CONTRIBUTING.md](CONTRIBUTING.md) (po angielsku).

## Licencja

Barber jest udostępniony na licencji Apache License 2.0, zobacz [LICENSE](LICENSE). Dołączone ikony i biblioteki wymienia [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
