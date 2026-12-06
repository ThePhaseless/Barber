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
        assertEquals("some_oem_slot,wifi,vpn,vpn__external", withSlot("some_oem_slot,wifi", "vpn", hidden = true))
    }

    @Test
    fun showingRemovesOnlyThatSlot() {
        assertEquals("some_oem_slot,vpn", withSlot("some_oem_slot,wifi,vpn", "wifi", hidden = false))
    }

    @Test
    fun hidingAnAlreadyHiddenSlotOnlyAddsItsExternalName() {
        assertEquals("wifi,vpn,wifi__external", withSlot("wifi,vpn", "wifi", hidden = true))
        assertEquals("wifi,wifi__external", withSlot("wifi,wifi__external", "wifi", hidden = true))
    }

    @Test
    fun firstWriteKeepsTheSystemDefaultsHidden() {
        assertEquals("rotate,headset,wifi,wifi__external", withSlot(null, "wifi", hidden = true))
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
        assertEquals(
            "rotate,wifi,wifi__external",
            withSlot(null, "wifi", hidden = true, defaultHidden = setOf("rotate")),
        )
    }

    // Android 14 and later name an icon another process sets (Telecom, the keyboard service) "<slot>__external".
    @Test
    fun aRowIsHiddenByItsOwnNameOrItsExternalOne() {
        assertEquals(setOf("ime", "speakerphone", "wifi"), hiddenRows(setOf("ime", "speakerphone__external", "wifi")))
        assertEquals("ime", rowOf("ime__external"))
        assertEquals("ime", rowOf("ime"))
    }

    @Test
    fun showingARowRemovesBothNames() {
        assertEquals("vpn", withSlot("ime,vpn,ime__external", "ime", hidden = false))
        assertEquals("vpn", withSlot("vpn,ime__external", "ime", hidden = false))
    }
}
