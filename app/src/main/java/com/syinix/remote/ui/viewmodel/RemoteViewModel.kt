package com.syinix.remote.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.syinix.remote.data.CustomIrProfile
import com.syinix.remote.data.IrProfile
import com.syinix.remote.data.PreferencesRepository
import com.syinix.remote.data.RemoteButton
import com.syinix.remote.ir.CodeFinder
import com.syinix.remote.ir.IrCandidate
import com.syinix.remote.ir.IrController
import com.syinix.remote.ir.NecEncoder
import com.syinix.remote.ir.NecFormat
import com.syinix.remote.network.AdbController
import com.syinix.remote.network.AdbState
import com.syinix.remote.network.DiscoveredDevice
import com.syinix.remote.network.NetworkScanner
import com.syinix.remote.network.WakeOnLan
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** IR first: it is the only signal a non-Android Syinix TV can receive. */
enum class ControlMode { IR, WIFI_ADB }

data class UiMessage(val text: String, val isError: Boolean = false)

/** Snapshot of the code finder for the UI. */
data class FinderUi(
    val running: Boolean = false,
    val button: RemoteButton? = null,
    val atKnownAddress: Boolean = false,
    val step: Int = 0,
    val total: Int = 0,
    val current: IrCandidate? = null,
    val auto: Boolean = true,
    val exhausted: Boolean = false,
    val lastSendOk: Boolean? = null,
) {
    val percent: Int get() = if (total == 0) 0 else (step * 100) / total
}

/**
 * Owns connection state, the selected IR profile, the code finder, and every
 * button press.
 */
class RemoteViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesRepository(application)
    val adb = AdbController(application)
    private val ir = IrController(application)

    // ---------- IR ----------

    val adbState: StateFlow<AdbState> = adb.state
    val adbError: StateFlow<String?> = adb.lastError

    private val _hasIr = MutableStateFlow(false)
    val hasIr: StateFlow<Boolean> = _hasIr.asStateFlow()

    private val _supportsNec = MutableStateFlow(true)
    val supportsNec: StateFlow<Boolean> = _supportsNec.asStateFlow()

    private val _customProfile = MutableStateFlow<IrProfile?>(null)
    val customProfile: StateFlow<IrProfile?> = _customProfile.asStateFlow()

    private val _builtInId = MutableStateFlow(IrProfile.DEFAULT.id)
    private val _activeProfile = MutableStateFlow(IrProfile.DEFAULT)
    val activeProfile: StateFlow<IrProfile> = _activeProfile.asStateFlow()

    /** Built-ins plus the learned custom profile, if any. */
    val profiles: StateFlow<List<IrProfile>> = _customProfile
        .map { custom -> if (custom == null) IrProfile.BUILT_IN else IrProfile.BUILT_IN + custom }
        .stateIn(viewModelScope, SharingStarted.Eagerly, IrProfile.BUILT_IN)

    private val _mode = MutableStateFlow(ControlMode.IR)
    val mode: StateFlow<ControlMode> = _mode.asStateFlow()

    // ---------- Finder ----------

    private var finderSession: CodeFinder.Session? = null
    private var finderJob: Job? = null

    private val _finder = MutableStateFlow(FinderUi())
    val finder: StateFlow<FinderUi> = _finder.asStateFlow()

    private var finderAuto = true
    val autoAdvance: Boolean get() = finderAuto

    // ---------- misc UI ----------

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val _devices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val devices: StateFlow<List<DiscoveredDevice>> = _devices.asStateFlow()

    private val _message = MutableStateFlow<UiMessage?>(null)
    val message: StateFlow<UiMessage?> = _message.asStateFlow()

    private val _showNumbers = MutableStateFlow(false)
    val showNumbers: StateFlow<Boolean> = _showNumbers.asStateFlow()

    val savedIp: StateFlow<String> = prefs.tvIp.stateIn(viewModelScope, SharingStarted.Eagerly, "")
    val savedMac: StateFlow<String> = prefs.tvMac.stateIn(viewModelScope, SharingStarted.Eagerly, "")

    init {
        _hasIr.value = ir.hasIrEmitter()
        _supportsNec.value = ir.supportsNecCarrier()
        viewModelScope.launch {
            _mode.value = if (prefs.mode.first() == ControlMode.WIFI_ADB.name) ControlMode.WIFI_ADB else ControlMode.IR
            _builtInId.value = IrProfile.fromId(prefs.irProfile.first())?.id ?: IrProfile.DEFAULT.id
            val stored = prefs.customIrProfile.first()
            if (stored.isNotBlank()) {
                _customProfile.value = CustomIrProfile.decode(stored)
            }
            applyProfile(currentSelection())
        }
    }

    private fun currentSelection(): IrProfile {
        val custom = _customProfile.value
        // A learned profile always wins: it was proven on this exact TV.
        if (custom != null && _builtInId.value == IrProfile.CUSTOM_ID) return custom
        return IrProfile.fromId(_builtInId.value) ?: IrProfile.DEFAULT
    }

    private fun applyProfile(profile: IrProfile) {
        _activeProfile.value = profile
    }

    /** Select a profile by id ("CUSTOM" picks the learned one). */
    fun selectProfile(id: String) {
        if (id == IrProfile.CUSTOM_ID) {
            val custom = _customProfile.value
            if (custom == null) {
                _message.value = UiMessage("Nothing learned yet — run the code finder first.", isError = true)
                return
            }
            _builtInId.value = id
            applyProfile(custom)
        } else {
            IrProfile.fromId(id)?.let {
                _builtInId.value = it.id
                applyProfile(it)
            }
        }
        viewModelScope.launch { prefs.saveIrProfile(_builtInId.value) }
    }

    fun setMode(mode: ControlMode) {
        _mode.value = mode
        viewModelScope.launch { prefs.saveMode(mode.name) }
    }

    fun toggleNumbers() { _showNumbers.value = !_showNumbers.value }

    fun clearMessage() { _message.value = null }

    // ---------- What can this button do right now? ----------

    /** Android-only features that IR cannot reproduce. */
    private fun isAndroidOnly(button: RemoteButton): Boolean = when (button) {
        RemoteButton.YOUTUBE, RemoteButton.NETFLIX, RemoteButton.PLAY_STORE -> true
        RemoteButton.SEARCH -> true
        else -> false
    }

    fun isButtonAvailable(button: RemoteButton): Boolean = when (_mode.value) {
        ControlMode.IR -> _hasIr.value && !isAndroidOnly(button) && _activeProfile.value.commandFor(button) != null
        ControlMode.WIFI_ADB -> adb.isConnected
    }

    /** Why a button is greyed out, or null when it is usable. */
    fun unavailableReason(button: RemoteButton): String? = when (_mode.value) {
        ControlMode.IR -> when {
            !_hasIr.value -> "Your phone has no IR blaster, so it cannot send infrared codes."
            isAndroidOnly(button) -> "${button.label} needs an Android TV — a non-Android Syinix has no apps to launch."
            _activeProfile.value.commandFor(button) == null ->
                "No IR code learned for ${button.label} yet — find it with the code finder."
            else -> null
        }
        ControlMode.WIFI_ADB -> if (adb.isConnected) null else "Wi-Fi (ADB) control only works on Android Syinix TVs — connect first."
    }

    fun press(button: RemoteButton) {
        viewModelScope.launch {
            if (_mode.value == ControlMode.IR) {
                val reason = unavailableReason(button)
                if (reason != null) {
                    _message.value = UiMessage(reason, isError = true)
                    return@launch
                }
                val sent = ir.send(_activeProfile.value, button)
                if (!sent) _message.value = UiMessage("IR send failed — point the phone's top edge at the TV.", isError = true)
                return@launch
            }

            if (!adb.isConnected) {
                _message.value = UiMessage(
                    "Not connected over Wi-Fi. That path needs an Android Syinix TV — go to Setup.",
                    isError = true,
                )
                return@launch
            }
            val ok = adb.sendButton(button)
            if (!ok) _message.value = UiMessage("Command failed: ${adb.lastError.value ?: "unknown error"}", isError = true)
        }
    }

    // ---------- Code finder ----------

    /** Which button to watch while hunting the address (Power or Volume +). */
    fun startAddressHunt(button: RemoteButton = RemoteButton.POWER, exhaustive: Boolean = false) {
        if (!_hasIr.value) {
            _message.value = UiMessage("No IR blaster on this phone — the code finder cannot run.", isError = true)
            return
        }
        val session = CodeFinder.startAddressHunt(button, exhaustive)
        beginFinder(session)
    }

    /**
     * Sweep command bytes for one button at the address of the active profile.
     * Set [huntAddress] to re-discover the address as well (unknown TV).
     */
    fun startLearnButton(button: RemoteButton, exhaustive: Boolean = false, huntAddress: Boolean = false) {
        if (!_hasIr.value) {
            _message.value = UiMessage("No IR blaster on this phone — the code finder cannot run.", isError = true)
            return
        }
        val profile = _activeProfile.value
        val session = if (huntAddress) {
            CodeFinder.startAddressHunt(button, exhaustive)
        } else {
            CodeFinder.startButtonLearn(button, profile.address, profile.format, exhaustive)
        }
        beginFinder(session)
    }

    private fun beginFinder(session: CodeFinder.Session) {
        val first = session.candidates.firstOrNull()
        if (first == null) {
            _message.value = UiMessage("No candidates to try for that button.", isError = true)
            return
        }
        finderJob?.cancel()
        finderSession = session
        _finder.value = FinderUi(
            running = true,
            button = session.button,
            atKnownAddress = session.atKnownAddress,
            step = 1,
            total = session.total,
            current = first,
            auto = finderAuto,
            lastSendOk = ir.send(first),
        )
        if (finderAuto) runFinderLoop()
        _message.value = UiMessage(
            if (session.atKnownAddress) "Learning ${session.button.label} at address " +
                NecEncoder.formatAddress(first.address, first.format) +
                " — tap STOP the moment the TV reacts."
            else "Searching addresses — watch the TV and tap STOP as soon as it reacts.",
        )
    }

    private fun runFinderLoop() {
        finderJob?.cancel()
        finderJob = viewModelScope.launch {
            // 1.4 s between frames: long enough for the TV to react and for the
            // user to see it, short enough that a full sweep is not endless.
            while (isActive) {
                delay(FINDER_INTERVAL_MS)
                finderAdvance(auto = true)
            }
        }
    }

    /** Manual "Next" in the UI, or an automatic tick from the loop. */
    fun finderAdvance(auto: Boolean = false) {
        val session = finderSession ?: return
        if (session.isExhausted) {
            stopFinder(completed = true)
            return
        }
        val next = session.advance()
        if (next == null) {
            stopFinder(completed = true)
            return
        }
        _finder.value = _finder.value.copy(
            step = session.index + 1,
            total = session.total,
            current = next,
            lastSendOk = ir.send(next),
        )
    }

    /** "It reacted!" — keep the current candidate as the code for that button. */
    fun finderHit() {
        val session = finderSession ?: return
        val candidate = session.current ?: return
        finderJob?.cancel()

        val existing = _customProfile.value
        val learned: IrProfile = if (existing != null && existing.address == candidate.address && existing.format == candidate.format) {
            existing.withCommand(session.button, candidate.command)
        } else {
            val seeded = CustomIrProfile.seed(session.button, candidate.address, candidate.command, candidate.format)
            // Preserve previously learned buttons that do not conflict.
            existing?.codes?.entries?.fold(seeded) { acc, entry ->
                if (acc.commandFor(entry.key) == null && entry.key != session.button) {
                    acc.withCommand(entry.key, entry.value)
                } else acc
            } ?: seeded
        }

        _customProfile.value = learned
        _builtInId.value = IrProfile.CUSTOM_ID
        applyProfile(learned)
        viewModelScope.launch { prefs.saveCustomIrProfile(CustomIrProfile.encode(learned)) }
        stopFinder(completed = false)
        _message.value = UiMessage(
            "✅ ${session.button.label} = ${candidate.label()} — saved as \"${learned.displayName}\" " +
                "(${learned.codes.size} code(s)). ${learned.codes.size} of the remote's buttons now work; " +
                "learn the rest one by one.",
        )
    }

    fun toggleAutoAdvance() {
        finderAuto = !finderAuto
        _finder.value = _finder.value.copy(auto = finderAuto)
        if (finderAuto && finderSession?.isExhausted == false) {
            runFinderLoop()
        } else {
            finderJob?.cancel()
        }
    }

    fun stopFinder(completed: Boolean = false) {
        finderJob?.cancel()
        finderJob = null
        val exhausted = completed || finderSession?.isExhausted == true
        finderSession = null
        _finder.value = FinderUi(exhausted = exhausted)
        if (exhausted) {
            _message.value = UiMessage(
                "Tried every candidate without a match. Try exhaustive mode, " +
                    "check line-of-sight to the TV's sensor, or use an Android TV stick.",
                isError = true,
            )
        }
    }

    /** Forget all learned codes. */
    fun resetLearnedCodes() {
        _customProfile.value = null
        _builtInId.value = IrProfile.DEFAULT.id
        applyProfile(IrProfile.DEFAULT)
        viewModelScope.launch {
            prefs.clearCustomIrProfile()
            prefs.saveIrProfile(IrProfile.DEFAULT.id)
        }
        _message.value = UiMessage("Learned codes cleared — back to the ${IrProfile.DEFAULT.displayName} preset.")
    }

    fun sendCustomCode(text: String) {
        val parsed = NecEncoder.parseCustomCode(text)
        if (parsed == null) {
            _message.value = UiMessage("Invalid code. Use 45EA:02 (16-bit) or FF:02 (8-bit).", isError = true)
            return
        }
        val (address, command, format) = parsed
        val sent = ir.sendRaw(address, command, format)
        _message.value = if (sent) UiMessage("Sent ${NecEncoder.formatAddress(address, format)}:${NecEncoder.hex(command, 2)}.")
        else UiMessage("IR send failed (no blaster?).", isError = true)
    }

    fun testActiveProfile(button: RemoteButton = RemoteButton.POWER) {
        val sent = ir.send(_activeProfile.value, button)
        _message.value = when {
            !_hasIr.value ->
                UiMessage("No IR blaster on this phone. Use Wi-Fi mode (Android models) or an IR bridge.", isError = true)
            !_supportsNec.value ->
                UiMessage("This blaster does not report 38 kHz support, but try anyway.")
            sent -> UiMessage("IR sent (${_activeProfile.value.displayName}) — did the TV react?")
            else -> UiMessage("No code for ${button.label} in ${_activeProfile.value.displayName} — learn it.", isError = true)
        }
    }

    // ---------- Wi-Fi (Android models only) ----------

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
                val model = adb.readModel()
                _message.value = UiMessage(
                    if (model.isNullOrBlank()) "Connected to $clean ✅" else "Connected to $clean ✅  Device: $model",
                )
                if (_mode.value != ControlMode.WIFI_ADB) setMode(ControlMode.WIFI_ADB)
            } else {
                _message.value = UiMessage(adb.lastError.value ?: "Could not connect.", isError = true)
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            adb.disconnect()
            setMode(ControlMode.IR)
            _message.value = UiMessage("Disconnected Wi-Fi control. Back to IR mode.")
        }
    }

    fun scan() {
        viewModelScope.launch {
            val context = getApplication<Application>()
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
                UiMessage(
                    "Nothing found on port 5555. Expected for a non-Android TV — " +
                        "there is no ADB service to find. Use IR mode.",
                    isError = true,
                )
            } else {
                UiMessage("Found ${found.size} device(s) with ADB open.")
            }
        }
    }

    fun probe(ip: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(NetworkScanner.probe(ip.trim())) }
    }

    fun sendText(text: String) {
        viewModelScope.launch {
            if (!adb.isConnected) {
                _message.value = UiMessage(
                    "Typing on screen only works over Wi-Fi/ADB, which needs an Android Syinix TV.",
                    isError = true,
                )
                return@launch
            }
            val ok = adb.sendText(text)
            _message.value = if (ok) UiMessage("Sent to TV: \"$text\"")
            else UiMessage("Could not send text: ${adb.lastError.value}", isError = true)
        }
    }

    fun voiceSearch(query: String) {
        viewModelScope.launch {
            if (!adb.isConnected) {
                _message.value = UiMessage(
                    "Voice search needs an Android TV over Wi-Fi. Your IR-only TV has no search box to type into.",
                    isError = true,
                )
                return@launch
            }
            val encoded = java.net.URLEncoder.encode(query, "UTF-8")
            val ok = adb.openUrl("https://www.youtube.com/results?search_query=$encoded")
            _message.value = if (ok) UiMessage("Searching TV for \"$query\"")
            else UiMessage("Voice search failed: ${adb.lastError.value}", isError = true)
        }
    }

    // ---------- Wake on LAN ----------

    fun wakeOnLan(mac: String) {
        viewModelScope.launch {
            prefs.saveTvMac(mac)
            val ok = WakeOnLan.wake(mac)
            _message.value = when {
                !ok -> UiMessage("Invalid MAC address. Use format AA:BB:CC:DD:EE:FF", isError = true)
                else -> UiMessage("Wake packet sent. Note: most non-Android Syinix TVs do not support Wake-on-LAN — use IR Power instead.")
            }
        }
    }

    fun saveMac(mac: String) {
        viewModelScope.launch { prefs.saveTvMac(mac) }
    }

    private companion object {
        const val FINDER_INTERVAL_MS = 1400L
    }
}
