package com.syinix.remote

import com.syinix.remote.data.IrProfile
import com.syinix.remote.data.RemoteButton
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IrCodesTest {

    @Test
    fun `every profile has power and navigation codes`() {
        for (profile in IrProfile.entries) {
            assertNotNull("${profile.name} missing POWER", profile.commandFor(RemoteButton.POWER))
            assertNotNull("${profile.name} missing DPAD_UP", profile.commandFor(RemoteButton.DPAD_UP))
            assertNotNull("${profile.name} missing VOLUME_UP", profile.commandFor(RemoteButton.VOLUME_UP))
        }
    }

    @Test
    fun `all commands are 8-bit and addresses 16-bit`() {
        for (profile in IrProfile.entries) {
            assertTrue(profile.address in 0..0xFFFF)
            profile.codes.values.forEach { cmd ->
                assertTrue("command out of range: $cmd", cmd in 0..0xFF)
            }
        }
    }

    @Test
    fun `fromName falls back to TCL profile`() {
        assertTrue(IrProfile.fromName("UNKNOWN") == IrProfile.SYINIX_TCL)
        assertTrue(IrProfile.fromName("HISENSE") == IrProfile.HISENSE)
    }
}
