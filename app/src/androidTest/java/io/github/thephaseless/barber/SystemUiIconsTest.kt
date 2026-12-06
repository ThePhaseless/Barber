package io.github.thephaseless.barber

import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Runs on the phone as the app's own uid, like [SecureSettingAccessTest]. It needs no permission and passes on
 * any device: a slot without a usable System UI drawable gets the bundled icon.
 */
class SystemUiIconsTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val systemUi = systemUiContext(context)

    @Test
    fun theDeviceListsSlotsAndEveryOneGetsAnIcon() {
        // Without the device's own array the app would silently list AOSP's slots.
        val array = readSlotArray(context)
        assertNotNull("config_statusBarIcons is readable", array)
        val slots =
            deviceSlots(array, { resourceExists(context, systemUi, it) }, setOf("some_oem_slot"), Build.VERSION.SDK_INT)
        // loadSlotIcons returns only bitmaps that draw something.
        assertEquals(slots.toSet(), loadSlotIcons(context, systemUi, slots, 64).keys)
    }

    @Test
    fun theDefaultHiddenSlotsAreReadable() {
        assertTrue(readDefaultHidden(systemUi).all { it.isNotBlank() })
    }
}
