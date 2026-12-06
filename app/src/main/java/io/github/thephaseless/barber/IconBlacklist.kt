package io.github.thephaseless.barber

/** Settings.Secure key System UI reads: the comma-separated status bar slots to hide. */
const val ICON_BLACKLIST = "icon_blacklist"

// What AOSP's System UI hides while the setting is unset. Android 10 and older have these two in code; later
// versions keep them in an array that the app reads from the device, with this as the fallback.
val AOSP_DEFAULT_HIDDEN = setOf("rotate", "headset")

/** The slots a raw setting value hides. Null is the unset setting, so the system default applies. */
fun hiddenSlots(raw: String?, defaultHidden: Set<String> = AOSP_DEFAULT_HIDDEN): Set<String> =
    raw?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet() ?: defaultHidden

/** The value to write so [slot] is hidden or shown. Every other entry stays, in order, known to the app or not. */
fun withSlot(raw: String?, slot: String, hidden: Boolean, defaultHidden: Set<String> = AOSP_DEFAULT_HIDDEN): String =
    hiddenSlots(raw, defaultHidden).let { if (hidden) it + slot else it - slot }.joinToString(",")
