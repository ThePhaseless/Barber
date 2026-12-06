package io.github.thephaseless.barber

/** The sections of the list. [title] is a string resource. */
enum class SlotGroup(val title: Int) {
    CONNECTIVITY(R.string.group_connectivity),
    SOUND(R.string.group_sound),
    SYSTEM(R.string.group_system),
    OTHER(R.string.group_other),
}

/**
 * A slot the app can describe. [label] is a string resource. [icon] is the drawable bundled with the app, shown
 * when System UI has no usable one. [systemIcon] names the drawable to try first: a System UI drawable, or a
 * framework one written as "android:drawable/name". The names come from AOSP and from a Motorola build.
 */
class KnownSlot(val id: String, val group: SlotGroup, val label: Int, val icon: Int, val systemIcon: String)

val KNOWN_SLOTS = listOf(
    KnownSlot("wifi", SlotGroup.CONNECTIVITY, R.string.slot_wifi, R.drawable.ic_symbol_wifi, "ic_wifi_3"),
    KnownSlot(
        "mobile",
        SlotGroup.CONNECTIVITY,
        R.string.slot_mobile,
        R.drawable.ic_symbol_signal_cellular_alt,
        "ic_mobile_4_4_bar",
    ),
    KnownSlot(
        "stacked_mobile",
        SlotGroup.CONNECTIVITY,
        R.string.slot_stacked_mobile,
        R.drawable.ic_symbol_signal_cellular_alt,
        "zz_moto_stat_sys_signal_4_of_4_separated_wide_vzw_dual",
    ),
    KnownSlot(
        "call_strength",
        SlotGroup.CONNECTIVITY,
        R.string.slot_call_strength,
        R.drawable.ic_symbol_call,
        "stat_sys_call_strength",
    ),
    KnownSlot(
        "no_calling",
        SlotGroup.CONNECTIVITY,
        R.string.slot_no_calling,
        R.drawable.ic_symbol_phone_disabled,
        "stat_sys_no_calling",
    ),
    KnownSlot(
        "airplane",
        SlotGroup.CONNECTIVITY,
        R.string.slot_airplane,
        R.drawable.ic_symbol_airplanemode_active,
        "stat_sys_airplane_mode",
    ),
    KnownSlot(
        "bluetooth",
        SlotGroup.CONNECTIVITY,
        R.string.slot_bluetooth,
        R.drawable.ic_symbol_bluetooth,
        "stat_sys_data_bluetooth_connected",
    ),
    KnownSlot(
        "hotspot",
        SlotGroup.CONNECTIVITY,
        R.string.slot_hotspot,
        R.drawable.ic_symbol_wifi_tethering,
        "stat_sys_hotspot",
    ),
    KnownSlot("vpn", SlotGroup.CONNECTIVITY, R.string.slot_vpn, R.drawable.ic_symbol_vpn_key, "stat_sys_vpn_ic"),
    KnownSlot("nfc", SlotGroup.CONNECTIVITY, R.string.slot_nfc, R.drawable.ic_symbol_nfc, "zz_moto_stat_sys_nfc"),
    KnownSlot(
        "ims",
        SlotGroup.CONNECTIVITY,
        R.string.slot_ims,
        R.drawable.ic_symbol_wifi_calling,
        "zz_moto_stat_sys_ims_lte",
    ),
    KnownSlot(
        "satellite",
        SlotGroup.CONNECTIVITY,
        R.string.slot_satellite,
        R.drawable.ic_symbol_satellite_alt,
        "ic_satellite_connected_2",
    ),
    KnownSlot(
        "ethernet",
        SlotGroup.CONNECTIVITY,
        R.string.slot_ethernet,
        R.drawable.ic_symbol_settings_ethernet,
        "stat_sys_ethernet_fully",
    ),
    KnownSlot(
        "data_saver",
        SlotGroup.CONNECTIVITY,
        R.string.slot_data_saver,
        R.drawable.ic_symbol_data_saver_on,
        "stat_sys_data_saver",
    ),
    KnownSlot(
        "network_speed",
        SlotGroup.CONNECTIVITY,
        R.string.slot_network_speed,
        R.drawable.ic_symbol_speed,
        "ic_activity_down",
    ),
    KnownSlot(
        "cast",
        SlotGroup.CONNECTIVITY,
        R.string.slot_cast,
        R.drawable.ic_symbol_cast_connected,
        "ic_cast_connected",
    ),

    KnownSlot(
        "volume",
        SlotGroup.SOUND,
        R.string.slot_volume,
        R.drawable.ic_symbol_vibration,
        "stat_sys_ringer_vibrate",
    ),
    KnownSlot(
        "mute",
        SlotGroup.SOUND,
        R.string.slot_mute,
        R.drawable.ic_symbol_notifications_off,
        "stat_sys_ringer_silent",
    ),
    KnownSlot("zen", SlotGroup.SOUND, R.string.slot_zen, R.drawable.ic_symbol_do_not_disturb_on, "stat_sys_dnd"),
    KnownSlot("alarm_clock", SlotGroup.SOUND, R.string.slot_alarm_clock, R.drawable.ic_symbol_alarm, "stat_sys_alarm"),
    KnownSlot("headset", SlotGroup.SOUND, R.string.slot_headset, R.drawable.ic_symbol_headphones, "stat_sys_headset"),
    KnownSlot(
        "speakerphone",
        SlotGroup.SOUND,
        R.string.slot_speakerphone,
        R.drawable.ic_symbol_speaker_phone,
        "android:drawable/stat_sys_speakerphone",
    ),

    KnownSlot(
        "battery",
        SlotGroup.SYSTEM,
        R.string.slot_battery,
        R.drawable.ic_symbol_battery_full,
        "android:drawable/ic_battery",
    ),
    KnownSlot("clock", SlotGroup.SYSTEM, R.string.slot_clock, R.drawable.ic_symbol_schedule, "stat_sys_clock"),
    KnownSlot(
        "rotate",
        SlotGroup.SYSTEM,
        R.string.slot_rotate,
        R.drawable.ic_symbol_screen_rotation,
        "stat_sys_rotate_portrait",
    ),
    KnownSlot(
        "location",
        SlotGroup.SYSTEM,
        R.string.slot_location,
        R.drawable.ic_symbol_location_on,
        "ic_privacy_location",
    ),
    KnownSlot("camera", SlotGroup.SYSTEM, R.string.slot_camera, R.drawable.ic_symbol_videocam, "ic_privacy_camera"),
    KnownSlot("microphone", SlotGroup.SYSTEM, R.string.slot_microphone, R.drawable.ic_symbol_mic, "ic_privacy_mic"),
    KnownSlot(
        "sensors_off",
        SlotGroup.SYSTEM,
        R.string.slot_sensors_off,
        R.drawable.ic_symbol_sensors_off,
        "stat_sys_sensors_off",
    ),
    KnownSlot(
        "screen_record",
        SlotGroup.SYSTEM,
        R.string.slot_screen_record,
        R.drawable.ic_symbol_screen_record,
        "ic_screenrecord",
    ),
    KnownSlot(
        "connected_display",
        SlotGroup.SYSTEM,
        R.string.slot_connected_display,
        R.drawable.ic_symbol_desktop_windows,
        "stat_sys_connected_display",
    ),
    KnownSlot(
        "managed_profile",
        SlotGroup.SYSTEM,
        R.string.slot_managed_profile,
        R.drawable.ic_symbol_work,
        "android:drawable/stat_sys_managed_profile_status",
    ),
    KnownSlot(
        "ime",
        SlotGroup.SYSTEM,
        R.string.slot_ime,
        R.drawable.ic_symbol_keyboard,
        "android:drawable/ic_ime_switcher",
    ),
    KnownSlot(
        "sync_active",
        SlotGroup.SYSTEM,
        R.string.slot_sync_active,
        R.drawable.ic_symbol_sync,
        "android:drawable/stat_notify_sync_anim0",
    ),
    KnownSlot(
        "sync_failing",
        SlotGroup.SYSTEM,
        R.string.slot_sync_failing,
        R.drawable.ic_symbol_sync_problem,
        "android:drawable/stat_notify_sync_error",
    ),

    KnownSlot(
        "active_stylus",
        SlotGroup.OTHER,
        R.string.slot_active_stylus,
        R.drawable.ic_symbol_stylus,
        "stat_stylus_battery_high",
    ),
    KnownSlot(
        "active_stylus__external",
        SlotGroup.OTHER,
        R.string.slot_active_stylus__external,
        R.drawable.ic_symbol_stylus,
        "stat_stylus_battery_high",
    ),
    KnownSlot(
        "dual_space_profile",
        SlotGroup.OTHER,
        R.string.slot_dual_space_profile,
        R.drawable.ic_symbol_space_dashboard,
        "zz_moto_icon_status_bar_dual_space",
    ),
    KnownSlot(
        "vault_profile",
        SlotGroup.OTHER,
        R.string.slot_vault_profile,
        R.drawable.ic_symbol_shield_lock,
        "zz_moto_icon_status_bar_vault",
    ),
    KnownSlot("secure", SlotGroup.OTHER, R.string.slot_secure, R.drawable.ic_symbol_lock, "android:drawable/ic_secure"),
    KnownSlot("tty", SlotGroup.OTHER, R.string.slot_tty, R.drawable.ic_symbol_tty, "stat_sys_tty_mode"),
    KnownSlot(
        "cdma_eri",
        SlotGroup.OTHER,
        R.string.slot_cdma_eri,
        R.drawable.ic_symbol_cell_tower,
        "zz_moto_stat_sys_roaming_cdma_0_wide",
    ),
    KnownSlot(
        "data_connection",
        SlotGroup.OTHER,
        R.string.slot_data_connection,
        R.drawable.ic_symbol_swap_vert,
        "zz_moto_stat_sys_data_connected_4g_lte_wide",
    ),
    KnownSlot(
        "phone_signal",
        SlotGroup.OTHER,
        R.string.slot_phone_signal,
        R.drawable.ic_symbol_signal_cellular_4_bar,
        "android:drawable/ic_signal_cellular_4_4_bar",
    ),
    KnownSlot(
        "phone_evdo_signal",
        SlotGroup.OTHER,
        R.string.slot_phone_evdo_signal,
        R.drawable.ic_symbol_signal_cellular_4_bar,
        "android:drawable/stat_sys_signal_evdo_4",
    ),
    KnownSlot(
        "csg",
        SlotGroup.OTHER,
        R.string.slot_csg,
        R.drawable.ic_symbol_cell_tower,
        "zz_moto_stat_sys_roaming_cdma_femtocell_wide",
    ),
    KnownSlot(
        "felica_lock",
        SlotGroup.OTHER,
        R.string.slot_felica_lock,
        R.drawable.ic_symbol_enhanced_encryption,
        "stat_sys_felica_lock",
    ),
)

