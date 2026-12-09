package com.syinix.remote

import com.syinix.remote.data.RemoteButton
import com.syinix.remote.ir.CodeFinder
import com.syinix.remote.ir.NecFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CodeFinderTest {

    @Test
    fun `power candidates are deduplicated and in range`() {
        val commands = CodeFinder.commandCandidates(RemoteButton.POWER)
        assertTrue(commands.isNotEmpty())
        assertEquals(commands.size, commands.distinct().size)
        commands.forEach { assertTrue(it in 0..0xFF) }
    }

    @Test
    fun `address hunt keeps one address's commands together`() {
        val candidates = CodeFinder.addressHuntCandidates(RemoteButton.POWER)
        assertTrue(candidates.size > 100)
        // First block must all share the first known address.
        val firstAddress = candidates.first().address
        val commands = CodeFinder.commandCandidates(RemoteButton.POWER)
        assertEquals(
            "candidate 0..n should be the same address, sweeping commands",
            firstAddress,
            candidates[commands.size - 1].address,
        )
        assertTrue(candidates[commands.size].address != firstAddress)
    }

    @Test
    fun `exhaustive hunt adds classic 8-bit NEC addresses`() {
        val quick = CodeFinder.addressHuntCandidates(RemoteButton.POWER, exhaustive = false)
        val full = CodeFinder.addressHuntCandidates(RemoteButton.POWER, exhaustive = true)
        assertTrue(full.size > quick.size)
        assertFalse(quick.any { it.format == NecFormat.STANDARD })
        assertTrue(full.any { it.format == NecFormat.STANDARD })
        assertTrue(full.count { it.format == NecFormat.STANDARD } >= 256)
    }

    @Test
    fun `button learn sweeps only the known address`() {
        val candidates = CodeFinder.buttonCandidates(RemoteButton.VOLUME_UP, 0x45EA, NecFormat.EXTENDED)
        assertTrue(candidates.isNotEmpty())
        candidates.forEach { assertEquals(0x45EA, it.address) }

        val exhaustive = CodeFinder.buttonCandidates(RemoteButton.VOLUME_UP, 0x45EA, NecFormat.EXTENDED, exhaustive = true)
        assertEquals(256, exhaustive.size)
    }

    @Test
    fun `session walks the list once and reports exhaustion`() {
        val session = CodeFinder.startButtonLearn(RemoteButton.POWER, 0x00FF, NecFormat.EXTENDED)
        assertEquals(0, session.index)
        assertEquals(0x00FF, session.current?.address)
        assertTrue(session.percent in 1..100)

        var steps = 0
        while (session.advance() != null) steps++
        assertTrue(session.isExhausted)
        assertEquals(session.total - 1, steps)
        session.advance() // must stay null, not throw
        assertTrue(session.isExhausted)
    }

    @Test
    fun `candidate labels are printable hex`() {
        assertEquals("45EA:02", com.syinix.remote.ir.IrCandidate(NecFormat.EXTENDED, 0x45EA, 0x02).label())
        assertEquals("20:62", com.syinix.remote.ir.IrCandidate(NecFormat.STANDARD, 0x20, 0x62).label())
    }
}
