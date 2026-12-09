package com.syinix.remote.ir

import com.syinix.remote.data.IrProfile
import com.syinix.remote.data.RemoteButton

/** One IR code to try on the TV. */
data class IrCandidate(val format: NecFormat, val address: Int, val command: Int) {
    fun label(): String = "${NecEncoder.formatAddress(address, format)}:${NecEncoder.hex(command, 2)}"
}

/**
 * Generates the ordered list of IR codes the in-app **Code finder** tries.
 *
 * How a real universal remote finds an unknown TV: it walks a list of stored
 * codes, sends *Power* (or *Volume +*) for each one, and the user stops the
 * walk the moment the TV reacts. That is exactly what this does — no guessing,
 * the TV itself tells us which code is right.
 *
 * Ordering matters: all command candidates for one address are tried before
 * moving to the next address, so a hit usually reveals the address early and
 * then every other button only needs a short command sweep at that address.
 *
 * Pure JVM logic — unit-tested in CodeFinderTest.
 */
object CodeFinder {

    /** Buttons worth using to *find* the address (they give visible feedback). */
    val DETECT_BUTTONS: List<RemoteButton> = listOf(
        RemoteButton.POWER,       // screen goes off / on — unambiguous
        RemoteButton.VOLUME_UP,   // volume bar appears — TV stays usable
        RemoteButton.MENU,        // menu overlay appears
    )

    /** Buttons worth auto-learning once the address is known. */
    val LEARN_BUTTONS: List<RemoteButton> = listOf(
        RemoteButton.POWER,
        RemoteButton.VOLUME_UP,
        RemoteButton.VOLUME_DOWN,
        RemoteButton.VOLUME_MUTE,
        RemoteButton.CHANNEL_UP,
        RemoteButton.CHANNEL_DOWN,
        RemoteButton.MENU,
        RemoteButton.SOURCE,
        RemoteButton.DPAD_UP,
        RemoteButton.DPAD_DOWN,
        RemoteButton.DPAD_LEFT,
        RemoteButton.DPAD_RIGHT,
        RemoteButton.DPAD_CENTER,
        RemoteButton.HOME,
        RemoteButton.BACK,
        RemoteButton.MEDIA_PLAY_PAUSE,
        RemoteButton.NUM_0,
        RemoteButton.NUM_1,
    )

    /**
     * NEC addresses published for the TV boards Syinix sets are built on
     * (TCL / Hisense / MTK / Novatek families). Tried before the exhaustive
     * sweep, so a match is normally found in the first dozen sends.
     */
    val KNOWN_TV_ADDRESSES: IntArray = intArrayOf(
        0x00FF, 0x007F, 0xFF00, 0x45EA, 0xEA45, 0x16D0, 0xD016, 0x20DF, 0xDF20,
        0xAD22, 0xE619, 0x19E6, 0x08FC, 0xC33C, 0x3030, 0x1C3E, 0x7F00, 0x821E,
        // Syinix OEM remotes are also seen carrying these generic board IDs:
        0x8B74, 0xA135, 0xB04F, 0xC21B, 0xD728, 0xF00F, 0x04FB, 0x2A8D, 0x5C9E,
        0x6B94, 0x9A7E, 0x3C6F, 0x4B2E, 0x77E8, 0xE877, 0x0A24, 0x240A, 0x524D,
    )

