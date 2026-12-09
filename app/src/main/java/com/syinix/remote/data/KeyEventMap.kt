package com.syinix.remote.data

import android.view.KeyEvent

/**
 * Every button on the Syinix remote, mapped to the Android [KeyEvent]
 * keycode that ADB (`input keyevent <code>`) understands on the TV.
 *
 * These are the standard Android TV keycodes — they work on Syinix
 * Android TVs (AOSP / Android TV based firmware).
 */
enum class RemoteButton(val label: String, val adbKeyCode: Int) {
    POWER("Power", KeyEvent.KEYCODE_POWER),
    HOME("Home", KeyEvent.KEYCODE_HOME),
    BACK("Back", KeyEvent.KEYCODE_BACK),
    MENU("Menu", KeyEvent.KEYCODE_MENU),
    SETTINGS("Settings", KeyEvent.KEYCODE_SETTINGS),
    SEARCH("Search", KeyEvent.KEYCODE_SEARCH),
    SOURCE("Source", KeyEvent.KEYCODE_TV_INPUT),
    // KEYCODE_EXIT is a hidden system constant; Android TV uses ESCAPE (111)
    // for "exit / leave fullscreen", which is publicly available.
    EXIT("Exit", KeyEvent.KEYCODE_ESCAPE),
    GUIDE("Guide", KeyEvent.KEYCODE_GUIDE),
    INFO("Info", KeyEvent.KEYCODE_INFO),

    DPAD_UP("Up", KeyEvent.KEYCODE_DPAD_UP),
    DPAD_DOWN("Down", KeyEvent.KEYCODE_DPAD_DOWN),
    DPAD_LEFT("Left", KeyEvent.KEYCODE_DPAD_LEFT),
    DPAD_RIGHT("Right", KeyEvent.KEYCODE_DPAD_RIGHT),
    DPAD_CENTER("OK", KeyEvent.KEYCODE_DPAD_CENTER),
    ENTER("Enter", KeyEvent.KEYCODE_ENTER),

    VOLUME_UP("Vol +", KeyEvent.KEYCODE_VOLUME_UP),
    VOLUME_DOWN("Vol −", KeyEvent.KEYCODE_VOLUME_DOWN),
    VOLUME_MUTE("Mute", KeyEvent.KEYCODE_VOLUME_MUTE),
    CHANNEL_UP("CH +", KeyEvent.KEYCODE_CHANNEL_UP),
    CHANNEL_DOWN("CH −", KeyEvent.KEYCODE_CHANNEL_DOWN),

    MEDIA_PLAY_PAUSE("Play/Pause", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE),
    MEDIA_STOP("Stop", KeyEvent.KEYCODE_MEDIA_STOP),
    MEDIA_NEXT("Next", KeyEvent.KEYCODE_MEDIA_NEXT),
    MEDIA_PREVIOUS("Prev", KeyEvent.KEYCODE_MEDIA_PREVIOUS),
    MEDIA_REWIND("Rewind", KeyEvent.KEYCODE_MEDIA_REWIND),
    MEDIA_FAST_FORWARD("Fast Fwd", KeyEvent.KEYCODE_MEDIA_FAST_FORWARD),
    MEDIA_RECORD("Record", KeyEvent.KEYCODE_MEDIA_RECORD),

    NUM_0("0", KeyEvent.KEYCODE_0),
    NUM_1("1", KeyEvent.KEYCODE_1),
    NUM_2("2", KeyEvent.KEYCODE_2),
    NUM_3("3", KeyEvent.KEYCODE_3),
    NUM_4("4", KeyEvent.KEYCODE_4),
    NUM_5("5", KeyEvent.KEYCODE_5),
    NUM_6("6", KeyEvent.KEYCODE_6),
    NUM_7("7", KeyEvent.KEYCODE_7),
    NUM_8("8", KeyEvent.KEYCODE_8),
    NUM_9("9", KeyEvent.KEYCODE_9),

    RED("Red", KeyEvent.KEYCODE_PROG_RED),
    GREEN("Green", KeyEvent.KEYCODE_PROG_GREEN),
    YELLOW("Yellow", KeyEvent.KEYCODE_PROG_YELLOW),
    BLUE("Blue", KeyEvent.KEYCODE_PROG_BLUE),

    // App shortcuts — handled specially in AdbController (package launch)
    YOUTUBE("YouTube", -1),
    NETFLIX("Netflix", -1),
    PLAY_STORE("Play Store", -1),
}

/** Packages launched by the shortcut buttons via ADB `monkey -p`. */
object AppPackages {
    const val YOUTUBE = "com.google.android.youtube.tv"
    const val YOUTUBE_ALT = "com.google.android.youtube"
    const val NETFLIX = "com.netflix.ninja"
    const val PLAY_STORE = "com.android.vending"
    const val SETTINGS = "com.android.tv.settings"
}
