package com.syinix.remote

import com.syinix.remote.data.CustomIrProfile
import com.syinix.remote.data.IrProfile
import com.syinix.remote.data.RemoteButton
import com.syinix.remote.ir.NecFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomIrProfileTest {

    @Test
    fun `encode then decode round-trips everything`() {
        val learned = IrProfile.SYINIX_TCL.copy(
            id = IrProfile.CUSTOM_ID,
            displayName = "Custom",
            codes = mapOf(
                RemoteButton.POWER to 0x02,
                RemoteButton.VOLUME_UP to 0x08,
                RemoteButton.CHANNEL_DOWN to 0x11,
            ),
        )
        val decoded = CustomIrProfile.decode(CustomIrProfile.encode(learned))
        assertNotNull(decoded)
        decoded!!
        assertEquals(IrProfile.CUSTOM_ID, decoded.id)
        assertEquals(learned.address, decoded.address)
        assertEquals(learned.format, decoded.format)
        assertEquals(learned.codes, decoded.codes)
    }

    @Test
    fun `standard format survives the round trip`() {
        val profile = IrProfile(
            id = IrProfile.CUSTOM_ID,
            displayName = "Custom",
            note = "",
            format = NecFormat.STANDARD,
            address = 0x20,
            codes = mapOf(RemoteButton.POWER to 0x62),
        )
        val text = CustomIrProfile.encode(profile)
        assertTrue("format name must be in the payload: $text", text.contains("STANDARD"))
        assertEquals(profile.codes, CustomIrProfile.decode(text)?.codes)
        assertEquals(0x20, CustomIrProfile.decode(text)?.address)
    }

    @Test
    fun `seed starts from a matching preset when the address is known`() {
        // 00FF is the published legacy Syinix address → inherit its whole map.
        val seeded = CustomIrProfile.seed(RemoteButton.POWER, 0x00FF, 0x45, NecFormat.EXTENDED)
        assertEquals(IrProfile.CUSTOM_ID, seeded.id)
        assertEquals(IrProfile.SYINIX_LEGACY.codes.size, seeded.codes.size)
        assertEquals(0x45, seeded.commandFor(RemoteButton.POWER))

        // An address that matches nothing starts empty except the proven button.
        val fresh = CustomIrProfile.seed(RemoteButton.VOLUME_UP, 0x2A8D, 0x0A, NecFormat.EXTENDED)
        assertEquals(1, fresh.codes.size)
        assertEquals(0x0A, fresh.commandFor(RemoteButton.VOLUME_UP))
    }

    @Test
    fun `decode refuses garbage`() {
        assertNull(CustomIrProfile.decode(""))
        assertNull(CustomIrProfile.decode("v2|EXTENDED|00FF|POWER=45")) // unknown header
        assertNull(CustomIrProfile.decode("v1|NOTAFORMAT|00FF|POWER=45"))
        assertNull(CustomIrProfile.decode("v1|EXTENDED|ZZZZ|POWER=45"))
        assertNull(CustomIrProfile.decode("v1|EXTENDED|00FF|NOTABUTTON=45"))
        assertNull(CustomIrProfile.decode("v1|EXTENDED|00FF|POWER=1FF")) // > 1 byte
        assertNull(CustomIrProfile.decode("nonsense"))
    }

    @Test
    fun `encoded payload is stable regardless of insertion order`() {
        val a = IrProfile.SYINIX_LEGACY.copy(
            id = IrProfile.CUSTOM_ID,
            codes = mapOf(RemoteButton.POWER to 0x45, RemoteButton.MENU to 0x48),
        )
        val b = IrProfile.SYINIX_LEGACY.copy(
            id = IrProfile.CUSTOM_ID,
            codes = mapOf(RemoteButton.MENU to 0x48, RemoteButton.POWER to 0x45),
        )
        assertEquals(CustomIrProfile.encode(a), CustomIrProfile.encode(b))
    }

    @Test
    fun `custom profile with no codes reports everything missing`() {
        val empty = IrProfile(CUSTOM_NAME, "x", "", NecFormat.EXTENDED, 0x00FF, emptyMap())
        assertTrue(empty.missing(RemoteButton.POWER))
        assertTrue(empty.commandFor(RemoteButton.POWER) == null)
    }

    private companion object {
        const val CUSTOM_NAME = "CUSTOM"
    }
}