val KNOWN_BY_ID = KNOWN_SLOTS.associateBy { it.id }

// AOSP's config_statusBarIcons (frameworks/base core/res/res/values/config.xml at android-16.0.0_r1), used
// when the device's own array cannot be read.
val AOSP_SLOTS = listOf(
    "no_calling", "call_strength", "alarm_clock", "rotate", "headset", "data_saver", "ime", "sync_failing",
    "sync_active", "nfc", "tty", "speakerphone", "cdma_eri", "data_connection", "phone_evdo_signal", "phone_signal",
    "secure", "managed_profile", "connected_display", "vpn", "bluetooth", "camera", "microphone", "location", "mute",
    "volume", "zen", "screen_record", "cast", "ethernet", "satellite", "wifi", "hotspot", "stacked_mobile", "mobile",
    "airplane", "battery", "sensors_off",
)

// Slots System UI adds in code, so a device's config_statusBarIcons can miss them. Such a slot is listed when the
// resource next to it exists on the device. The order is the one a Motorola status bar draws them in.
val PROBED_SLOTS = listOf(
    "active_stylus__external" to "android:string/status_bar_active_stylus",
    "screen_record" to "android:string/status_bar_screen_record",
    "dual_space_profile" to "com.android.systemui:string/status_bar_dual_space_profile",
    "vault_profile" to "com.android.systemui:string/status_bar_vault_profile",
    "connected_display" to "android:string/status_bar_connected_display",
    "stacked_mobile" to "android:string/status_bar_stacked_mobile",
    "satellite" to "android:string/status_bar_oem_satellite",
)

