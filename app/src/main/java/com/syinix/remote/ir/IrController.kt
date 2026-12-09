package com.syinix.remote.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import com.syinix.remote.data.IrProfile
import com.syinix.remote.data.RemoteButton

/**
 * IR blaster wrapper around [ConsumerIrManager].
 *
 * Most phones do NOT have an IR emitter — [hasIrEmitter] is false and the
 * UI tells the user to use Wi-Fi mode instead. Phones that do (Xiaomi
 * Redmi/Poco, Honor, older Samsung/Huawei…) can control Syinix TVs
 * directly, including Power ON from fully-off.
 */
class IrController(context: Context) {

    private val irManager: ConsumerIrManager? =
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    fun hasIrEmitter(): Boolean = irManager?.hasIrEmitter() == true

    /**
     * Send one button via the given profile.
     * @return true if transmitted, false if no emitter / no code for button.
     */
    fun send(profile: IrProfile, button: RemoteButton): Boolean {
        val manager = irManager ?: return false
        if (!manager.hasIrEmitter()) return false
        val command = profile.commandFor(button) ?: return false
        return sendRaw(profile.address, command)
    }

    /** Send an arbitrary NEC address+command (custom code / test). */
    fun sendRaw(address: Int, command: Int): Boolean {
        val manager = irManager ?: return false
        if (!manager.hasIrEmitter()) return false
        return try {
            manager.transmit(NecEncoder.CARRIER_HZ, NecEncoder.encode(address, command))
            true
        } catch (e: Exception) {
            false
        }
    }
}
