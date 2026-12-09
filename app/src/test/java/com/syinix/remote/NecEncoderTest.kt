package com.syinix.remote

import com.syinix.remote.ir.NecEncoder
import com.syinix.remote.ir.NecFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
        // Address low byte 0xFF = eight 1-bits right after the header.
        val pattern = NecEncoder.encode(0x00FF, 0x45)
        for (bit in 0 until 8) {
            assertEquals(1690, pattern[2 + bit * 2 + 1])
        }
    }

    @Test
    fun `standard format sends address then its complement`() {
        // Standard NEC with address 0x20 must emit bytes 20 DF 62 9D.
        val pattern = NecEncoder.encode(0x20, 0x62, NecFormat.STANDARD)
        val bytes = (0 until 4).map { i ->
            var value = 0
            for (bit in 0 until 8) {
                val space = pattern[2 + (i * 8 + bit) * 2 + 1]
                if (space == 1690) value = value or (1 shl bit)
            }
            value
        }
        assertEquals(listOf(0x20, 0xDF, 0x62, 0x9D), bytes)
    }

    @Test
    fun `extended format sends the 16-bit address low byte first`() {
        val pattern = NecEncoder.encode(0x45EA, 0x02, NecFormat.EXTENDED)
        val bytes = (0 until 4).map { i ->
            var value = 0
            for (bit in 0 until 8) {
                if (pattern[2 + (i * 8 + bit) * 2 + 1] == 1690) value = value or (1 shl bit)
            }
            value
        }
        assertEquals(listOf(0xEA, 0x45, 0x02, 0xFD), bytes)
    }

    @Test
    fun `rejects out-of-range values`() {
        assertTrue(NecEncoder.isValid(0xFF, 0x02, NecFormat.EXTENDED))
        assertTrue(!NecEncoder.isValid(0x1FF, 0x02, NecFormat.STANDARD))
        assertTrue(!NecEncoder.isValid(0x00, 0x1FF, NecFormat.STANDARD))
    }

    @Test
    fun `parseCustomCode accepts colon dash and plain formats`() {
        assertEquals(Triple(0x45EA, 0x02, NecFormat.EXTENDED), NecEncoder.parseCustomCode("45EA:02"))
        assertEquals(Triple(0x45EA, 0x02, NecFormat.EXTENDED), NecEncoder.parseCustomCode("45ea02"))
        assertEquals(Triple(0x00FF, 0x45, NecFormat.EXTENDED), NecEncoder.parseCustomCode("00FF-45"))
        // Two-digit address means classic 8-bit NEC.
        assertEquals(Triple(0x20, 0x62, NecFormat.STANDARD), NecEncoder.parseCustomCode("20:62"))
    }

    @Test
    fun `parseCustomCode rejects invalid input`() {
        assertNull(NecEncoder.parseCustomCode("hello"))
        assertNull(NecEncoder.parseCustomCode("45EA"))
        assertNull(NecEncoder.parseCustomCode("2062")) // ambiguous bare 4 digits
        assertNull(NecEncoder.parseCustomCode("ZZZZ:02"))
        assertNotNull(NecEncoder.parseCustomCode("16D0:62"))
        assertNotNull(NecEncoder.parseCustomCode("20:62"))
    }
}
