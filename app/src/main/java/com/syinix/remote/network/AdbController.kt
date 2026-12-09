package com.syinix.remote.network

import android.content.Context
import com.syinix.remote.data.AppPackages
import com.syinix.remote.data.RemoteButton
import dadb.AdbKeyPair
import dadb.Dadb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

enum class AdbState { DISCONNECTED, CONNECTING, WAITING_FOR_TV_APPROVAL, CONNECTED, ERROR }

/**
 * ADB-over-Wi-Fi controller for Syinix Android TVs.
 *
 * Uses [Dadb] (pure-Kotlin ADB client, no adb binary / no root): connects to
 * `<tv-ip>:5555`, performs the RSA AUTH + CNXN handshake, then runs
 * `input keyevent <code>` shell commands for every remote button — exactly
 * like typing `adb shell input keyevent 24` from a laptop.
 *
 * The RSA keypair lives in the app's private storage (`filesDir/adbkey`) so
 * the TV only asks "Allow USB debugging?" once. The key never leaves the
 * phone and is removed with the app.
 */
class AdbController(private val context: Context) {

    private var adb: Dadb? = null
    private var keyPair: AdbKeyPair? = null

    private val _state = MutableStateFlow(AdbState.DISCONNECTED)
    val state: StateFlow<AdbState> = _state.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    val isConnected: Boolean get() = adb != null && _state.value == AdbState.CONNECTED

    /**
     * Connect to a TV and verify the channel really works.
     * Dadb is lazy — the socket/handshake happens on the first shell call —
     * so [connect] runs an echo probe to force AUTH (and the TV's approval
     * dialog) to complete before reporting success. Call from a coroutine.
     */
    suspend fun connect(ip: String, port: Int = 5555): Boolean = withContext(Dispatchers.IO) {
        _state.value = AdbState.CONNECTING
        _lastError.value = null
        val host = ip.trim()
        if (!isLikelyIpv4(host)) {
            _state.value = AdbState.ERROR
            _lastError.value = "\"$host\" is not an IP address. Find it on the TV: " +
                "Settings → Network → your Wi-Fi → IP address."
            return@withContext false
        }
        try {
            val kp = loadOrCreateKeyPair()
            // 5s to reach the TV, 45s for the shell round-trip so the user has
            // time to walk to the TV and press OK on "Allow USB debugging?".
            val connection = Dadb.create(host, port, kp, connectTimeout = 5_000, socketTimeout = 45_000, keepAlive = true)
            _state.value = AdbState.WAITING_FOR_TV_APPROVAL
            val response = connection.shell("echo $PROBE_TOKEN")
            val output = response.allOutput
            if (!output.contains(PROBE_TOKEN)) {
                // Handshake succeeded but shell is blocked (rare: shell disabled).
                connection.close()
                _state.value = AdbState.ERROR
                _lastError.value = "Connected, but the TV rejected shell commands. " +
                    "Enable \"USB debugging\" (and \"Verify apps over USB\" OFF) in Developer options."
                return@withContext false
            }
            adb = connection
            _state.value = AdbState.CONNECTED
            true
        } catch (e: Exception) {
            try { adb?.close() } catch (_: Exception) {}
            adb = null
            _state.value = AdbState.ERROR
            _lastError.value = friendlyError(e)
            false
        }
    }

    /** Send one remote button. Returns true if the shell command ran. */
    suspend fun sendButton(button: RemoteButton): Boolean = withContext(Dispatchers.IO) {
        val connection = adb ?: return@withContext false
        try {
            when (button) {
                RemoteButton.YOUTUBE -> launchApp(connection, AppPackages.YOUTUBE, AppPackages.YOUTUBE_ALT)
                RemoteButton.NETFLIX -> launchApp(connection, AppPackages.NETFLIX)
                RemoteButton.PLAY_STORE -> launchApp(connection, AppPackages.PLAY_STORE)
                else -> {
                    if (button.adbKeyCode < 0) return@withContext false
                    // KEYCODE_POWER toggles: the TV accepts it as power toggle.
                    connection.shell("input keyevent ${button.adbKeyCode}")
                }
            }
            true
        } catch (e: Exception) {
            _lastError.value = friendlyError(e)
            false
        }
    }

