package com.syinix.remote.ui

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.syinix.remote.data.RemoteButton
import com.syinix.remote.network.AdbState
import com.syinix.remote.ui.theme.SyinixBlue
import com.syinix.remote.ui.theme.SyinixSurface
import com.syinix.remote.ui.theme.SyinixTextDim
import com.syinix.remote.ui.viewmodel.ControlMode
import com.syinix.remote.ui.viewmodel.RemoteViewModel
import com.syinix.remote.ui.viewmodel.UiMessage

/**
 * Wi-Fi / ADB path. Only useful on Syinix models that run **Android TV** —
 * ADB is an Android feature, so a non-Android Syinix has nothing to connect to.
 * Kept for Android owners and for a TV driven through an Android TV stick.
 */
@Composable
fun AndroidScreen(viewModel: RemoteViewModel) {
    val adbState by viewModel.adbState.collectAsState()
    val adbError by viewModel.adbError.collectAsState()
    val savedIp by viewModel.savedIp.collectAsState()
    val savedMac by viewModel.savedMac.collectAsState()
    val devices by viewModel.devices.collectAsState()
    val scanning by viewModel.scanning.collectAsState()
    val mode by viewModel.mode.collectAsState()
    val message by viewModel.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    var ipText by remember(savedIp) { mutableStateOf(savedIp) }
    var macText by remember(savedMac) { mutableStateOf(savedMac) }
    var probeResult by remember { mutableStateOf<String?>(null) }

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
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = SyinixSurface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("⚠ Requires Android TV", color = SyinixTextDim)
                Text(
                    "This page talks to the TV over ADB (port 5555). ADB only exists on Android, so:\n" +
                        "• Non-Android Syinix LED/LCD → nothing here will work. Use Setup (IR).\n" +
                        "• Syinix Android TV (≈2021+) → enable USB debugging and connect.\n" +
                        "• Non-Android TV + an Android TV stick in HDMI → connect to the STICK's IP; the stick " +
                        "then drives the TV over HDMI-CEC.",
                    color = SyinixTextDim,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.setMode(ControlMode.WIFI_ADB) },
                        enabled = adbState == AdbState.CONNECTED,
                        colors = ButtonDefaults.buttonColors(containerColor = SyinixBlue),
                    ) { Text("Use Wi-Fi mode") }
                    TextButton(onClick = { viewModel.setMode(ControlMode.IR) }) {
                        Text("Back to IR", color = SyinixBlue)
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = SyinixSurface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Connect over Wi-Fi", color = SyinixTextDim)
                Text(
                    "1. TV: Settings → About → tap Build number 7× → Developer options → USB debugging ON\n" +
                        "2. TV and phone on the same Wi-Fi\n" +
                        "3. TV IP: Settings → Network → your connection → IP address\n" +
                        "4. Enter it below → Connect → approve “Allow USB debugging?” on the TV",
                    color = SyinixTextDim,
                )
                OutlinedTextField(
                    value = ipText,
                    onValueChange = { ipText = it; probeResult = null },
                    label = { Text("TV IP address (e.g. 192.168.1.50)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.connect(ipText) },
                        enabled = adbState != AdbState.CONNECTING && adbState != AdbState.WAITING_FOR_TV_APPROVAL,
                        colors = ButtonDefaults.buttonColors(containerColor = SyinixBlue),
                    ) { Text("Connect") }
                    OutlinedButton(onClick = { viewModel.disconnect() }) { Text("Disconnect") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.scan() }, enabled = !scanning) {
                        Text(if (scanning) "Scanning…" else "🔍 Scan Wi-Fi")
                    }
                    OutlinedButton(onClick = {
                        viewModel.probe(ipText) { ok ->
                            probeResult = if (ok) "✅ Port 5555 open — ADB is available."
                            else "❌ Port 5555 closed — no ADB, so this TV is not Android (or debugging is off)."
                        }
                    }) { Text("Probe 5555") }
                }
                if (scanning) CircularProgressIndicator()
                if (adbState == AdbState.WAITING_FOR_TV_APPROVAL) {
                    Text("⏳ Look at the TV screen and press OK on “Allow USB debugging?”", color = SyinixTextDim)
                }
                if (adbState == AdbState.CONNECTED) Text("✅ Connected — the Remote tab now sends Wi-Fi keys.", color = SyinixTextDim)
                if (adbState == AdbState.ERROR) adbError?.let { Text(it, color = SyinixTextDim) }
                probeResult?.let { Text(it, color = SyinixTextDim) }
                devices.forEach { device ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("📺 ${device.ip}:${device.port}")
                        TextButton(onClick = { ipText = device.ip; viewModel.connect(device.ip) }) {
                            Text("Connect", color = SyinixBlue)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = { viewModel.press(RemoteButton.VOLUME_UP) }) { Text("🔊 Test Volume +") }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = SyinixSurface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Wake on LAN", color = SyinixTextDim)
                Text(
                    "Most non-Android Syinix TVs do not support WOL at all — for those, IR Power is the only way " +
                        "to switch the set on. Where the TV does offer it: Settings → Network → Wake on LAN → ON.",
                    color = SyinixTextDim,
                )
                OutlinedTextField(
                    value = macText,
                    onValueChange = { macText = it },
                    label = { Text("TV MAC address (AA:BB:CC:DD:EE:FF)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { viewModel.wakeOnLan(macText) },
                    colors = ButtonDefaults.buttonColors(containerColor = SyinixBlue),
                ) { Text("Send wake packet") }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = SyinixSurface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("❓ Troubleshooting", color = SyinixTextDim)
                Text(
                    "• Port 5555 closed + no IR menu on TV → it is not Android; use IR mode.\n" +
                        "• “Allow debugging” never appears → re-enable USB debugging, retry, wait 10 s.\n" +
                        "• Connected but no reaction → firmware blocks shell input; use IR.\n" +
                        "• IP changes after reboot → set a DHCP reservation in the router.\n" +
                        "• አማርኛ: አንድሮይድ ያልሆነ ሲኒክስ ቲቪ በ Wi-Fi ሊታዝ ቅድመ ሁኔታ አይቻልም — IR (ኢንፍራሬድ) ብቻ ነው።",
                    color = SyinixTextDim,
                )
            }
        }
        SnackbarHost(hostState = snackbar)
    }
}
