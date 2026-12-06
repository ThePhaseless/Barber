package app.statusbaricons

/** Settings.Secure key SystemUI reads: the comma-separated status bar slots to hide. */
const val ICON_BLACKLIST = "icon_blacklist"

// What SystemUI hides while the setting is unset: its config_statusBarIconsToExclude array, read from
// the phone with `cmd overlay lookup com.android.systemui com.android.systemui:array/config_statusBarIconsToExclude`.
// shortcut: hardcoded for this phone, read the array at runtime if the app has to run on other devices.
val DEFAULT_HIDDEN = setOf("rotate", "headset")

/** The slots a raw setting value hides. Null is the unset setting, so the system default applies. */
fun hiddenSlots(raw: String?): Set<String> =
    raw?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet() ?: DEFAULT_HIDDEN

/** The value to write so [slot] is hidden or shown. Every other entry stays, in order, known to the app or not. */
fun withSlot(raw: String?, slot: String, hidden: Boolean): String =
    (if (hidden) hiddenSlots(raw) + slot else hiddenSlots(raw) - slot).joinToString(",")

class Slot(val id: String, val label: String)

class SlotGroup(val title: String, val slots: List<Slot>)

// The 44 slots StatusBarIconControllerImpl lists on this phone (dumpsys of SystemUIService).
// The clock is absent on purpose: Motorola's ModernClock ignores icon_blacklist.
// shortcut: Polish labels live here, move them to strings.xml when a second language is needed.
val SLOT_GROUPS = listOf(
    SlotGroup(
        "Łączność",
        listOf(
            Slot("wifi", "Wi-Fi"),
            Slot("mobile", "Sieć komórkowa"),
            Slot("stacked_mobile", "Dwie karty SIM (wspólny wskaźnik)"),
            Slot("airplane", "Tryb samolotowy"),
            Slot("bluetooth", "Bluetooth"),
            Slot("hotspot", "Hotspot"),
            Slot("vpn", "VPN"),
            Slot("nfc", "NFC"),
            Slot("ims", "VoLTE i VoWiFi"),
            Slot("satellite", "Łączność satelitarna"),
            Slot("ethernet", "Ethernet"),
            Slot("data_saver", "Oszczędzanie danych"),
            Slot("network_speed", "Prędkość sieci"),
            Slot("cast", "Przesyłanie ekranu"),
        ),
    ),
    SlotGroup(
        "Dźwięk i powiadomienia",
        listOf(
            Slot("volume", "Wibracje"),
            Slot("mute", "Wyciszony dzwonek"),
            Slot("zen", "Nie przeszkadzać"),
            Slot("alarm_clock", "Budzik"),
            Slot("headset", "Słuchawki"),
            Slot("speakerphone", "Tryb głośnomówiący"),
        ),
    ),
    SlotGroup(
        "System",
        listOf(
            Slot("battery", "Bateria"),
            Slot("rotate", "Autoobracanie"),
            Slot("location", "Lokalizacja"),
            Slot("camera", "Aparat"),
            Slot("microphone", "Mikrofon"),
            Slot("sensors_off", "Czujniki wyłączone"),
            Slot("screen_record", "Nagrywanie ekranu"),
            Slot("connected_display", "Podłączony wyświetlacz"),
            Slot("managed_profile", "Profil służbowy"),
            Slot("ime", "Klawiatura"),
            Slot("sync_active", "Synchronizacja"),
            Slot("sync_failing", "Błąd synchronizacji"),
        ),
    ),
    SlotGroup(
        "Inne",
        listOf(
            Slot("active_stylus", "Rysik"),
            Slot("active_stylus__external", "Rysik (zewnętrzny ekran)"),
            Slot("dual_space_profile", "Profil Dual Space"),
            Slot("vault_profile", "Profil sejfu"),
            Slot("secure", "Zabezpieczenia"),
            Slot("tty", "TTY"),
            Slot("cdma_eri", "Roaming CDMA"),
            Slot("data_connection", "Połączenie danych"),
            Slot("phone_signal", "Sygnał telefonu"),
            Slot("phone_evdo_signal", "Sygnał EVDO"),
            Slot("csg", "Komórka CSG"),
            Slot("felica_lock", "Blokada FeliCa"),
        ),
    ),
)