    /** Type text on the TV (search boxes). Spaces become %s for `input text`. */
    suspend fun sendText(text: String): Boolean = withContext(Dispatchers.IO) {
        val connection = adb ?: return@withContext false
        if (text.isBlank()) return@withContext false
        try {
            val escaped = text
                .replace("\\", "")
                .replace("'", "")
                .replace("\"", "")
                .replace(";", "\\;")
                .replace("&", "\\&")
                .replace("|", "\\|")
                .replace("$", "\\$")
                .replace("`", "\\`")
                .replace("(", "\\(")
                .replace(")", "\\)")
                .replace("<", "\\<")
                .replace(">", "\\>")
                .replace("#", "\\#")
                .replace(" ", "%s")
            connection.shell("input text $escaped")
            true
        } catch (e: Exception) {
            _lastError.value = friendlyError(e)
            false
        }
    }

    /** Open a URL / search result on the TV via a VIEW intent. */
    suspend fun openUrl(url: String): Boolean = withContext(Dispatchers.IO) {
        val connection = adb ?: return@withContext false
        try {
            val safe = url.replace("\"", "")
            connection.shell("am start -a android.intent.action.VIEW -d \"$safe\"")
            true
        } catch (e: Exception) {
            _lastError.value = friendlyError(e)
            false
        }
    }

    /** Ask the TV for its model name — used to confirm we reached a Syinix. */
    suspend fun readModel(): String? = withContext(Dispatchers.IO) {
        val connection = adb ?: return@withContext null
        try {
            connection.shell("getprop ro.product.model").allOutput.trim().ifBlank { null }
        } catch (e: Exception) {
            _lastError.value = friendlyError(e)
            null
        }
    }

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        try { adb?.close() } catch (_: Exception) {}
        adb = null
        _state.value = AdbState.DISCONNECTED
    }

    private suspend fun launchApp(connection: Dadb, vararg packages: String) {
        // `monkey -p <pkg>` starts the app's LAUNCHER activity; try each
        // candidate (e.g. YouTube TV vs the mobile build side-loaded on TV).
        var lastError: Exception? = null
        for (pkg in packages) {
            try {
                val out = connection.shell("monkey -p $pkg -c android.intent.category.LAUNCHER 1").allOutput
                if (!out.contains("No activities found") && !out.contains("does not exist")) return
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw (lastError ?: IllegalStateException("$packages not installed on the TV"))
    }

    private fun friendlyError(e: Exception): String {
        val msg = e.message ?: e.javaClass.simpleName
        return when {
            msg.contains("timeout", true) || msg.contains("timed out", true) ->
                "Timed out. If a \"Allow USB debugging?\" dialog is still showing on the TV, " +
                    "tick \"Always allow from this computer\" and press Connect again."
            msg.contains("refused", true) ->
                "The TV refused the connection. Turn ON USB debugging " +
                    "(Settings → Device Preferences → About → tap Build 7× → Developer options)."
            msg.contains("unreachable", true) || msg.contains("EHOSTUNREACH", true) ||
                msg.contains("ENETUNREACH", true) ->
                "TV unreachable. Check the IP and that phone + TV are on the same Wi-Fi network."
            msg.contains("unauthorized", true) || msg.contains("auth", true) ->
                "Authorization failed — approve the USB-debugging prompt on the TV screen."
            else -> "Connection failed: $msg"
        }
    }

    private fun isLikelyIpv4(host: String): Boolean {
        val parts = host.split(".")
        if (parts.size != 4) return false
        return parts.all { it.isNotEmpty() && it.length <= 3 && it.all(Char::isDigit) && it.toInt() in 0..255 }
    }

    // ---- Persistent ADB keypair (app-private storage only) ----

    private fun loadOrCreateKeyPair(): AdbKeyPair {
        keyPair?.let { return it }
        val dir = File(context.filesDir, "adbkey").apply { mkdirs() }
        val privateFile = File(dir, "adbkey")
        val publicFile = File(dir, "adbkey.pub")
        if (!privateFile.exists()) {
            // dadb writes standard ~/.android-compatible PEM + ADB-format pub.
            AdbKeyPair.generate(privateFile, publicFile)
        }
        return AdbKeyPair.read(privateFile, publicFile).also { keyPair = it }
    }

    private companion object {
        const val PROBE_TOKEN = "SYINIX_REMOTE_OK"
    }
}
