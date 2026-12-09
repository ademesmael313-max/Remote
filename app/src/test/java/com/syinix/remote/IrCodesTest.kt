package com.syinix.remote

import com.syinix.remote.data.IrProfile
import com.syinix.remote.data.RemoteButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IrCodesTest {

    @Test
    fun `every preset has power and navigation codes`() {
        for (profile in IrProfile.BUILT_IN) {
            assertNotNull("${profile.id} missing POWER", profile.commandFor(RemoteButton.POWER))
            assertNotNull("${profile.id} missing DPAD_UP", profile.commandFor(RemoteButton.DPAD_UP))
            assertNotNull("${profile.id} missing VOLUME_UP", profile.commandFor(RemoteButton.VOLUME_UP))
            assertNotNull("${profile.id} missing CHANNEL_UP", profile.commandFor(RemoteButton.CHANNEL_UP))
        }
    }

    @Test
    fun `commands fit one NEC byte and addresses fit the format`() {
        for (profile in IrProfile.BUILT_IN) {
            val maxAddress = if (profile.format == com.syinix.remote.ir.NecFormat.STANDARD) 0xFF else 0xFFFF
            assertTrue("${profile.id} address out of range", profile.address in 0..maxAddress)
            profile.codes.values.forEach { cmd ->
                assertTrue("command out of range: $cmd", cmd in 0..0xFF)
            }
        }
    }

    @Test
    fun `legacy IR preset is the default for non-Android Syinix`() {
        assertEquals(IrProfile.SYINIX_LEGACY, IrProfile.DEFAULT)
        assertEquals("SYINIX_LEGACY", IrProfile.BUILT_IN.first().id)
    }

    @Test
    fun `fromId resolves presets and rejects unknown ids`() {
        assertEquals(IrProfile.HISENSE, IrProfile.fromId("HISENSE"))
        assertNull(IrProfile.fromId("NOPE"))
        assertNull(IrProfile.fromId(null))
    }

    @Test
    fun `withCommand adds and overrides without mutating the preset`() {
        val base = IrProfile.SYINIX_TCL
        val before = base.codes.size
        // SEARCH has no IR code in any preset, so this must be a genuine add.
        val withSearch = base.withCommand(RemoteButton.SEARCH, 0x33)
        val replaced = base.withCommand(RemoteButton.POWER, 0x77)

        assertEquals(before + 1, withSearch.codes.size)
        assertEquals(0x33, withSearch.commandFor(RemoteButton.SEARCH))
        assertEquals(0x77, replaced.commandFor(RemoteButton.POWER))
        assertEquals(0x02, base.commandFor(RemoteButton.POWER)) // original untouched
        assertTrue(base.missing(RemoteButton.SEARCH))
    }

    @Test
    fun `android-only buttons have no IR codes in any preset`() {
        // You cannot launch YouTube over infrared on a non-Android TV.
        for (profile in IrProfile.BUILT_IN) {
            assertNull("${profile.id} should not claim YOUTUBE", profile.commandFor(RemoteButton.YOUTUBE))
            assertNull("${profile.id} should not claim NETFLIX", profile.commandFor(RemoteButton.NETFLIX))
        }
    }
}
