package app.statusbaricons

import java.io.File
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
    fun theAppListsEachOfThe44SlotsOnce() {
        val ids = SLOT_GROUPS.flatMap { it.slots }.map { it.id }
        assertEquals(44, ids.size)
        assertEquals(44, ids.toSet().size)
    }

    @Test
    fun everySlotIsLabelledByTheStringNamedAfterIt() {
        for (slot in SLOT_GROUPS.flatMap { it.slots }) {
            assertEquals(slot.id, R.string::class.java.getField("slot_${slot.id}").getInt(null), slot.label)
        }
    }

    @Test
    fun everySlotNamesADrawable() {
        val name = Regex("(android:drawable/)?[a-z0-9_]+")
        val wrong = SLOT_GROUPS.flatMap { it.slots }.filter { !name.matches(it.icon) }.map { it.id }
        assertEquals(emptyList<String>(), wrong)
    }

    @Test
    fun thePreviewOrderHoldsEachOfThe44SlotsOnce() {
        assertEquals(44, STATUS_BAR_ORDER.size)
        assertEquals(SLOT_GROUPS.flatMap { it.slots }.map { it.id }.toSet(), STATUS_BAR_ORDER.toSet())
    }

    @Test
    fun englishAndPolishHoldTheSameStringsWith44SlotLabels() {
        // Gradle runs unit tests with the module directory as the working directory.
        fun names(dir: String) = Regex("<string name=\"(\\w+)\"")
            .findAll(File("src/main/res/$dir/strings.xml").readText())
            .map { it.groupValues[1] }
            .toList()
        val english = names("values")
        assertEquals(english, names("values-pl"))
        assertEquals(44, english.count { it.startsWith("slot_") })
    }
}