    /**
     * Command bytes per function, taken from the built-in presets first
     * (evidence-based) then topped up with the common TV values, ordered by
     * likelihood.
     */
    private val EXTRA_COMMANDS: Map<RemoteButton, IntArray> = mapOf(
        RemoteButton.POWER to intArrayOf(0x02, 0x07, 0x0F, 0x1D, 0x45, 0x62, 0x71, 0x77, 0x7F, 0x2F, 0x5D, 0x92, 0xA1, 0xB0, 0x14, 0x0B),
        RemoteButton.VOLUME_UP to intArrayOf(0x09, 0x0A, 0x0E, 0x10, 0x1E, 0x21, 0x31, 0x46, 0x0C, 0x40, 0x08),
        RemoteButton.VOLUME_DOWN to intArrayOf(0x0A, 0x0B, 0x0F, 0x11, 0x1F, 0x22, 0x32, 0x47, 0x0D, 0x41, 0x09),
        RemoteButton.VOLUME_MUTE to intArrayOf(0x0A, 0x0B, 0x0C, 0x0D, 0x12, 0x23, 0x33, 0x48, 0x42),
        RemoteButton.CHANNEL_UP to intArrayOf(0x08, 0x09, 0x10, 0x1C, 0x24, 0x2C, 0x30, 0x4B, 0x1F),
        RemoteButton.CHANNEL_DOWN to intArrayOf(0x09, 0x0A, 0x11, 0x1D, 0x25, 0x2D, 0x31, 0x4C, 0x20),
        RemoteButton.MENU to intArrayOf(0x07, 0x0B, 0x0D, 0x1B, 0x21, 0x48, 0x5B, 0x7E, 0x4C),
        RemoteButton.SOURCE to intArrayOf(0x01, 0x0B, 0x1A, 0x23, 0x46, 0x49, 0x5A, 0x7F, 0x84),
        RemoteButton.HOME to intArrayOf(0x0B, 0x1A, 0x24, 0x40, 0x4B, 0x5B, 0x7C),
        RemoteButton.BACK to intArrayOf(0x0A, 0x1A, 0x2B, 0x44, 0x4A, 0x58, 0x7D),
        RemoteButton.DPAD_UP to intArrayOf(0x06, 0x15, 0x1B, 0x22, 0x41, 0x50, 0x61),
        RemoteButton.DPAD_DOWN to intArrayOf(0x07, 0x16, 0x1C, 0x23, 0x42, 0x51, 0x62),
        RemoteButton.DPAD_LEFT to intArrayOf(0x02, 0x17, 0x1D, 0x24, 0x43, 0x52, 0x63),
        RemoteButton.DPAD_RIGHT to intArrayOf(0x03, 0x18, 0x1E, 0x25, 0x44, 0x53, 0x64),
        RemoteButton.DPAD_CENTER to intArrayOf(0x05, 0x07, 0x19, 0x1F, 0x26, 0x45, 0x54, 0x65),
        RemoteButton.MEDIA_PLAY_PAUSE to intArrayOf(0x0C, 0x13, 0x21, 0x40, 0x4D, 0x53, 0x60),
        RemoteButton.NUM_0 to intArrayOf(0x0D, 0x16, 0x20, 0x47, 0x60, 0x00),
        RemoteButton.NUM_1 to intArrayOf(0x06, 0x13, 0x21, 0x48, 0x61, 0x01),
    )

    /** Command candidates for [button]: preset values first, then extras. */
    fun commandCandidates(button: RemoteButton): List<Int> {
        val fromPresets = IrProfile.BUILT_IN.mapNotNull { it.commandFor(button) }
        val extras = EXTRA_COMMANDS[button]?.toList() ?: emptyList()
        return (fromPresets + extras).distinct().filter { it in 0..0xFF }
    }

    /** Full 0..255 sweep — last resort for a button that refuses to be found. */
    fun exhaustiveCommands(): List<Int> = (0..255).toList()

    /**
     * Candidates to try while the address is still unknown: the curated TV
     * addresses first, then every 8-bit standard-NEC address (0x00..0xFF),
     * which also covers classic-NEC Syinix mainboards.
     */
    fun addressHuntCandidates(button: RemoteButton, exhaustive: Boolean = false): List<IrCandidate> {
        val commands = commandCandidates(button)
        val out = ArrayList<IrCandidate>(KNOWN_TV_ADDRESSES.size * commands.size)
        for (address in KNOWN_TV_ADDRESSES) {
            for (command in commands) {
                out += IrCandidate(NecFormat.EXTENDED, address, command)
            }
        }
        if (exhaustive) {
            for (address in 0x00..0xFF) {
                for (command in commands) {
                    out += IrCandidate(NecFormat.STANDARD, address, command)
                }
            }
        }
        return out
    }

    /**
     * Candidates for one button once the address is known — a short command
     * sweep, or all 256 commands when [exhaustive].
     */
    fun buttonCandidates(
        button: RemoteButton,
        address: Int,
        format: NecFormat,
        exhaustive: Boolean = false,
    ): List<IrCandidate> {
        val commands = if (exhaustive) exhaustiveCommands() else commandCandidates(button)
        return commands.map { IrCandidate(format, address, it) }
    }

    /**
     * A running search: [current] is what the app just transmitted, [advance]
     * steps to the next candidate. Immutable-ish state machine so the UI can
     * show progress and the logic stays testable.
     */
    class Session(
        val button: RemoteButton,
        val candidates: List<IrCandidate>,
        val atKnownAddress: Boolean,
    ) {
        val total: Int = candidates.size
        var index: Int = 0
            private set

        val current: IrCandidate? get() = candidates.getOrNull(index)
        val isExhausted: Boolean get() = index >= total
        val percent: Int get() = if (total == 0) 100 else ((index + 1) * 100) / total

        /** Move to the next candidate, or null when the list is used up. */
        fun advance(): IrCandidate? {
            if (index >= total) return null
            index++
            return candidates.getOrNull(index)
        }
    }

    /** Start hunting the address using [button] as the observable reaction. */
    fun startAddressHunt(button: RemoteButton, exhaustive: Boolean = false): Session =
        Session(button, addressHuntCandidates(button, exhaustive), atKnownAddress = false)

    /** Start a single-button sweep at an address that is already known. */
    fun startButtonLearn(
        button: RemoteButton,
        address: Int,
        format: NecFormat,
        exhaustive: Boolean = false,
    ): Session = Session(button, buttonCandidates(button, address, format, exhaustive), atKnownAddress = true)
}
