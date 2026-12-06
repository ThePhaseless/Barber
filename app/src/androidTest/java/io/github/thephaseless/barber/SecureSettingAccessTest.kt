package io.github.thephaseless.barber

import android.Manifest
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Runs on the phone as the app's own uid, with no screen involved: `am instrument` starts it.
 * [appCanReadTheSetting] must pass even before the adb grant, [appCanWriteAndClearTheSetting] only after it.
 */
class SecureSettingAccessTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val resolver = context.contentResolver

    @Test
    fun appCanReadTheSetting() {
        Settings.Secure.getString(resolver, ICON_BLACKLIST) // throws SecurityException when the read is refused
    }

    @Test
    fun appCanWriteAndClearTheSetting() {
        // The screen enables its switches from this same check.
        assertEquals(
            PackageManager.PERMISSION_GRANTED,
            context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS),
        )
        val before = Settings.Secure.getString(resolver, ICON_BLACKLIST)
        try {
            val value = withSlot(before, "vpn", hidden = true)
            Settings.Secure.putString(resolver, ICON_BLACKLIST, value)
            assertEquals(value, Settings.Secure.getString(resolver, ICON_BLACKLIST))

            Settings.Secure.putString(resolver, ICON_BLACKLIST, null)
            assertNull(Settings.Secure.getString(resolver, ICON_BLACKLIST))
        } finally {
            Settings.Secure.putString(resolver, ICON_BLACKLIST, before)
        }
    }
}
