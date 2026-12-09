package com.syinix.remote.ui

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.syinix.remote.data.RemoteButton
import com.syinix.remote.network.AdbState
import com.syinix.remote.ui.components.DPad
import com.syinix.remote.ui.theme.SyinixBlue
import com.syinix.remote.ui.theme.SyinixGreen
import com.syinix.remote.ui.theme.SyinixRed
import com.syinix.remote.ui.theme.SyinixSurface
import com.syinix.remote.ui.theme.SyinixTextDim
import com.syinix.remote.ui.viewmodel.ControlMode
import com.syinix.remote.ui.viewmodel.RemoteViewModel
import com.syinix.remote.ui.viewmodel.UiMessage
import java.util.Locale
import com.syinix.remote.ui.components.RemoteButton as Key

/**
 * The remote itself. Every key asks the ViewModel whether it is available for
 * the current mode + learned codes; grey keys are genuinely impossible
 * (no IR code, or an Android-only feature on a non-Android TV).
 */
@Composable
fun RemoteScreen(viewModel: RemoteViewModel, onGoSetup: () -> Unit) {
    val mode by viewModel.mode.collectAsState()
    val adbState by viewModel.adbState.collectAsState()
    val hasIr by viewModel.hasIr.collectAsState()
    val profile by viewModel.activeProfile.collectAsState()
    val showNumbers by viewModel.showNumbers.collectAsState()
    val message by viewModel.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    var showKeyboard by remember { mutableStateOf(false) }
    var keyboardText by remember { mutableStateOf("") }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val query = matches?.firstOrNull()
        if (!query.isNullOrBlank()) viewModel.voiceSearch(query)
    }

    LaunchedEffect(message) {
        val msg: UiMessage? = message
        if (msg != null) {
            snackbar.showSnackbar(msg.text)
            viewModel.clearMessage()
        }
    }

    // Recomputed whenever mode / profile / connection change.
    fun ready(button: RemoteButton): Boolean = viewModel.isButtonAvailable(button)

    val statusText = when (mode) {
        ControlMode.IR -> when {
            !hasIr -> "⚠ No IR blaster on this phone — pick Wi-Fi mode or an IR bridge"
            else -> "🔴 IR mode · ${profile.displayName} · ${profile.codes.size} code(s)"
        }
        ControlMode.WIFI_ADB -> when (adbState) {
            AdbState.CONNECTED -> "🟢 Connected over Wi-Fi"
            AdbState.CONNECTING, AdbState.WAITING_FOR_TV_APPROVAL -> "🟡 Connecting… approve on TV"
            AdbState.ERROR -> "🔴 Connection failed"
            AdbState.DISCONNECTED -> "⚪ Not connected (Android TVs only)"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(statusText, color = SyinixTextDim)
        if (mode == ControlMode.IR && profile.codes.isEmpty() && hasIr) {
            TextButton(onClick = onGoSetup) { Text("Find your TV's IR codes →", color = SyinixBlue) }
        }
        if (mode == ControlMode.WIFI_ADB && adbState != AdbState.CONNECTED) {
            TextButton(onClick = onGoSetup) { Text("Setup options →", color = SyinixBlue) }
        }
        Text(
            if (mode == ControlMode.IR) "Grey keys have no learned IR code yet — tap them for the reason."
            else "Grey keys need a Wi-Fi connection to an Android TV.",
            color = SyinixTextDim,
        )
        Spacer(Modifier.height(8.dp))

        // Top row
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Key("⏻", { viewModel.press(RemoteButton.POWER) }, size = 60.dp, background = SyinixRed, fontSize = 22,
                enabled = ready(RemoteButton.POWER))
            Key("Source", { viewModel.press(RemoteButton.SOURCE) }, size = 60.dp, background = SyinixSurface,
                enabled = ready(RemoteButton.SOURCE))
            Key("⌂ Home", { viewModel.press(RemoteButton.HOME) }, size = 60.dp, background = SyinixSurface,
                enabled = ready(RemoteButton.HOME))
            Key("← Back", { viewModel.press(RemoteButton.BACK) }, size = 60.dp, background = SyinixSurface,
                enabled = ready(RemoteButton.BACK))
        }
        Spacer(Modifier.height(16.dp))

        // Volume | D-Pad | Channel
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Key("Vol +", { viewModel.press(RemoteButton.VOLUME_UP) }, size = 58.dp, repeatOnLongPress = true,
                    enabled = ready(RemoteButton.VOLUME_UP))
                Spacer(Modifier.height(8.dp))
                Key("Mute", { viewModel.press(RemoteButton.VOLUME_MUTE) }, size = 58.dp,
                    enabled = ready(RemoteButton.VOLUME_MUTE))
                Spacer(Modifier.height(8.dp))
                Key("Vol −", { viewModel.press(RemoteButton.VOLUME_DOWN) }, size = 58.dp, repeatOnLongPress = true,
                    enabled = ready(RemoteButton.VOLUME_DOWN))
            }
            DPad(
                onUp = { viewModel.press(RemoteButton.DPAD_UP) },
                onDown = { viewModel.press(RemoteButton.DPAD_DOWN) },
                onLeft = { viewModel.press(RemoteButton.DPAD_LEFT) },
                onRight = { viewModel.press(RemoteButton.DPAD_RIGHT) },
                onCenter = { viewModel.press(RemoteButton.DPAD_CENTER) },
                upEnabled = ready(RemoteButton.DPAD_UP),
                downEnabled = ready(RemoteButton.DPAD_DOWN),
                leftEnabled = ready(RemoteButton.DPAD_LEFT),
                rightEnabled = ready(RemoteButton.DPAD_RIGHT),
                centerEnabled = ready(RemoteButton.DPAD_CENTER),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Key("CH +", { viewModel.press(RemoteButton.CHANNEL_UP) }, size = 58.dp, repeatOnLongPress = true,
                    enabled = ready(RemoteButton.CHANNEL_UP))
                Spacer(Modifier.height(8.dp))
                Key("Menu", { viewModel.press(RemoteButton.MENU) }, size = 58.dp,
                    enabled = ready(RemoteButton.MENU))
                Spacer(Modifier.height(8.dp))
                Key("CH −", { viewModel.press(RemoteButton.CHANNEL_DOWN) }, size = 58.dp, repeatOnLongPress = true,
                    enabled = ready(RemoteButton.CHANNEL_DOWN))
            }
        }
        Spacer(Modifier.height(16.dp))

        // Media row
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Key("⏮", { viewModel.press(RemoteButton.MEDIA_PREVIOUS) }, size = 52.dp, background = SyinixSurface, fontSize = 18,
                enabled = ready(RemoteButton.MEDIA_PREVIOUS))
            Key("⏪", { viewModel.press(RemoteButton.MEDIA_REWIND) }, size = 52.dp, background = SyinixSurface, fontSize = 18,
                enabled = ready(RemoteButton.MEDIA_REWIND))
            Key("▶❚❚", { viewModel.press(RemoteButton.MEDIA_PLAY_PAUSE) }, size = 52.dp, background = SyinixSurface, fontSize = 14,
                enabled = ready(RemoteButton.MEDIA_PLAY_PAUSE))
            Key("⏩", { viewModel.press(RemoteButton.MEDIA_FAST_FORWARD) }, size = 52.dp, background = SyinixSurface, fontSize = 18,
                enabled = ready(RemoteButton.MEDIA_FAST_FORWARD))
            Key("⏭", { viewModel.press(RemoteButton.MEDIA_NEXT) }, size = 52.dp, background = SyinixSurface, fontSize = 18,
                enabled = ready(RemoteButton.MEDIA_NEXT))
        }
        Spacer(Modifier.height(12.dp))

        // Colour buttons
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Key("●", { viewModel.press(RemoteButton.RED) }, size = 44.dp, background = SyinixRed, fontSize = 16,
                enabled = ready(RemoteButton.RED))
            Key("●", { viewModel.press(RemoteButton.GREEN) }, size = 44.dp, background = SyinixGreen, fontSize = 16,
                enabled = ready(RemoteButton.GREEN))
            Key("●", { viewModel.press(RemoteButton.YELLOW) }, size = 44.dp, background = Color(0xFFCA8A04), fontSize = 16,
                enabled = ready(RemoteButton.YELLOW))
            Key("●", { viewModel.press(RemoteButton.BLUE) }, size = 44.dp, background = SyinixBlue, fontSize = 16,
                enabled = ready(RemoteButton.BLUE))
        }
        Spacer(Modifier.height(12.dp))

        // Android-only shortcuts: always grey in IR mode.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Key("YouTube", { viewModel.press(RemoteButton.YOUTUBE) }, size = 64.dp, background = SyinixRed, fontSize = 11,
                enabled = ready(RemoteButton.YOUTUBE))
            Key("Netflix", { viewModel.press(RemoteButton.NETFLIX) }, size = 64.dp, background = SyinixSurface, fontSize = 11,
                enabled = ready(RemoteButton.NETFLIX))
            Key("⚙ Apps", { viewModel.press(RemoteButton.SETTINGS) }, size = 64.dp, background = SyinixSurface, fontSize = 11,
                enabled = ready(RemoteButton.SETTINGS))
            Key(
                "🎤 Voice",
                {
                    try {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                        }
                        voiceLauncher.launch(intent)
                    } catch (_: Exception) {
                        viewModel.voiceSearch("news")
                    }
                },
                size = 64.dp, background = SyinixSurface, fontSize = 11,
                enabled = mode == ControlMode.WIFI_ADB && adbState == AdbState.CONNECTED,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Key(
                "⌨ Keyboard",
                { showKeyboard = true },
                size = 64.dp, background = SyinixSurface, fontSize = 11,
                enabled = mode == ControlMode.WIFI_ADB && adbState == AdbState.CONNECTED,
            )
            Key("123 Numbers", { viewModel.toggleNumbers() }, size = 64.dp, background = SyinixSurface, fontSize = 11)
            Key("Guide", { viewModel.press(RemoteButton.GUIDE) }, size = 64.dp, background = SyinixSurface, fontSize = 11,
                enabled = ready(RemoteButton.GUIDE))
            Key("Info", { viewModel.press(RemoteButton.INFO) }, size = 64.dp, background = SyinixSurface, fontSize = 11,
                enabled = ready(RemoteButton.INFO))
        }

        if (showNumbers) {
            Spacer(Modifier.height(16.dp))
            val rows = listOf(
                listOf(RemoteButton.NUM_1, RemoteButton.NUM_2, RemoteButton.NUM_3),
                listOf(RemoteButton.NUM_4, RemoteButton.NUM_5, RemoteButton.NUM_6),
                listOf(RemoteButton.NUM_7, RemoteButton.NUM_8, RemoteButton.NUM_9),
                listOf(RemoteButton.EXIT, RemoteButton.NUM_0, RemoteButton.ENTER),
            )
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEach { btn ->
                        Key(btn.label, { viewModel.press(btn) }, size = 56.dp, enabled = ready(btn))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        SnackbarHost(hostState = snackbar)
    }

    if (showKeyboard) {
        AlertDialog(
            onDismissRequest = { showKeyboard = false },
            title = { Text("Type on TV") },
            text = {
                OutlinedTextField(
                    value = keyboardText,
                    onValueChange = { keyboardText = it },
                    label = { Text("Search text…") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.sendText(keyboardText)
                        keyboardText = ""
                        showKeyboard = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SyinixBlue),
                ) { Text("Send") }
            },
            dismissButton = { TextButton(onClick = { showKeyboard = false }) { Text("Cancel") } },
        )
    }
}
