package com.syinix.remote.data

import com.syinix.remote.ir.NecEncoder
import com.syinix.remote.ir.NecFormat

/**
 * Serialises a user-built [IrProfile] (produced by the code finder) into
 * DataStore and back.
 *
 * Hand-rolled format on purpose: `org.json` lives in android.jar, so a
 * JSON-based store could not be unit-tested on the JVM. The wire format is:
 *
 * ```
 * v1|<format>|<address-hex>|POWER=45,VOLUME_UP=0A,...
 * ```
 *
 * Pure JVM logic — round-trip tested in CustomIrProfileTest.
 */
object CustomIrProfile {

    private const val HEADER = "v1"
    private const val SEP = "|"
    private const val PAIR_SEP = "="
    private const val ITEM_SEP = ","

    /** Start a custom profile: known address, one confirmed button. */
    fun seed(button: RemoteButton, candidateAddress: Int, command: Int, format: NecFormat): IrProfile {
        // If the discovered address matches a published preset, reuse that
        // preset's whole command map — the rest of its buttons are usually
        // right too, and the finder only has to fill the gaps.
        val twin = IrProfile.BUILT_IN.firstOrNull {
            it.format == format && it.address == candidateAddress
        }
        val base = twin ?: IrProfile(
            id = IrProfile.CUSTOM_ID,
            displayName = "Custom (learned)",
            note = "Built by the code finder on your TV.",
            format = format,
            address = candidateAddress,
            codes = emptyMap(),
        )
        return base.copy(
            id = IrProfile.CUSTOM_ID,
            displayName = "Custom ${NecEncoder.formatAddress(candidateAddress, format)}:${NecEncoder.hex(command, 2)}",
            note = "Built by the code finder on your TV.",
            format = format,
            address = candidateAddress,
            codes = base.codes + (button to command),
        )
    }

    fun encode(profile: IrProfile): String {
        val items = profile.codes.entries
            .sortedBy { it.key.name }
            .joinToString(ITEM_SEP) { (button, command) ->
                "${button.name}$PAIR_SEP${NecEncoder.hex(command, 2)}"
            }
        return buildString {
            append(HEADER).append(SEP)
            append(profile.format.name).append(SEP)
            append(NecEncoder.hex(profile.address, if (profile.format == NecFormat.STANDARD) 2 else 4))
            append(SEP).append(items)
        }
    }

    fun decode(text: String): IrProfile? {
        val parts = text.split(SEP)
        if (parts.size != 4 || parts[0] != HEADER) return null
        val format = runCatching { NecFormat.valueOf(parts[1]) }.getOrNull() ?: return null
        val address = parts[2].toIntOrNull(16) ?: return null
        if (!NecEncoder.isValid(address, 0, format)) return null

        val codes = mutableMapOf<RemoteButton, Int>()
        if (parts[3].isNotBlank()) {
            for (item in parts[3].split(ITEM_SEP)) {
                val kv = item.split(PAIR_SEP)
                if (kv.size != 2) return null
                val button = RemoteButton.entries.firstOrNull { it.name == kv[0] } ?: return null
                val command = kv[1].toIntOrNull(16) ?: return null
                if (command !in 0..0xFF) return null
                codes[button] = command
            }
        }
        return IrProfile(
            id = IrProfile.CUSTOM_ID,
            displayName = "Custom ${NecEncoder.formatAddress(address, format)}",
            note = "Built by the code finder on your TV.",
            format = format,
            address = address,
            codes = codes,
        )
    }
}
