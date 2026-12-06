package io.github.thephaseless.barber

/** Settings.Secure key System UI reads: the comma-separated status bar slots to hide. */
const val ICON_BLACKLIST = "icon_blacklist"

// What AOSP's System UI hides while the setting is unset. Android 10 and older have these two in code; later
// versions keep them in an array that the app reads from the device, with this as the fallback.
val AOSP_DEFAULT_HIDDEN = setOf("rotate", "headset")

/** The slots a raw setting value hides. Null is the unset setting, so the system default applies. */
fun hiddenSlots(raw: String?, defaultHidden: Set<String> = AOSP_DEFAULT_HIDDEN): Set<String> =
    raw?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet() ?: defaultHidden

// From Android 14 System UI files an icon that another process sets (Telecom's "speakerphone", the keyboard
// service's "ime") under "<slot>__external" and compares the hide list by the whole name, so a row stands for both.
const val EXTERNAL_SUFFIX = "__external"

/** The row an entry of the setting or of the device's list belongs to. */
fun rowOf(entry: String): String = entry.removeSuffix(EXTERNAL_SUFFIX)

/** The rows that [entries] of the setting switch off. */
fun hiddenRows(entries: Set<String>): Set<String> = entries.map(::rowOf).toSet()

/**
 * The value to write so the row [slot] is hidden or shown, under both of its names (the external one changes
 * nothing before Android 14). Every other entry stays, in order, known to the app or not.
 */
fun withSlot(raw: String?, slot: String, hidden: Boolean, defaultHidden: Set<String> = AOSP_DEFAULT_HIDDEN): String {
    val names = setOf(slot, slot + EXTERNAL_SUFFIX)
    return hiddenSlots(raw, defaultHidden).let { if (hidden) it + names else it - names }.joinToString(",")
}
