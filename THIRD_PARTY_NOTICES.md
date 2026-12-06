# Third-party notices

Barber itself is licensed under the Apache License 2.0, see [LICENSE](LICENSE). It includes or builds on the works below.

## Material Symbols

- Author: Google
- Licence: Apache License 2.0
- Source: https://github.com/google/material-design-icons at commit `10ecc14790612ca8fd164e3f4ffe9c16fc50d5b7`, the files `symbols/android/<name>/materialsymbolsoutlined/<name>_fill1_24px.xml`
- Files in this repository: `app/src/main/res/drawable/ic_symbol_*.xml`
- Change made: the attribute `android:tint="?attr/colorControlNormal"` was removed from each file, because it needs AppCompat, which Barber does not use.

## Libraries

The APK contains these libraries, all under the Apache License 2.0:

- AndroidX and Jetpack Compose (Material 3, Activity, Lifecycle, Core) by The Android Open Source Project, https://developer.android.com/jetpack/androidx
- Kotlin standard library and kotlinx.coroutines by JetBrains, https://kotlinlang.org

The full licence text is in [LICENSE](LICENSE) and at https://www.apache.org/licenses/LICENSE-2.0