// No array declares the clock, yet AOSP's clock hides when the setting holds "clock" (Clock.java, Android 8 to
// 16), so the row is listed. Motorola's own clock ignores the setting: the row is left out where System UI has
// this resource. The resource only shows that Motorola's clock is on the device, which is all that is known.
const val CLOCK_IGNORED_PROBE = "com.android.systemui:color/zz_moto_modern_clock_color"

/**
 * The slots to list, in the order the status bar draws them. [array] is the device's config_statusBarIcons, null
 * when it cannot be read. [exists] says whether a resource is on the device. [hidden] are the entries of the
 * setting: one the device does not declare is listed too, so it can be switched back on.
 */
fun deviceSlots(array: List<String>?, exists: (String) -> Boolean, hidden: Set<String>): List<String> {
    val declared = array?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() } ?: AOSP_SLOTS
    val clock = if (exists(CLOCK_IGNORED_PROBE)) emptyList() else listOf("clock")
    val probed = PROBED_SLOTS.filter { (id, resource) -> id !in declared && exists(resource) }.map { it.first }
    return (clock + probed + declared + hidden).distinct()
}

/** The rows of each section: the slots the app knows in the order of [KNOWN_SLOTS], the others under "Other". */
fun groupedSlots(ids: List<String>): Map<SlotGroup, List<String>> {
    val known = KNOWN_SLOTS.filter { it.id in ids }.groupBy({ it.group }, { it.id })
    val unknown = ids.filter { it !in KNOWN_BY_ID }
    return SlotGroup.entries.associateWith { known[it].orEmpty() + if (it == SlotGroup.OTHER) unknown else emptyList() }
}

/** [ids] as the preview draws them: the status bar draws the battery last, whatever its place in the list. */
fun previewOrder(ids: List<String>): List<String> = ids.sortedBy { it == "battery" }

/** A label for a slot the app has no text for: "knox_container" becomes "Knox container". */
fun readableName(id: String): String = id.replace('_', ' ').trim().replaceFirstChar { it.uppercase() }
