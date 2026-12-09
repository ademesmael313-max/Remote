package com.syinix.remote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import com.syinix.remote.ir.NecEncoder
import com.syinix.remote.ir.CodeFinder
import com.syinix.remote.ui.components.RemoteButton as Key
import com.syinix.remote.ui.theme.SyinixBlue
import com.syinix.remote.ui.theme.SyinixGreen
import com.syinix.remote.ui.theme.SyinixRed
import com.syinix.remote.ui.theme.SyinixSurface
import com.syinix.remote.ui.theme.SyinixTextDim
import com.syinix.remote.ui.viewmodel.ControlMode
import com.syinix.remote.ui.viewmodel.FinderUi
import com.syinix.remote.ui.viewmodel.RemoteViewModel
import com.syinix.remote.ui.viewmodel.UiMessage

/**
 * IR-first setup for a **non-Android Syinix TV**: pick a code profile, or use
 * the code finder to discover the real NEC codes on this exact TV.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(viewModel: RemoteViewModel) {
    val hasIr by viewModel.hasIr.collectAsState()
    val supportsNec by viewModel.supportsNec.collectAsState()
    val mode by viewModel.mode.collectAsState()
    val profile by viewModel.activeProfile.collectAsState()
    val profiles by viewModel.profiles.collectAsState()
    val custom by viewModel.customProfile.collectAsState()
    val finder by viewModel.finder.collectAsState()
    val message by viewModel.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    var exhaustive by remember { mutableStateOf(false) }
    var customCode by remember { mutableStateOf("FF:45") }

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
        // ---------- 1. Hardware ----------
        Card(colors = CardDefaults.cardColors(containerColor = SyinixSurface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("1 · Your hardware", color = SyinixTextDim)
                Text(
                    if (hasIr) "✅ This phone has an IR blaster${if (supportsNec) " with 38 kHz support — it can control your TV."
                    else " (38 kHz support not reported, but usually fine)."}"
                    else "❌ This phone has NO IR blaster.",
                )
                if (!hasIr) {
                    Text(
                        "A non-Android Syinix TV only accepts infrared from an IR emitter, so no app on this " +
                            "phone can drive it directly. What works instead:\n" +
                            "• Plug a cheap Android TV stick into HDMI — the stick speaks Wi-Fi/ADB, and HDMI-CEC " +
                            "lets it power the TV.\n" +
                            "• Add a Wi-Fi IR blaster (Broadlink RM Mini / Xiaomi MIR-2) and use any IR remote app.\n" +
                            "• Use a phone model with an emitter: Xiaomi Redmi Note / Poco, some Infinix & Tecno, " +
                            "Honor, older Samsung/Huawei.",
                        color = SyinixTextDim,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == ControlMode.IR,
                        onClick = { viewModel.setMode(ControlMode.IR) },
                        label = { Text("IR blaster") },
                    )
                    FilterChip(
                        selected = mode == ControlMode.WIFI_ADB,
                        onClick = { viewModel.setMode(ControlMode.WIFI_ADB) },
                        label = { Text("Wi-Fi (Android models)") },
                    )
                }
                Text(
                    if (mode == ControlMode.IR) "Remote tab sends infrared — point the phone's top edge at the TV's sensor."
                    else "Remote tab sends Wi-Fi commands. Only works if your Syinix runs Android TV.",
                    color = SyinixTextDim,
                )
            }
        }

        // ---------- 2. Code finder ----------
        Card(colors = CardDefaults.cardColors(containerColor = SyinixSurface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("2 · Find your TV's codes", color = SyinixTextDim)
                Text(
                    "Universal-remote numbers like 912 / 013 / 0043 are labels inside a remote's own database — " +
                        "they are not the actual IR codes. So instead of trusting them, the finder sends real " +
                        "candidates one by one and you stop it the moment your TV reacts. That proves the code " +
                        "for YOUR set.",
                    color = SyinixTextDim,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { viewModel.startAddressHunt(RemoteButton.POWER, exhaustive) },
                        enabled = hasIr && !finder.running,
                        colors = ButtonDefaults.buttonColors(containerColor = SyinixBlue),
                    ) { Text("Search Power") }
                    OutlinedButton(
                        onClick = { viewModel.startAddressHunt(RemoteButton.VOLUME_UP, exhaustive) },
                        enabled = hasIr && !finder.running,
                    ) { Text("Search Vol +") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Exhaustive (all 8-bit addresses — slow)", color = SyinixTextDim)
                    Switch(checked = exhaustive, onCheckedChange = { exhaustive = it })
                }
                Text(
                    "Tip: “Search Vol +” is easier — the volume bar appears and the TV stays on. " +
                        "“Search Power” turns the TV off, which is unmistakable but ends the run.",
                    color = SyinixTextDim,
                )
            }
        }

        // ---------- 3. Finder running ----------
        if (finder.running) {
            FinderCard(finder, viewModel)
        }

        // ---------- 4. Profile ----------
        Card(colors = CardDefaults.cardColors(containerColor = SyinixSurface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("3 · Active code profile", color = SyinixTextDim)
                profiles.forEach { p ->
                    FilterChip(
                        selected = p.id == profile.id,
                        onClick = { viewModel.selectProfile(p.id) },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text(
                                "${p.displayName}   (${p.codes.size} codes)\n" +
                                    "addr ${NecEncoder.formatAddress(p.address, p.format)} — ${p.note}",
                            )
                        },
                    )
                }
                if (custom == null) {
                    Text("No learned profile yet — run the finder, or pick a preset above.", color = SyinixTextDim)
                } else {
                    OutlinedButton(onClick = { viewModel.resetLearnedCodes() }) { Text("Delete learned codes") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Key("Test Power", { viewModel.testActiveProfile(RemoteButton.POWER) }, size = 96.dp)
                    Key(
                        "Test Vol +",
                        { viewModel.testActiveProfile(RemoteButton.VOLUME_UP) },
                        size = 96.dp,
                    )
                }
            }
        }

        // ---------- 5. Learn single buttons ----------
        Card(colors = CardDefaults.cardColors(containerColor = SyinixSurface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("4 · Learn the buttons that don't work", color = SyinixTextDim)
                Text(
                    "Once the address is right, each button only needs its command byte. Tap a button, watch the " +
                        "TV, hit “It worked!” — the code is saved into your custom profile.",
                    color = SyinixTextDim,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CodeFinder.LEARN_BUTTONS.forEach { b ->
                        val learned = profile.commandFor(b) != null
                        OutlinedButton(
                            onClick = { viewModel.startLearnButton(b, exhaustive) },
                            enabled = hasIr && !finder.running,
                        ) { Text(if (learned) "${b.label} ✓" else b.label) }
                    }
                }
                Text("✓ = a code is already stored (tap again to re-learn it).", color = SyinixTextDim)
            }
        }

        // ---------- 6. Manual code ----------
        Card(colors = CardDefaults.cardColors(containerColor = SyinixSurface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("5 · Send a code you looked up yourself", color = SyinixTextDim)
                OutlinedTextField(
                    value = customCode,
                    onValueChange = { customCode = it },
                    label = { Text("NEC code — FF:45 (8-bit addr) or 45EA:02 (16-bit)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(onClick = { viewModel.sendCustomCode(customCode) }, enabled = hasIr) {
                    Text("Send it")
                }
                Text(
                    "Point the phone at the TV from less than 3 m, and line the emitter (top edge) up with the " +
                        "TV's sensor — usually bottom-right bezel or behind the logo.",
                    color = SyinixTextDim,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { viewModel.setMode(ControlMode.WIFI_ADB) }) {
            Text("My TV turns out to be Android → Wi-Fi setup", color = SyinixBlue)
        }
        SnackbarHost(hostState = snackbar)
    }
}

/** Live progress of a finder run. */
@Composable
private fun FinderCard(finder: FinderUi, viewModel: RemoteViewModel) {
    Card(colors = CardDefaults.cardColors(containerColor = SyinixSurface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("🔎 Searching for ${finder.button?.label ?: "code"}…", color = SyinixGreen)
            Text(
                "Sending ${finder.current?.label() ?: "—"}   (${finder.step}/${finder.total}, ${finder.percent}%)",
            )
            LinearProgressIndicator(
                progress = { (finder.step.toFloat() / finder.total.coerceAtLeast(1)).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Watch the TV. ${if (finder.atKnownAddress) "If it reacts, tap “It worked!”." else "If it reacts, tap “It worked!” — that pins your address."}",
                color = SyinixTextDim,
            )
            if (finder.lastSendOk == false) {
                Text("⚠ Some sends failed — check that nothing covers the phone's IR emitter.", color = SyinixRed)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.finderHit() },
                    colors = ButtonDefaults.buttonColors(containerColor = SyinixGreen),
                ) { Text("It worked!") }
                OutlinedButton(onClick = { viewModel.finderAdvance() }) { Text("Next") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Auto-advance every 1.4 s", color = SyinixTextDim)
                Switch(checked = finder.auto, onCheckedChange = { viewModel.toggleAutoAdvance() })
            }
            OutlinedButton(onClick = { viewModel.stopFinder() }) { Text("Stop") }
        }
    }
}
