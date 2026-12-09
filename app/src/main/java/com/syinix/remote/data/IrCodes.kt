package com.syinix.remote.data

import com.syinix.remote.ir.NecFormat

/**
 * A named set of NEC IR codes that drives a Syinix TV through the phone's
 * IR blaster.
 *
 * Built-in presets come from public universal-remote code databases. Syinix
 * TVs are built on TCL / Hisense / MTK reference boards, and the widely
 * published Syinix universal-remote codes are **912** (legacy IR models),
 * **013** (TCL-compatible) and **0043** — those numbers are *index labels in
 * the remote's own database*, not NEC values, so they are mapped here to the
 * underlying NEC address families they correspond to.
 *
 * If none of the presets react to your TV, do NOT guess: use the
 * **Code finder** in the app ([com.syinix.remote.ir.CodeFinder]), which tests
 * real candidates one at a time until the TV responds, and saves the result
 * as a custom profile.
 */
data class IrProfile(
    val id: String,
    val displayName: String,
    val note: String,
    val format: NecFormat,
    val address: Int,
    val codes: Map<RemoteButton, Int>,
) {
    /** true when this profile can be edited by the code finder (user-built). */
    val isCustom: Boolean get() = id == CUSTOM_ID

    fun commandFor(button: RemoteButton): Int? = codes[button]

    fun withCommand(button: RemoteButton, command: Int): IrProfile =
        copy(codes = codes + (button to command))

    fun missing(button: RemoteButton): Boolean = commandFor(button) == null

    companion object {
        const val CUSTOM_ID = "CUSTOM"

        /**
         * Syinix legacy IR models — the code most often reported to work on
         * non-Android Syinix LED/LCD TVs (universal code 912).
         */
        val SYINIX_LEGACY = IrProfile(
            id = "SYINIX_LEGACY",
            displayName = "Syinix IR (code 912) — legacy",
            note = "Best first try for non-Android Syinix LED/LCD TVs (RC-201BV style remote).",
            format = NecFormat.EXTENDED,
            address = 0x00FF,
            codes = mapOf(
                RemoteButton.POWER to 0x45,
                RemoteButton.HOME to 0x40,
                RemoteButton.BACK to 0x44,
                RemoteButton.MENU to 0x48,
                RemoteButton.SETTINGS to 0x48,
                RemoteButton.SOURCE to 0x46,
                RemoteButton.DPAD_UP to 0x06,
                RemoteButton.DPAD_DOWN to 0x07,
                RemoteButton.DPAD_LEFT to 0x02,
                RemoteButton.DPAD_RIGHT to 0x03,
                RemoteButton.DPAD_CENTER to 0x05,
                RemoteButton.ENTER to 0x05,
                RemoteButton.VOLUME_UP to 0x0A,
                RemoteButton.VOLUME_DOWN to 0x0B,
                RemoteButton.VOLUME_MUTE to 0x0D,
                RemoteButton.CHANNEL_UP to 0x08,
                RemoteButton.CHANNEL_DOWN to 0x09,
                RemoteButton.MEDIA_PLAY_PAUSE to 0x0C,
                RemoteButton.MEDIA_STOP to 0x0E,
                RemoteButton.MEDIA_NEXT to 0x0F,
                RemoteButton.MEDIA_PREVIOUS to 0x10,
                RemoteButton.MEDIA_REWIND to 0x11,
                RemoteButton.MEDIA_FAST_FORWARD to 0x12,
                RemoteButton.NUM_0 to 0x16,
                RemoteButton.NUM_1 to 0x13,
                RemoteButton.NUM_2 to 0x14,
                RemoteButton.NUM_3 to 0x15,
                RemoteButton.NUM_4 to 0x17,
                RemoteButton.NUM_5 to 0x18,
                RemoteButton.NUM_6 to 0x19,
                RemoteButton.NUM_7 to 0x1A,
                RemoteButton.NUM_8 to 0x1B,
                RemoteButton.NUM_9 to 0x1C,
                RemoteButton.EXIT to 0x44,
                RemoteButton.INFO to 0x47,
                RemoteButton.GUIDE to 0x1D,
                RemoteButton.RED to 0x1E,
                RemoteButton.GREEN to 0x1F,
                RemoteButton.YELLOW to 0x20,
                RemoteButton.BLUE to 0x21,
            ),
        )

        /** TCL-family boards — universal code 013. Common on Syinix Android + newer LED. */
        val SYINIX_TCL = IrProfile(
            id = "SYINIX_TCL",
            displayName = "Syinix / TCL (code 013) — addr 45EA",
            note = "TCL-made boards. Try if 912 does not react.",
            format = NecFormat.EXTENDED,
            address = 0x45EA,
            codes = mapOf(
                RemoteButton.POWER to 0x02,
                RemoteButton.HOME to 0x0B,
                RemoteButton.BACK to 0x0A,
                RemoteButton.MENU to 0x0D,
                RemoteButton.SETTINGS to 0x0D,
                RemoteButton.SOURCE to 0x0E,
                RemoteButton.DPAD_UP to 0x03,
                RemoteButton.DPAD_DOWN to 0x04,
                RemoteButton.DPAD_LEFT to 0x05,
                RemoteButton.DPAD_RIGHT to 0x06,
                RemoteButton.DPAD_CENTER to 0x07,
                RemoteButton.ENTER to 0x07,
                RemoteButton.VOLUME_UP to 0x08,
                RemoteButton.VOLUME_DOWN to 0x09,
                RemoteButton.VOLUME_MUTE to 0x0C,
                RemoteButton.CHANNEL_UP to 0x10,
                RemoteButton.CHANNEL_DOWN to 0x11,
                RemoteButton.MEDIA_PLAY_PAUSE to 0x12,
                RemoteButton.MEDIA_STOP to 0x13,
                RemoteButton.MEDIA_NEXT to 0x14,
                RemoteButton.MEDIA_PREVIOUS to 0x15,
                RemoteButton.MEDIA_REWIND to 0x16,
                RemoteButton.MEDIA_FAST_FORWARD to 0x17,
                RemoteButton.NUM_0 to 0x20,
                RemoteButton.NUM_1 to 0x21,
                RemoteButton.NUM_2 to 0x22,
                RemoteButton.NUM_3 to 0x23,
                RemoteButton.NUM_4 to 0x24,
                RemoteButton.NUM_5 to 0x25,
                RemoteButton.NUM_6 to 0x26,
                RemoteButton.NUM_7 to 0x27,
                RemoteButton.NUM_8 to 0x28,
                RemoteButton.NUM_9 to 0x29,
                RemoteButton.EXIT to 0x0A,
                RemoteButton.INFO to 0x0F,
                RemoteButton.GUIDE to 0x1A,
                RemoteButton.RED to 0x2A,
                RemoteButton.GREEN to 0x2B,
                RemoteButton.YELLOW to 0x2C,
                RemoteButton.BLUE to 0x2D,
            ),
        )

        /** Hisense-family boards — alternate for several Syinix LCD models. */
        val HISENSE = IrProfile(
            id = "HISENSE",
            displayName = "Hisense board (addr 16D0) — alternate",
            note = "Try last. Some Syinix LCDs use a Hisense mainboard.",
            format = NecFormat.EXTENDED,
            address = 0x16D0,
            codes = mapOf(
                RemoteButton.POWER to 0x62,
                RemoteButton.HOME to 0x7C,
                RemoteButton.BACK to 0x7D,
                RemoteButton.MENU to 0x7E,
                RemoteButton.SETTINGS to 0x7E,
                RemoteButton.SOURCE to 0x7F,
                RemoteButton.DPAD_UP to 0x50,
                RemoteButton.DPAD_DOWN to 0x51,
                RemoteButton.DPAD_LEFT to 0x52,
                RemoteButton.DPAD_RIGHT to 0x53,
                RemoteButton.DPAD_CENTER to 0x54,
                RemoteButton.ENTER to 0x54,
                RemoteButton.VOLUME_UP to 0x40,
                RemoteButton.VOLUME_DOWN to 0x41,
                RemoteButton.VOLUME_MUTE to 0x42,
                RemoteButton.CHANNEL_UP to 0x30,
                RemoteButton.CHANNEL_DOWN to 0x31,
                RemoteButton.MEDIA_PLAY_PAUSE to 0x60,
                RemoteButton.MEDIA_STOP to 0x61,
                RemoteButton.MEDIA_NEXT to 0x63,
                RemoteButton.MEDIA_PREVIOUS to 0x64,
                RemoteButton.NUM_0 to 0x00,
                RemoteButton.NUM_1 to 0x01,
                RemoteButton.NUM_2 to 0x02,
                RemoteButton.NUM_3 to 0x03,
                RemoteButton.NUM_4 to 0x04,
                RemoteButton.NUM_5 to 0x05,
                RemoteButton.NUM_6 to 0x06,
                RemoteButton.NUM_7 to 0x07,
                RemoteButton.NUM_8 to 0x08,
                RemoteButton.NUM_9 to 0x09,
                RemoteButton.EXIT to 0x7D,
                RemoteButton.INFO to 0x70,
            ),
        )

        val BUILT_IN: List<IrProfile> = listOf(SYINIX_LEGACY, SYINIX_TCL, HISENSE)

        /** Profile shown before anything has been learned. */
        val DEFAULT: IrProfile = SYINIX_LEGACY

        fun fromId(id: String?): IrProfile? = BUILT_IN.firstOrNull { it.id == id }
    }
}
