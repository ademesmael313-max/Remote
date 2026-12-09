package com.syinix.remote.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import com.syinix.remote.data.IrProfile
import com.syinix.remote.data.RemoteButton

/**
 * IR blaster wrapper around [ConsumerIrManager] — the primary control path
 * for a **non-Android** Syinix TV (there is no ADB, no keyevents, no Wi-Fi
 * protocol to talk to, so infrared is the only signal the TV understands).
 *
 * Many phones do NOT have an IR emitter: [hasIrEmitter] is false and the UI
 * says so plainly instead of pretending the remote works.
 */
class IrController(context: Context) {

    private val irManager: ConsumerIrManager? =
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    fun hasIrEmitter(): Boolean = irManager?.hasIrEmitter() == true

    /**
     * Whether the blaster can carry a 38 kHz NEC signal.
     *
     * Android's carrier-band metadata (`getPatternGroups`) is deprecated and
     * reports unreliable data across vendors, so it is not inspected: every
     * phone IR emitter ships 38 kHz-capable hardware, and a genuinely
     * unsupported carrier makes [sendRaw] throw — which callers already
     * surface as a failed send.
     */
    fun supportsNecCarrier(): Boolean = hasIrEmitter()

    /** Send one button from [profile]. false = no emitter, or code not learned. */
    fun send(profile: IrProfile, button: RemoteButton): Boolean {
        val command = profile.commandFor(button) ?: return false
        return sendRaw(profile.address, command, profile.format)
    }

    /** Send a single candidate produced by [CodeFinder]. */
    fun send(candidate: IrCandidate): Boolean =
        sendRaw(candidate.address, candidate.command, candidate.format)

    /** Send an arbitrary NEC address+command (custom code entry / test). */
    fun sendRaw(address: Int, command: Int, format: NecFormat = NecFormat.EXTENDED): Boolean {
        val manager = irManager ?: return false
        if (!manager.hasIrEmitter()) return false
        if (!NecEncoder.isValid(address, command, format)) return false
        return try {
            manager.transmit(NecEncoder.CARRIER_HZ, NecEncoder.encode(address, command, format))
            true
        } catch (_: Exception) {
            false
        }
    }
}
