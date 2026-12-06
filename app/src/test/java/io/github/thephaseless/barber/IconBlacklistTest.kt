package io.github.thephaseless.barber

import org.junit.Assert.assertEquals
import org.junit.Test

class IconBlacklistTest {
    @Test
    fun unsetSettingHidesTheSystemDefaults() {
        assertEquals(setOf("rotate", "headset"), hiddenSlots(null))
    }

    @Test
    fun emptySettingHidesNothing() {
        assertEquals(emptySet<String>(), hiddenSlots(""))
    }

    @Test
    fun parsingSkipsBlanksAndDuplicates() {
        assertEquals(setOf("wifi", "vpn"), hiddenSlots("wifi, ,vpn,,wifi"))
    }

    @Test
    fun hidingKeepsUnknownEntriesAndTheirOrder() {
        assertEquals("some_oem_slot,wifi,vpn", withSlot("some_oem_slot,wifi", "vpn", hidden = true))
    }

    @Test
    fun showingRemovesOnlyThatSlot() {
        assertEquals("some_oem_slot,vpn", withSlot("some_oem_slot,wifi,vpn", "wifi", hidden = false))
    }

    @Test
    fun hidingAnAlreadyHiddenSlotChangesNothing() {
        assertEquals("wifi,vpn", withSlot("wifi,vpn", "wifi", hidden = true))
    }

    @Test
    fun firstWriteKeepsTheSystemDefaultsHidden() {
        assertEquals("rotate,headset,wifi", withSlot(null, "wifi", hidden = true))
    }

    @Test
    fun showingADefaultHiddenSlotWritesTheRest() {
        assertEquals("headset", withSlot(null, "rotate", hidden = false))
    }

    @Test
    fun showingTheLastHiddenSlotWritesAnEmptyList() {
        assertEquals("", withSlot("wifi", "wifi", hidden = false))
    }

    @Test
    fun unsetSettingHidesWhatTheDeviceHidesByDefault() {
        assertEquals(setOf("rotate"), hiddenSlots(null, defaultHidden = setOf("rotate")))
        assertEquals("rotate,wifi", withSlot(null, "wifi", hidden = true, defaultHidden = setOf("rotate")))
    }
}
