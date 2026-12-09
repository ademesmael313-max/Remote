package com.syinix.remote.ui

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.syinix.remote.data.RemoteButton
import com.syinix.remote.network.AdbState
import com.syinix.remote.ui.components.DPad
import com.syinix.remote.ui.components.RemoteButton as RButton
import com.syinix.remote.ui.theme.SyinixBlue
import com.syinix.remote.ui.theme.SyinixGreen
import com.syinix.remote.ui.theme.SyinixRed
import com.syinix.remote.ui.theme.SyinixSurface
import com.syinix.remote.ui.theme.SyinixTextDim
import com.syinix.remote.ui.viewmodel.ControlMode
import com.syinix.remote.ui.viewmodel.RemoteViewModel
import com.syinix.remote.ui.viewmodel.UiMessage
import java.util.Locale

@Composable
fun RemoteScreen(viewModel: RemoteViewModel, onGoConnect: () -> Unit) {
    val mode by viewModel.mode.collectAsState()
    val adbState by viewModel.adbState.collectAsState()
    val showNumbers by viewModel.showNumbers.collectAsState()
    val message by viewModel.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Status bar
        val statusText = when (mode) {
            ControlMode.IR -> "IR mode — point phone at TV"
            ControlMode.WIFI_ADB -> when (adbState) {
                AdbState.CONNECTED -> "🟢 Connected via Wi-Fi"
                AdbState.CONNECTING, AdbState.WAITING_FOR_TV_APPROVAL -> "🟡 Connecting… approve on TV"
                AdbState.ERROR -> "🔴 Connection failed — tap Connect"
                AdbState.DISCONNECTED -> "⚪ Not connected — tap Connect"
            }
        }
        Text(statusText, color = SyinixTextDim)
        if (mode == ControlMode.WIFI_ADB && adbState != AdbState.CONNECTED) {
            TextButton(onClick = onGoConnect) { Text("Go to Connect →", color = SyinixBlue) }
        }
        Spacer(Modifier.height(8.dp))

        // Top row: Power / Source / Home / Back
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            RButton("⏻", { viewModel.press(RemoteButton.POWER) }, size = 60.dp, background = SyinixRed, fontSize = 22)
            RButton("Source", { viewModel.press(RemoteButton.SOURCE) }, size = 60.dp, background = SyinixSurface)
            RButton("⌂ Home", { viewModel.press(RemoteButton.HOME) }, size = 60.dp, background = SyinixSurface)
            RButton("← Back", { viewModel.press(RemoteButton.BACK) }, size = 60.dp, background = SyinixSurface)
        }
        Spacer(Modifier.height(16.dp))

        // Middle: Volume | D-Pad | Channel
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RButton("Vol +", { viewModel.press(RemoteButton.VOLUME_UP) }, size = 58.dp, repeatOnLongPress = true)
                Spacer(Modifier.height(8.dp))
                RButton("Mute", { viewModel.press(RemoteButton.VOLUME_MUTE) }, size = 58.dp)
                Spacer(Modifier.height(8.dp))
                RButton("Vol −", { viewModel.press(RemoteButton.VOLUME_DOWN) }, size = 58.dp, repeatOnLongPress = true)
            }
            DPad(
                onUp = { viewModel.press(RemoteButton.DPAD_UP) },
                onDown = { viewModel.press(RemoteButton.DPAD_DOWN) },
                onLeft = { viewModel.press(RemoteButton.DPAD_LEFT) },
                onRight = { viewModel.press(RemoteButton.DPAD_RIGHT) },
                onCenter = { viewModel.press(RemoteButton.DPAD_CENTER) },
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RButton("CH +", { viewModel.press(RemoteButton.CHANNEL_UP) }, size = 58.dp, repeatOnLongPress = true)
                Spacer(Modifier.height(8.dp))
                RButton("Menu", { viewModel.press(RemoteButton.MENU) }, size = 58.dp)
                Spacer(Modifier.height(8.dp))
                RButton("CH −", { viewModel.press(RemoteButton.CHANNEL_DOWN) }, size = 58.dp, repeatOnLongPress = true)
            }
        }
        Spacer(Modifier.height(16.dp))

        // Media row
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            RButton("⏮", { viewModel.press(RemoteButton.MEDIA_PREVIOUS) }, size = 52.dp, background = SyinixSurface, fontSize = 18)
            RButton("⏪", { viewModel.press(RemoteButton.MEDIA_REWIND) }, size = 52.dp, background = SyinixSurface, fontSize = 18)
            RButton("▶❚❚", { viewModel.press(RemoteButton.MEDIA_PLAY_PAUSE) }, size = 52.dp, background = SyinixSurface, fontSize = 14)
            RButton("⏩", { viewModel.press(RemoteButton.MEDIA_FAST_FORWARD) }, size = 52.dp, background = SyinixSurface, fontSize = 18)
            RButton("⏭", { viewModel.press(RemoteButton.MEDIA_NEXT) }, size = 52.dp, background = SyinixSurface, fontSize = 18)
        }
        Spacer(Modifier.height(12.dp))

        // Colour buttons
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            RButton("●", { viewModel.press(RemoteButton.RED) }, size = 44.dp, background = SyinixRed, fontSize = 16)
            RButton("●", { viewModel.press(RemoteButton.GREEN) }, size = 44.dp, background = SyinixGreen, fontSize = 16)
            RButton("●", { viewModel.press(RemoteButton.YELLOW) }, size = 44.dp, background = androidx.compose.ui.graphics.Color(0xFFCA8A04), fontSize = 16)
            RButton("●", { viewModel.press(RemoteButton.BLUE) }, size = 44.dp, background = SyinixBlue, fontSize = 16)
        }
        Spacer(Modifier.height(12.dp))

        // Shortcuts: YouTube / Netflix / Settings / Voice / Keyboard / Numbers
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            RButton("YouTube", { viewModel.press(RemoteButton.YOUTUBE) }, size = 64.dp, background = SyinixRed, fontSize = 11)
            RButton("Netflix", { viewModel.press(RemoteButton.NETFLIX) }, size = 64.dp, background = SyinixSurface, fontSize = 11)
            RButton("⚙ Settings", { viewModel.press(RemoteButton.SETTINGS) }, size = 64.dp, background = SyinixSurface, fontSize = 11)
            RButton("🎤 Voice", {
                try {
                    val intent = android.content.Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                    }
                    voiceLauncher.launch(intent)
                } catch (_: Exception) {
                    viewModel.voiceSearch("music")
                }
            }, size = 64.dp, background = SyinixSurface, fontSize = 11)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            RButton("⌨ Keyboard", { showKeyboard = true }, size = 64.dp, background = SyinixSurface, fontSize = 11)
            RButton("123 Numbers", { viewModel.toggleNumbers() }, size = 64.dp, background = SyinixSurface, fontSize = 11)
            RButton("Guide", { viewModel.press(RemoteButton.GUIDE) }, size = 64.dp, background = SyinixSurface, fontSize = 11)
            RButton("Info", { viewModel.press(RemoteButton.INFO) }, size = 64.dp, background = SyinixSurface, fontSize = 11)
        }

        // Number pad (toggleable)
        if (showNumbers) {
            Spacer(Modifier.height(16.dp))
            val numbers = listOf(
                listOf(RemoteButton.NUM_1, RemoteButton.NUM_2, RemoteButton.NUM_3),
                listOf(RemoteButton.NUM_4, RemoteButton.NUM_5, RemoteButton.NUM_6),
                listOf(RemoteButton.NUM_7, RemoteButton.NUM_8, RemoteButton.NUM_9),
                listOf(RemoteButton.EXIT, RemoteButton.NUM_0, RemoteButton.ENTER),
            )
            numbers.forEach { row ->
                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                    row.forEach { btn -> RButton(btn.label, { viewModel.press(btn) }, size = 56.dp) }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        SnackbarHost(hostState = snackbar)
    }

    // Keyboard input dialog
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
            dismissButton = {
                TextButton(onClick = { showKeyboard = false }) { Text("Cancel") }
            },
        )
    }
}
