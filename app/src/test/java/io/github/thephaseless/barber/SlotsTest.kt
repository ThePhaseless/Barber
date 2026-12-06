package io.github.thephaseless.barber

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SlotsTest {
    // config_statusBarIcons of a Motorola signature 27 on Android 17, read with
    // `adb shell cmd overlay lookup android android:array/config_statusBarIcons`.
    private val motorolaArray = listOf(
        "alarm_clock", "rotate", "headset", "data_saver", "ime", "sync_failing", "sync_active", "nfc", "felica_lock",
        "tty", "speakerphone", "cdma_eri", "data_connection", "phone_evdo_signal", "phone_signal", "secure",
        "managed_profile", "cast", "vpn", "bluetooth", "camera", "microphone", "location", "mute", "volume", "zen",
        "csg", "network_speed", "active_stylus", "ims", "ethernet", "wifi", "hotspot", "mobile", "airplane", "battery",
        "sensors_off",
    )

    // The 44 slots that phone's status bar reports (dumpsys of SystemUIService), in its order.
    private val motorolaSlots = listOf(
        "active_stylus__external",
        "screen_record",
        "dual_space_profile",
        "vault_profile",
        "connected_display",
        "stacked_mobile",
        "satellite",
    ) + motorolaArray

    @Test
    fun aDeviceWithEveryProbedResourceListsItsArrayAndTheProbedSlots() {
        assertEquals(motorolaSlots, deviceSlots(motorolaArray, { true }, emptySet()))
    }

    @Test
    fun aProbedSlotIsLeftOutWhenItsResourceIsMissing() {
        val slots = deviceSlots(motorolaArray, { it == "android:string/status_bar_screen_record" }, emptySet())
        assertEquals(listOf("clock", "screen_record") + motorolaArray, slots)
    }

    @Test
    fun aProbedSlotTheArrayDeclaresIsListedOnce() {
        val slots = deviceSlots(listOf("wifi", "screen_record"), { true }, emptySet())
        assertEquals(1, slots.count { it == "screen_record" })
        assertEquals("screen_record", slots.last())
    }

    @Test
    fun anUnreadableOrEmptyArrayFallsBackToAosp() {
        assertEquals(listOf("clock") + AOSP_SLOTS, deviceSlots(null, { false }, emptySet()))
        assertEquals(listOf("clock") + AOSP_SLOTS, deviceSlots(listOf("", " "), { false }, emptySet()))
    }

    @Test
    fun theClockIsListedFirstExceptWhereSystemUiIgnoresIt() {
        val withoutProbe = deviceSlots(motorolaArray, { it != CLOCK_IGNORED_PROBE }, emptySet())
        assertEquals(listOf("clock") + motorolaSlots, withoutProbe)
        // The Motorola: no clock row, unless the setting already hides the clock and the row is needed to undo that.
        assertEquals(motorolaSlots, deviceSlots(motorolaArray, { true }, emptySet()))
        assertEquals(motorolaSlots + "clock", deviceSlots(motorolaArray, { true }, setOf("clock")))
        assertEquals(listOf("clock", "wifi"), deviceSlots(listOf("clock", "wifi"), { false }, emptySet()))
    }

    @Test
    fun hiddenEntriesTheDeviceDoesNotDeclareAreListedLast() {
        assertEquals(
            listOf("clock", "wifi", "vpn", "some_oem_slot"),
            deviceSlots(listOf("wifi", "vpn"), { false }, setOf("vpn", "some_oem_slot")),
        )
    }

    @Test
    fun theSectionsHoldEverySlotOnceWithUnknownOnesUnderOther() {
        val ids = motorolaSlots + "some_oem_slot"
        val groups = groupedSlots(ids)
        assertEquals(SlotGroup.entries, groups.keys.toList())
        assertEquals(ids.sorted(), groups.values.flatten().sorted())
        assertEquals("some_oem_slot", groups.getValue(SlotGroup.OTHER).last())
        assertEquals(listOf("wifi", "mobile", "stacked_mobile"), groups.getValue(SlotGroup.CONNECTIVITY).take(3))
    }

    @Test
    fun thePreviewDrawsTheBatteryLast() {
        assertEquals(listOf("wifi", "sensors_off", "battery"), previewOrder(listOf("wifi", "battery", "sensors_off")))
        assertEquals(motorolaSlots - "battery" + "battery", previewOrder(motorolaSlots))
    }

    @Test
    fun anUnknownSlotGetsAReadableName() {
        assertEquals("Knox container", readableName("knox_container"))
        assertEquals("Active stylus  external", readableName("active_stylus__external"))
        assertEquals("X", readableName("x"))
    }

    @Test
    fun theAppKnowsEachSlotOnceIncludingEveryAospAndProbedOne() {
        val ids = KNOWN_SLOTS.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(
            emptyList<String>(),
            (AOSP_SLOTS + PROBED_SLOTS.map { it.first } + motorolaSlots + "clock") - ids.toSet(),
        )
    }

    @Test
    fun everyKnownSlotIsLabelledByTheStringNamedAfterIt() {
        for (slot in KNOWN_SLOTS) {
            assertEquals(slot.id, R.string::class.java.getField("slot_${slot.id}").getInt(null), slot.label)
        }
    }

    @Test
    fun everyKnownSlotHasABundledIconAndNamesASystemDrawable() {
        val name = Regex("(android:drawable/)?[a-z0-9_]+")
        // Gradle runs unit tests with the module directory as the working directory.
        val bundled = File("src/main/res/drawable").list()!!.map { it.removeSuffix(".xml") }.toSet()
        val symbols = R.drawable::class.java.fields.filter {
            it.name in bundled
        }.associate { it.getInt(null) to it.name }
        for (slot in KNOWN_SLOTS) {
            assertTrue(slot.id, name.matches(slot.systemIcon))
            assertTrue(slot.id, symbols[slot.icon]?.startsWith("ic_symbol_") == true)
        }
    }

    @Test
    fun englishAndPolishHoldTheSameStringsWithALabelForEveryKnownSlot() {
        fun names(dir: String, file: String) = Regex("<string name=\"(\\w+)\"")
            .findAll(File("src/main/res/$dir/$file").readText())
            .map { it.groupValues[1] }
            .toList()
        for (file in File("src/main/res/values").list()!!.filter { it.startsWith("strings") }) {
            assertEquals(file, names("values", file), names("values-pl", file))
        }
        assertEquals(
            KNOWN_SLOTS.map { "slot_${it.id}" }.sorted(),
            names("values", "strings.xml").filter { it.startsWith("slot_") }.sorted(),
        )
    }
}
