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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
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
import com.syinix.remote.data.IrProfile
import com.syinix.remote.data.RemoteButton
import com.syinix.remote.network.AdbState
import com.syinix.remote.ui.theme.SyinixBlue
import com.syinix.remote.ui.theme.SyinixSurface
import com.syinix.remote.ui.theme.SyinixTextDim
import com.syinix.remote.ui.viewmodel.ControlMode
import com.syinix.remote.ui.viewmodel.RemoteViewModel
import com.syinix.remote.ui.viewmodel.UiMessage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectScreen(viewModel: RemoteViewModel) {
    val adbState by viewModel.adbState.collectAsState()
    val adbError by viewModel.adbError.collectAsState()
    val savedIp by viewModel.savedIp.collectAsState()
    val savedMac by viewModel.savedMac.collectAsState()
    val devices by viewModel.devices.collectAsState()
    val scanning by viewModel.scanning.collectAsState()
    val hasIr by viewModel.hasIr.collectAsState()
    val profile by viewModel.profile.collectAsState()
    val mode by viewModel.mode.collectAsState()
    val message by viewModel.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    var ipText by remember(savedIp) { mutableStateOf(savedIp) }
    var macText by remember(savedMac) { mutableStateOf(savedMac) }
    var customCode by remember { mutableStateOf("45EA:02") }
    var profileExpanded by remember { mutableStateOf(false) }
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
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // ---- Mode selector ----
        Card(colors = CardDefaults.cardColors(containerColor = SyinixSurface)) {
            Column(Modifier.padding(16.dp)) {
                Text("Control mode")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.setMode(ControlMode.WIFI_ADB) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (mode == ControlMode.WIFI_ADB) SyinixBlue else SyinixSurface,
                        ),
                    ) { Text("📶 Wi-Fi") }
                    Button(
                        onClick = { viewModel.setMode(ControlMode.IR) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (mode == ControlMode.IR) SyinixBlue else SyinixSurface,
                        ),
                    ) { Text("🔴 IR Blaster") }
                }
                Text(
                    if (mode == ControlMode.WIFI_ADB) "Best for Android Syinix TVs. Needs USB debugging ON on TV."
                    else "For phones with IR blaster + older Syinix TVs. Point phone at TV.",
                    color = SyinixTextDim,
                )
            }
        }

        // ---- Wi-Fi ADB section ----
        Card(colors = CardDefaults.cardColors(containerColor = SyinixSurface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("📶 Connect to Syinix TV (Wi-Fi)")
                Text(
                    "1. TV: Settings → About → tap Android TV version 7×\n" +
                        "2. Developer options → USB debugging → ON\n" +
                        "3. TV + phone on same Wi-Fi. TV IP: Settings → Network → Wi-Fi → IP address\n" +
                        "4. Enter IP below → Connect → approve on TV",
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
                    OutlinedButton(
                        onClick = { viewModel.scan() },
                        enabled = !scanning,
                    ) { Text(if (scanning) "Scanning…" else "🔍 Scan Wi-Fi") }
                }
                if (scanning) CircularProgressIndicator()
                if (adbState == AdbState.WAITING_FOR_TV_APPROVAL) {
                    Text("⏳ Waiting… check the TV screen and tap OK on \"Allow USB debugging?\"", color = SyinixTextDim)
                }
                if (adbState == AdbState.CONNECTED) {
                    Text("✅ Connected! Go to the Remote tab.", color = SyinixTextDim)
                }
                if (adbError != null && adbState == AdbState.ERROR) {
                    Text(adbError ?: "", color = SyinixTextDim)
                }
                // Discovered devices
                devices.forEach { device ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("📺 ${device.ip}:${device.port}")
                        TextButton(onClick = { ipText = device.ip; viewModel.connect(device.ip) }) {
                            Text("Connect", color = SyinixBlue)
                        }
                    }
                }
                // Port probe
                OutlinedButton(
                    onClick = {
                        viewModel.probe(ipText) { ok ->
                            probeResult = if (ok) "✅ Port 5555 is OPEN — ADB is available on this TV."
                            else "❌ Port 5555 closed — enable USB debugging on the TV first."
                        }
                    },
                ) { Text("Probe port 5555") }
                probeResult?.let { Text(it, color = SyinixTextDim) }
                // Test button
                OutlinedButton(onClick = { viewModel.press(RemoteButton.VOLUME_UP) }) {
                    Text("🔊 Test Volume +")
                }
            }
        }

        // ---- IR section ----
        Card(colors = CardDefaults.cardColors(containerColor = SyinixSurface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🔴 IR Blaster")
                Text(
                    if (hasIr) "✅ IR blaster detected on this phone."
                    else "❌ No IR blaster on this phone — use Wi-Fi mode. (IR phones: Xiaomi Redmi/Poco, Honor, older Samsung/Huawei)",
                    color = SyinixTextDim,
                )
                ExposedDropdownMenuBox(
                    expanded = profileExpanded,
                    onExpandedChange = { profileExpanded = !profileExpanded },
                ) {
                    OutlinedTextField(
                        value = profile.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("IR profile") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = profileExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = profileExpanded,
                        onDismissRequest = { profileExpanded = false },
                    ) {
                        IrProfile.entries.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p.displayName) },
                                onClick = { viewModel.setProfile(p); profileExpanded = false },
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.testIrButton(RemoteButton.POWER) },
                        colors = ButtonDefaults.buttonColors(containerColor = SyinixBlue),
                    ) { Text("Test Power") }
                    OutlinedButton(onClick = { viewModel.testIrButton(RemoteButton.VOLUME_UP) }) {
                        Text("Test Vol +")
                    }
                }
                OutlinedTextField(
                    value = customCode,
                    onValueChange = { customCode = it },
                    label = { Text("Custom NEC code (ADDR:CMD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(onClick = { viewModel.testCustomCode(customCode) }) {
                    Text("Send custom code")
                }
            }
        }

        // ---- Wake on LAN ----
        Card(colors = CardDefaults.cardColors(containerColor = SyinixSurface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("⏰ Wake TV (Wake-on-LAN)")
                Text(
                    "TV: Settings → Network → Wake on LAN → ON. Find MAC in Settings → Network → About.",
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
                ) { Text("Wake TV") }
            }
        }

        // ---- Help ----
        Card(colors = CardDefaults.cardColors(containerColor = SyinixSurface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("❓ Troubleshooting")
                Text(
                    "• TV not found? Same Wi-Fi + router AP isolation OFF.\n" +
                        "• Buttons do nothing? Tap Test Volume + first.\n" +
                        "• After TV reboot, re-enable USB debugging.\n" +
                        "• Fully-off TV can't be woken by Wi-Fi — use IR Power.\n" +
                        "• አማርኛ: ቲቪ ላይ USB debugging ያብሩ፣ ስልክና ቲቪ አንድ Wi-Fi ላይ ይሁኑ።",
                    color = SyinixTextDim,
                )
            }
        }
        SnackbarHost(hostState = snackbar)
    }
}
