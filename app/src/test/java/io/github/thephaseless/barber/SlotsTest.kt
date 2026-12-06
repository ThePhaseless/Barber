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

    // The rows for the 44 slots that phone's status bar reports (dumpsys of SystemUIService), in its order. They are
    // 43: "active_stylus__external" shares the row of "active_stylus", which the array declares.
    private val motorolaSlots = listOf(
        "screen_record",
        "dual_space_profile",
        "vault_profile",
        "connected_display",
        "stacked_mobile",
        "satellite",
    ) + motorolaArray

    @Test
    fun aDeviceWithEveryProbedResourceListsItsArrayAndTheProbedSlots() {
        assertEquals(motorolaSlots, deviceSlots(motorolaArray, { true }, emptySet(), sdk = 37))
    }

    @Test
    fun aProbedSlotIsLeftOutWhenItsResourceIsMissing() {
        val slots =
            deviceSlots(motorolaArray, { it == "android:string/status_bar_screen_record" }, emptySet(), sdk = 35)
        assertEquals(listOf("clock", "screen_record") + motorolaArray, slots)
    }

    @Test
    fun aProbedSlotTheArrayDeclaresIsListedOnce() {
        val slots = deviceSlots(listOf("wifi", "screen_record"), { true }, emptySet(), sdk = 35)
        assertEquals(1, slots.count { it == "screen_record" })
        assertEquals("screen_record", slots.last())
    }

    @Test
    fun anUnreadableOrEmptyArrayFallsBackToAosp() {
        assertEquals(listOf("clock") + AOSP_SLOTS, deviceSlots(null, { false }, emptySet(), sdk = 35))
        assertEquals(listOf("clock") + AOSP_SLOTS, deviceSlots(listOf("", " "), { false }, emptySet(), sdk = 35))
    }

    @Test
    fun theClockIsListedFirstExceptWhereSystemUiIgnoresIt() {
        val withoutProbe = deviceSlots(motorolaArray, { it != CLOCK_IGNORED_PROBE }, emptySet(), sdk = 35)
        assertEquals(listOf("clock") + motorolaSlots, withoutProbe)
        // The Motorola: no clock row, unless the setting already hides the clock and the row is needed to undo that.
        assertEquals(motorolaSlots, deviceSlots(motorolaArray, { true }, emptySet(), sdk = 35))
        assertEquals(motorolaSlots + "clock", deviceSlots(motorolaArray, { true }, setOf("clock"), sdk = 35))
        assertEquals(listOf("clock", "wifi"), deviceSlots(listOf("clock", "wifi"), { false }, emptySet(), sdk = 35))
    }

    @Test
    fun theClockIsLeftOutFromAndroid16WhereItMayIgnoreTheSetting() {
        assertEquals(listOf("clock", "wifi"), deviceSlots(listOf("wifi"), { false }, emptySet(), sdk = 35))
        assertEquals(listOf("wifi"), deviceSlots(listOf("wifi"), { false }, emptySet(), sdk = 36))
        // Still listed when the setting holds it, so it can be removed again.
        assertEquals(listOf("wifi", "clock"), deviceSlots(listOf("wifi"), { false }, setOf("clock"), sdk = 36))
    }

    @Test
    fun externalNamesShareTheRowOfTheirSlot() {
        val hidden = setOf("ime__external", "some_oem_slot__external", "wifi")
        assertEquals(
            listOf("wifi", "ime", "some_oem_slot"),
            deviceSlots(listOf("wifi", "ime__external", "ime"), { false }, hidden, sdk = 36),
        )
        // The stylus probe adds no second row to a device whose array has the slot.
        assertEquals(1, deviceSlots(motorolaArray, { true }, emptySet(), sdk = 37).count { it == "active_stylus" })
        assertEquals("active_stylus", deviceSlots(listOf("wifi"), { true }, emptySet(), sdk = 37).first())
    }

    @Test
    fun android8ListsTheThreeSlotsItsArrayLeavesOut() {
        assertEquals(
            listOf("clock", "wifi", "mobile", "airplane", "ethernet"),
            deviceSlots(listOf("wifi"), { false }, emptySet(), sdk = 26),
        )
        assertEquals(listOf("clock", "wifi"), deviceSlots(listOf("wifi"), { false }, emptySet(), sdk = 27))
    }

    @Test
    fun callMuteIsListedOnlyWhereTheDeviceOrTheSettingNamesIt() {
        assertTrue("telecom_mute" !in deviceSlots(null, { true }, emptySet(), sdk = 37))
        assertEquals(listOf("wifi", "telecom_mute"), deviceSlots(listOf("wifi"), { false }, setOf("telecom_mute"), 37))
        assertEquals(SlotGroup.SOUND, KNOWN_BY_ID.getValue("telecom_mute").group)
    }

    @Test
    fun hiddenEntriesTheDeviceDoesNotDeclareAreListedLast() {
        assertEquals(
            listOf("clock", "wifi", "vpn", "some_oem_slot"),
            deviceSlots(listOf("wifi", "vpn"), { false }, setOf("vpn", "some_oem_slot"), sdk = 35),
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
