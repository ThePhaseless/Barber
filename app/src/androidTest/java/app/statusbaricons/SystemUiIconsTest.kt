package app.statusbaricons

import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Runs on the phone as the app's own uid, like [SecureSettingAccessTest]. It needs no permission.
 * The drawable names in SLOT_GROUPS are those of the phone the app was made for, so it fails on other devices.
 */
class SystemUiIconsTest {
    @Test
    fun everySlotIconLoadsAndIsNotBlank() {
        val icons = loadSlotIcons(InstrumentationRegistry.getInstrumentation().targetContext, 64)
        val broken = SLOT_GROUPS.flatMap { it.slots }.map { it.id }.filter { id ->
            val bitmap = icons[id]?.asAndroidBitmap() ?: return@filter true
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            // The app tints the icons itself, so only the alpha counts: a fully transparent bitmap would show nothing.
            pixels.none { it ushr 24 != 0 }
        }
        assertEquals("slots whose icon is missing or blank", emptyList<String>(), broken)
    }
}
