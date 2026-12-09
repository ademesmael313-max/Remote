package com.syinix.remote

import com.syinix.remote.ir.NecEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NecEncoderTest {

    @Test
    fun `encode produces 67-entry NEC pattern`() {
        val pattern = NecEncoder.encode(0x45EA, 0x02)
        assertEquals(67, pattern.size)
        assertEquals(9000, pattern[0]) // header mark
        assertEquals(4500, pattern[1]) // header space
        assertEquals(560, pattern[66]) // final mark
    }

    @Test
    fun `encode uses correct bit spaces`() {
        // Address 0x00FF, command 0x45: first byte 0xFF = eight 1-bits
        val pattern = NecEncoder.encode(0x00FF, 0x45)
        // First 8 bits (address low byte) should all be ONE_SPACE
        for (bit in 0 until 8) {
            assertEquals(1690, pattern[2 + bit * 2 + 1])
        }
    }

    @Test
    fun `parseCustomCode accepts colon and plain formats`() {
        assertEquals(0x45EA to 0x02, NecEncoder.parseCustomCode("45EA:02"))
        assertEquals(0x45EA to 0x02, NecEncoder.parseCustomCode("45ea02"))
        assertEquals(0x00FF to 0x45, NecEncoder.parseCustomCode("00FF:45"))
    }

    @Test
    fun `parseCustomCode rejects invalid input`() {
        assertNull(NecEncoder.parseCustomCode("hello"))
        assertNull(NecEncoder.parseCustomCode("45EA"))
        assertNull(NecEncoder.parseCustomCode("ZZZZ:02"))
        assertNotNull(NecEncoder.parseCustomCode("16D0:62"))
    }
}
