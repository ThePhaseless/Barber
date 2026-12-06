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

/**
 * A status bar slot. [label] is a string resource. [icon] names the drawable that stands for the slot in the
 * list and in the preview: a SystemUI drawable, or a framework one written as "android:drawable/name".
 */
class Slot(val id: String, val label: Int, val icon: String)

/** [title] is a string resource. */
class SlotGroup(val title: Int, val slots: List<Slot>)

// The 44 slots StatusBarIconControllerImpl lists on this phone (dumpsys of SystemUIService).
// The clock is absent on purpose: Motorola's ModernClock ignores icon_blacklist.
// Most icons are the drawable that dumpsys shows for the slot. The other slots are drawn by code or showed nothing,
// so they have a stand-in picked from this phone's SystemUI.apk and framework-res.apk.
// shortcut: the drawable names are this phone's, so on another device some rows have no icon; take the names from
// that device's SystemUI if the app has to run there.
val SLOT_GROUPS = listOf(
    SlotGroup(
        R.string.group_connectivity,
        listOf(
            Slot("wifi", R.string.slot_wifi, "ic_wifi_3"),
            Slot("mobile", R.string.slot_mobile, "ic_mobile_4_4_bar"),
            Slot(
                "stacked_mobile",
                R.string.slot_stacked_mobile,
                "zz_moto_stat_sys_signal_4_of_4_separated_wide_vzw_dual",
            ),
            Slot("airplane", R.string.slot_airplane, "stat_sys_airplane_mode"),
            Slot("bluetooth", R.string.slot_bluetooth, "stat_sys_data_bluetooth_connected"),
            Slot("hotspot", R.string.slot_hotspot, "stat_sys_hotspot"),
            Slot("vpn", R.string.slot_vpn, "stat_sys_vpn_ic"),
            Slot("nfc", R.string.slot_nfc, "zz_moto_stat_sys_nfc"),
            Slot("ims", R.string.slot_ims, "zz_moto_stat_sys_ims_lte"),
            Slot("satellite", R.string.slot_satellite, "ic_satellite_connected_2"),
            Slot("ethernet", R.string.slot_ethernet, "stat_sys_ethernet_fully"),
            Slot("data_saver", R.string.slot_data_saver, "stat_sys_data_saver"),
            Slot("network_speed", R.string.slot_network_speed, "ic_activity_down"),
            Slot("cast", R.string.slot_cast, "ic_cast_connected"),
        ),
    ),
    SlotGroup(
        R.string.group_sound,
        listOf(
            Slot("volume", R.string.slot_volume, "stat_sys_ringer_vibrate"),
            Slot("mute", R.string.slot_mute, "stat_sys_ringer_silent"),
            Slot("zen", R.string.slot_zen, "stat_sys_dnd"),
            Slot("alarm_clock", R.string.slot_alarm_clock, "stat_sys_alarm"),
            Slot("headset", R.string.slot_headset, "stat_sys_headset"),
            Slot("speakerphone", R.string.slot_speakerphone, "android:drawable/stat_sys_speakerphone"),
        ),
    ),
    SlotGroup(
        R.string.group_system,
        listOf(
            Slot("battery", R.string.slot_battery, "android:drawable/ic_battery"),
            Slot("rotate", R.string.slot_rotate, "stat_sys_rotate_portrait"),
            Slot("location", R.string.slot_location, "ic_privacy_location"),
            Slot("camera", R.string.slot_camera, "ic_privacy_camera"),
            Slot("microphone", R.string.slot_microphone, "ic_privacy_mic"),
            Slot("sensors_off", R.string.slot_sensors_off, "stat_sys_sensors_off"),
            Slot("screen_record", R.string.slot_screen_record, "ic_screenrecord"),
            Slot("connected_display", R.string.slot_connected_display, "stat_sys_connected_display"),
            Slot("managed_profile", R.string.slot_managed_profile, "android:drawable/stat_sys_managed_profile_status"),
            Slot("ime", R.string.slot_ime, "android:drawable/ic_ime_switcher"),
            Slot("sync_active", R.string.slot_sync_active, "android:drawable/stat_notify_sync_anim0"),
            Slot("sync_failing", R.string.slot_sync_failing, "android:drawable/stat_notify_sync_error"),
        ),
    ),
    SlotGroup(
        R.string.group_other,
        listOf(
            Slot("active_stylus", R.string.slot_active_stylus, "stat_stylus_battery_high"),
            Slot("active_stylus__external", R.string.slot_active_stylus__external, "stat_stylus_battery_high"),
            Slot("dual_space_profile", R.string.slot_dual_space_profile, "zz_moto_icon_status_bar_dual_space"),
            Slot("vault_profile", R.string.slot_vault_profile, "zz_moto_icon_status_bar_vault"),
            Slot("secure", R.string.slot_secure, "android:drawable/ic_secure"),
            Slot("tty", R.string.slot_tty, "stat_sys_tty_mode"),
            Slot("cdma_eri", R.string.slot_cdma_eri, "zz_moto_stat_sys_roaming_cdma_0_wide"),
            Slot("data_connection", R.string.slot_data_connection, "zz_moto_stat_sys_data_connected_4g_lte_wide"),
            Slot("phone_signal", R.string.slot_phone_signal, "android:drawable/ic_signal_cellular_4_4_bar"),
            Slot("phone_evdo_signal", R.string.slot_phone_evdo_signal, "android:drawable/stat_sys_signal_evdo_4"),
            Slot("csg", R.string.slot_csg, "zz_moto_stat_sys_roaming_cdma_femtocell_wide"),
            Slot("felica_lock", R.string.slot_felica_lock, "stat_sys_felica_lock"),
        ),
    ),
)

// The slots in the order the status bar draws them, left to right: the slot list of the same dumpsys,
// with the battery moved to the end, where the status bar draws it.
val STATUS_BAR_ORDER = listOf(
    "active_stylus__external", "screen_record", "dual_space_profile", "vault_profile", "connected_display",
    "stacked_mobile", "satellite", "alarm_clock", "rotate", "headset", "data_saver", "ime", "sync_failing",
    "sync_active", "nfc", "felica_lock", "tty", "speakerphone", "cdma_eri", "data_connection", "phone_evdo_signal",
    "phone_signal", "secure", "managed_profile", "cast", "vpn", "bluetooth", "camera", "microphone", "location",
    "mute", "volume", "zen", "csg", "network_speed", "active_stylus", "ims", "ethernet", "wifi", "hotspot", "mobile",
    "airplane", "sensors_off", "battery",
)
