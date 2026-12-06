package io.github.thephaseless.barber

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Resources
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "Barber"
private const val SYSTEM_UI = "com.android.systemui"

/** A context over System UI's resources, null when the package cannot be read. No code of System UI is loaded. */
internal fun systemUiContext(context: Context): Context? = try {
    context.createPackageContext(SYSTEM_UI, 0)
} catch (e: Exception) {
    Log.w(TAG, "System UI resources are not readable: $e")
    null
}

/**
 * The device's own list of status bar slots (the framework's config_statusBarIcons), null when it has none.
 * Read through [context], not Resources.getSystem(), which misses overlays enabled after the system started.
 */
@SuppressLint("DiscouragedApi") // By name on purpose: the array is not public API, so it has no constant.
internal fun readSlotArray(context: Context): List<String>? = try {
    val resources = context.resources
    resources.getStringArray(resources.getIdentifier("config_statusBarIcons", "array", "android")).toList()
} catch (e: Resources.NotFoundException) {
    null
}

/** What this device's System UI hides while the setting is unset. Android 11 names the array differently. */
@SuppressLint("DiscouragedApi")
internal fun readDefaultHidden(systemUi: Context?): Set<String> {
    val resources = systemUi?.resources ?: return AOSP_DEFAULT_HIDDEN
    for (name in listOf("config_statusBarIconsToExclude", "config_statusBarIconBlackList")) {
        val id = resources.getIdentifier(name, "array", SYSTEM_UI)
        if (id != 0) return resources.getStringArray(id).toSet()
    }
    return AOSP_DEFAULT_HIDDEN
}

/** Whether the device has the resource named like "android:string/status_bar_screen_record". */
@SuppressLint("DiscouragedApi")
internal fun resourceExists(context: Context, systemUi: Context?, name: String): Boolean =
    (systemUi ?: context).resources.getIdentifier(name, null, null) != 0

/**
 * An icon for every slot in [ids], with its longer side [size] pixels. System UI's own drawable comes first:
 * the one the app knows by name, then a guess from the slot's name. A slot without a usable one gets the
 * drawable bundled with the app, and a slot the app does not know gets a plain dot.
 */
@SuppressLint("DiscouragedApi") // By name on purpose: the numeric ids change with every System UI build.
internal fun loadSlotIcons(
    context: Context,
    systemUi: Context?,
    ids: List<String>,
    size: Int,
): Map<String, ImageBitmap> =
    ids.mapNotNull { id ->
        val known = KNOWN_BY_ID[id]
        val fromSystem = systemUi?.let {
            listOfNotNull(known?.systemIcon, "stat_sys_$id").firstNotNullOfOrNull { name ->
                render(systemUi, systemUi.resources.getIdentifier(name, "drawable", SYSTEM_UI), size)
            }
        }
        // A bundled drawable that does not load leaves the row without an icon; it must not end the app.
        (fromSystem ?: render(context, known?.icon ?: R.drawable.ic_symbol_circle, size))?.let { id to it }
    }.toMap()

/** The drawable as a bitmap, or null when it is missing, does not load or draws nothing. */
private fun render(context: Context, id: Int, size: Int): ImageBitmap? {
    if (id == 0) return null
    return try {
        val drawable = context.getDrawable(id)!!
        // A drawable without a size of its own (a colour) has nothing to scale.
        if (drawable.intrinsicWidth <= 0 || drawable.intrinsicHeight <= 0) return null
        val scale = size.toFloat() / max(drawable.intrinsicWidth, drawable.intrinsicHeight)
        val width = (drawable.intrinsicWidth * scale).roundToInt().coerceAtLeast(1)
        val height = (drawable.intrinsicHeight * scale).roundToInt().coerceAtLeast(1)
        val bitmap = drawable.toBitmap(width, height)
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        // The app tints the icons itself, so only the alpha counts.
        if (pixels.any { it ushr 24 != 0 }) bitmap.asImageBitmap() else null
    } catch (e: Exception) {
        Log.w(TAG, "Drawable $id of ${context.packageName} does not load: $e")
        null
    }
}
