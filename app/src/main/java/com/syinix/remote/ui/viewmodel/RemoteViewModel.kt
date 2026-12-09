package com.syinix.remote.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.syinix.remote.data.IrProfile
import com.syinix.remote.data.PreferencesRepository
import com.syinix.remote.data.RemoteButton
import com.syinix.remote.ir.IrController
import com.syinix.remote.ir.NecEncoder
import com.syinix.remote.network.AdbController
import com.syinix.remote.network.AdbState
import com.syinix.remote.network.DiscoveredDevice
import com.syinix.remote.network.NetworkScanner
import com.syinix.remote.network.WakeOnLan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ControlMode { WIFI_ADB, IR }

data class UiMessage(val text: String, val isError: Boolean = false)

/**
 * Single source of truth for the remote: connection state, mode,
 * discovered TVs, and every button press (routed to ADB or IR).
 */
class RemoteViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesRepository(application)
    val adb = AdbController(application)
    private val ir = IrController(application)

    val adbState: StateFlow<AdbState> = adb.state
    val adbError: StateFlow<String?> = adb.lastError

    val savedIp: StateFlow<String> = prefs.tvIp.stateIn(viewModelScope, SharingStarted.Eagerly, "")
    val savedMac: StateFlow<String> = prefs.tvMac.stateIn(viewModelScope, SharingStarted.Eagerly, "")
    val savedProfileName: StateFlow<String> =
        prefs.irProfile.stateIn(viewModelScope, SharingStarted.Eagerly, IrProfile.SYINIX_TCL.name)
    val savedModeName: StateFlow<String> =
        prefs.mode.stateIn(viewModelScope, SharingStarted.Eagerly, "WIFI_ADB")

    private val _mode = MutableStateFlow(ControlMode.WIFI_ADB)
    val mode: StateFlow<ControlMode> = _mode.asStateFlow()

    private val _profile = MutableStateFlow(IrProfile.SYINIX_TCL)
    val profile: StateFlow<IrProfile> = _profile.asStateFlow()

    private val _hasIr = MutableStateFlow(false)
    val hasIr: StateFlow<Boolean> = _hasIr.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val _devices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val devices: StateFlow<List<DiscoveredDevice>> = _devices.asStateFlow()

    private val _message = MutableStateFlow<UiMessage?>(null)
    val message: StateFlow<UiMessage?> = _message.asStateFlow()

    private val _showNumbers = MutableStateFlow(false)
    val showNumbers: StateFlow<Boolean> = _showNumbers.asStateFlow()

    init {
        _hasIr.value = ir.hasIrEmitter()
        viewModelScope.launch {
            _mode.value = if (prefs.mode.first() == "IR") ControlMode.IR else ControlMode.WIFI_ADB
            _profile.value = IrProfile.fromName(prefs.irProfile.first())
        }
    }

    fun setMode(mode: ControlMode) {
        _mode.value = mode
        viewModelScope.launch { prefs.saveMode(mode.name) }
    }

    fun setProfile(profile: IrProfile) {
        _profile.value = profile
        viewModelScope.launch { prefs.saveIrProfile(profile.name) }
    }

    fun toggleNumbers() { _showNumbers.value = !_showNumbers.value }

    fun clearMessage() { _message.value = null }

    // ---------- Wi-Fi (ADB) ----------

    fun connect(ip: String) {
        val clean = ip.trim()
        if (clean.isBlank()) {
            _message.value = UiMessage("Enter your TV's IP address first.", isError = true)
            return
        }
        viewModelScope.launch {
            _message.value = UiMessage("Connecting to $clean… (approve on the TV if asked)")
            val ok = adb.connect(clean)
            if (ok) {
                prefs.saveTvIp(clean)
                // Nice confirmation that we really reached the TV (and which one).
                val model = adb.readModel()
                _message.value = UiMessage(
                    if (model.isNullOrBlank()) "Connected to $clean ✅"
                    else "Connected to $clean ✅  TV: $model",
                )
            } else {
                _message.value = UiMessage(adb.lastError.value ?: "Could not connect.", isError = true)
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            adb.disconnect()
            _message.value = UiMessage("Disconnected.")
        }
    }

    fun scan() {
        viewModelScope.launch {
            val context = getApplication<android.app.Application>()
            if (!NetworkScanner.isOnLocalNetwork(context)) {
                _message.value = UiMessage("Connect the phone to your home Wi-Fi first (scan needs the LAN).", isError = true)
                return@launch
            }
            _scanning.value = true
            _devices.value = emptyList()
            val found = NetworkScanner.scanSubnet(context)
            _devices.value = found
            _scanning.value = false
            _message.value = if (found.isEmpty()) {
                UiMessage("No TV found. USB debugging must be ON on the TV — or enter its IP manually.", isError = true)
            } else {
                UiMessage("Found ${found.size} device(s) with ADB open.")
            }
        }
    }

    fun probe(ip: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(NetworkScanner.probe(ip.trim()))
        }
    }

    // ---------- Button presses ----------

    fun press(button: RemoteButton) {
        viewModelScope.launch {
            val ok = when (_mode.value) {
                ControlMode.WIFI_ADB -> {
                    if (!adb.isConnected) {
                        _message.value = UiMessage("Not connected — go to Connect tab first.", isError = true)
                        false
                    } else adb.sendButton(button)
                }
                ControlMode.IR -> {
                    val sent = ir.send(_profile.value, button)
                    if (!sent) {
                        _message.value = UiMessage(
                            if (!_hasIr.value) "This phone has no IR blaster — use Wi-Fi mode."
                            else "No IR code for ${button.label} in this profile.",
                            isError = true,
                        )
                    }
                    sent
                }
            }
            if (!ok && _mode.value == ControlMode.WIFI_ADB && adb.isConnected) {
                _message.value = UiMessage("Command failed: ${adb.lastError.value ?: "unknown error"}", isError = true)
            }
        }
    }

    fun sendText(text: String) {
        viewModelScope.launch {
            val ok = adb.sendText(text)
            _message.value = if (ok) UiMessage("Sent to TV: \"$text\"")
            else UiMessage("Could not send text (connect via Wi-Fi first).", isError = true)
        }
    }

    fun voiceSearch(query: String) {
        // Voice query becomes a YouTube/TV search via VIEW intent.
        viewModelScope.launch {
            val encoded = java.net.URLEncoder.encode(query, "UTF-8")
            val ok = adb.openUrl("https://www.youtube.com/results?search_query=$encoded")
            _message.value = if (ok) UiMessage("Searching TV for \"$query\"")
            else UiMessage("Voice search needs Wi-Fi connection.", isError = true)
        }
    }

    // ---------- IR test ----------

    fun testIrButton(button: RemoteButton = RemoteButton.POWER) {
        val sent = ir.send(_profile.value, button)
        _message.value = if (sent) {
            UiMessage("IR sent (${_profile.value.displayName}) — did the TV react?")
        } else {
            UiMessage(
                if (!_hasIr.value) "No IR blaster on this phone. Use Wi-Fi mode instead."
                else "IR send failed.",
                isError = true,
            )
        }
    }

    fun testCustomCode(text: String) {
        val parsed = NecEncoder.parseCustomCode(text)
        if (parsed == null) {
            _message.value = UiMessage("Invalid code. Use format 45EA:02", isError = true)
            return
        }
        val sent = ir.sendRaw(parsed.first, parsed.second)
        _message.value = if (sent) UiMessage("Custom IR code sent.")
        else UiMessage("IR send failed (no blaster?).", isError = true)
    }

    // ---------- Wake on LAN ----------

    fun wakeOnLan(mac: String) {
        viewModelScope.launch {
            prefs.saveTvMac(mac)
            val ok = WakeOnLan.wake(mac)
            _message.value = if (ok) UiMessage("Wake packet sent — TV should turn on.")
            else UiMessage("Invalid MAC address. Use format AA:BB:CC:DD:EE:FF", isError = true)
        }
    }

    fun saveMac(mac: String) {
        viewModelScope.launch { prefs.saveTvMac(mac) }
    }
}
