package com.syinix.remote.data

/**
 * NEC IR code profiles for Syinix TVs.
 *
 * Syinix TVs are built on TCL / MTK / Hisense reference platforms, so the
 * universal-remote codes **013** (TCL/Hisense family) and **912** (Syinix
 * legacy) cover most models. Each profile = 16-bit NEC address + 8-bit
 * command per button. The [com.syinix.remote.ir.NecEncoder] turns these
 * into the pulse pattern sent by `ConsumerIrManager`.
 *
 * If your exact model uses different codes, edit the command bytes here
 * (or try the Custom Code field in the app) — the structure stays the same.
 *
 * Sources: public universal-remote databases (TCL 45EA, Hisense 16D0,
 * generic NEC 00FF used by Syinix RC-201BV remotes).
 */
enum class IrProfile(
    val displayName: String,
    val address: Int, // 16-bit NEC address
    val codes: Map<RemoteButton, Int>, // button -> 8-bit command
) {
    SYINIX_TCL(
        displayName = "Syinix / TCL (45EA) — code 013",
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
    ),

    SYINIX_LEGACY(
        displayName = "Syinix Legacy (00FF) — code 912 / RC-201BV",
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
    ),

    HISENSE(
        displayName = "Hisense (16D0) — alternate",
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
    );

    fun commandFor(button: RemoteButton): Int? = codes[button]

    companion object {
        fun fromName(name: String?): IrProfile =
            entries.firstOrNull { it.name == name } ?: SYINIX_TCL
    }
}
