package com.syinix.remote.ir

/**
 * How the address bytes are laid out inside an NEC frame.
 *
 * [EXTENDED] (a.k.a. NEC2 / "16-bit address"): two address bytes, no relation
 * between them — used by most modern TV boards (TCL `45EA`, Hisense `16D0`).
 *
 * [STANDARD] (classic NEC1): one address byte followed by its complement —
 * used by older / simpler TV mainboards, which is what many non-Android
 * Syinix LEDs and LCDs carry.
 */
enum class NecFormat { EXTENDED, STANDARD }

/**
 * Encodes an NEC IR frame into the pulse pattern expected by
 * `ConsumerIrManager.transmit(carrierFrequency, pattern)`.
 *
 * NEC frame (38 kHz carrier):
 *   9000µs mark, 4500µs space,
 *   32 bits LSB-first: addr(8/16), command(8), ~command(8)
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

    /** Address range allowed by the frame format. */
    fun maxAddress(format: NecFormat): Int = if (format == NecFormat.STANDARD) 0xFF else 0xFFFF

    fun isValid(address: Int, command: Int, format: NecFormat): Boolean =
        command in 0..0xFF && address in 0..maxAddress(format)

    /**
     * @param address [NecFormat.EXTENDED] = 16-bit address, [NecFormat.STANDARD] = 8-bit address
     * @param command 8-bit command byte
     */
    fun encode(
        address: Int,
        command: Int,
        format: NecFormat = NecFormat.EXTENDED,
    ): IntArray {
        require(isValid(address, command, format)) {
            "invalid NEC pair: address=$address command=$command format=$format"
        }
        val bytes = when (format) {
            NecFormat.EXTENDED -> intArrayOf(
                address and 0xFF,
                (address shr 8) and 0xFF,
                command,
                command xor 0xFF,
            )
            NecFormat.STANDARD -> intArrayOf(
                address and 0xFF,
                (address.inv()) and 0xFF,
                command,
                command xor 0xFF,
            )
        }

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

    /** Render as `45EA:02` (extended) or `FF:02` (standard) for display. */
    fun formatAddress(address: Int, format: NecFormat): String =
        if (format == NecFormat.STANDARD) hex(address, 2) else hex(address, 4)

    fun hex(value: Int, digits: Int): String {
        val raw = value.toString(16).uppercase()
        return if (raw.length >= digits) raw else raw.padStart(digits, '0')
    }

    /**
     * Parse a code typed by the user: `45EA:02`, `45EA-02`, `45EA02`.
     * Returns address + command; a 4-digit address means [NecFormat.EXTENDED],
     * a 2-digit address means [NecFormat.STANDARD].
     */
    fun parseCustomCode(text: String): Triple<Int, Int, NecFormat>? {
        val clean = text.trim().uppercase().replace(" ", "").replace("0X", "")
        val parts = when {
            clean.contains(":") -> clean.split(":")
            clean.contains("-") -> clean.split("-")
            // Bare 6 hex digits = 16-bit address + command. A bare 4 digits is
            // rejected on purpose: it cannot be told apart from a half-typed
            // address, and silently sending a wrong IR code is worse than
            // asking for the separator.
            clean.length == 6 -> listOf(clean.substring(0, 4), clean.substring(4, 6))
            else -> return null
        }
        if (parts.size != 2) return null
        val addr = parts[0].toIntOrNull(16) ?: return null
        val cmd = parts[1].toIntOrNull(16) ?: return null
        val format = if (parts[0].length == 2) NecFormat.STANDARD else NecFormat.EXTENDED
        if (!isValid(addr, cmd, format)) return null
        return Triple(addr, cmd, format)
    }
}
