package io.github.thephaseless.barber

import org.junit.Assert.assertEquals
import org.junit.Test

class PermissionDialogTest {
    private val id = "io.github.thephaseless.barber"

    // The shown command without the zero-width spaces.
    private val visible = shownCommand(id).filterNot { it.code == 0x200B }

    @Test
    fun theShownCommandIsTheCopiedOneWithOnlyLineBreaksAdded() {
        assertEquals(grantCommand(id), visible.replace("\n", " "))
    }

    @Test
    fun theShownCommandPutsThePackageAndThePermissionOnTheirOwnLines() {
        assertEquals(listOf("adb shell pm grant", id, "android.permission.WRITE_SECURE_SETTINGS"), visible.lines())
    }

    @Test
    fun aLineOfTheShownCommandCanBreakAfterEveryDot() {
        assertEquals("io." + Char(0x200B) + "github", shownCommand("io.github").lines()[1])
    }
}
