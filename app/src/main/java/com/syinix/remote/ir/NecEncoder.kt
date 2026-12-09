package com.syinix.remote.ir

/**
 * Encodes a NEC IR frame into the pulse pattern expected by
 * `ConsumerIrManager.transmit(carrierFrequency, pattern)`.
 *
 * NEC frame (38 kHz carrier):
 *   9000µs mark, 4500µs space,
 *   32 bits LSB-first: address(8), ~address(8), command(8), ~command(8)
 *   each bit = 560µs mark + (560µs space for 0 | 1690µs space for 1),
 *   final 560µs mark.
 *
 * Pattern array alternates mark/space durations in microseconds.
 * Pure JVM logic — unit-tested in NecEncoderTest.
 */
object NecEncoder {

    const val CARRIER_HZ = 38000
    private const val HEADER_MARK = 9000
    private const val HEADER_SPACE = 4500
    private const val BIT_MARK = 560
    private const val ZERO_SPACE = 560
    private const val ONE_SPACE = 1690
    private const val FINAL_MARK = 560

    /**
     * @param address 16-bit NEC address (low byte sent first)
     * @param command 8-bit command byte
     */
    fun encode(address: Int, command: Int): IntArray {
        require(address in 0..0xFFFF) { "address must be 16-bit" }
        require(command in 0..0xFF) { "command must be 8-bit" }

        val bytes = intArrayOf(
            address and 0xFF,
            (address shr 8) and 0xFF,
            command and 0xFF,
            (command and 0xFF) xor 0xFF,
        )

        // 2 (header) + 32 bits * 2 + final mark = 67 entries
        val pattern = IntArray(2 + 32 * 2 + 1)
        var i = 0
        pattern[i++] = HEADER_MARK
        pattern[i++] = HEADER_SPACE
        for (byte in bytes) {
            for (bit in 0 until 8) {
                pattern[i++] = BIT_MARK
                val isOne = ((byte shr bit) and 1) == 1
                pattern[i++] = if (isOne) ONE_SPACE else ZERO_SPACE
            }
        }
        pattern[i] = FINAL_MARK
        return pattern
    }

    /** Parse a custom code typed by the user, format "45EA:02" or "45EA02". */
    fun parseCustomCode(text: String): Pair<Int, Int>? {
        val clean = text.trim().uppercase().replace(" ", "").replace("0X", "")
        val parts = when {
            clean.contains(":") -> clean.split(":")
            clean.contains("-") -> clean.split("-")
            clean.length == 6 -> listOf(clean.substring(0, 4), clean.substring(4, 6))
            else -> return null
        }
        if (parts.size != 2) return null
        val addr = parts[0].toIntOrNull(16) ?: return null
        val cmd = parts[1].toIntOrNull(16) ?: return null
        if (addr !in 0..0xFFFF || cmd !in 0..0xFF) return null
        return addr to cmd
    }
}
