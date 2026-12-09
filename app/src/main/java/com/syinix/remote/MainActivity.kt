package com.syinix.remote

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.syinix.remote.ui.ConnectScreen
import com.syinix.remote.ui.RemoteScreen
import com.syinix.remote.ui.theme.SyinixBg
import com.syinix.remote.ui.theme.SyinixRemoteTheme
import com.syinix.remote.ui.theme.SyinixSurface
import com.syinix.remote.ui.theme.SyinixText
import com.syinix.remote.ui.viewmodel.RemoteViewModel

private enum class Tab(val label: String, val icon: ImageVector) {
    REMOTE("Remote", Icons.Filled.Podcasts),
    CONNECT("Connect", Icons.Filled.Settings),
}

class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Permissions are best-effort; app works without them except voice */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestRuntimePermissions()
        enableEdgeToEdge()
        setContent {
            SyinixRemoteTheme {
                SyinixApp()
            }
        }
    }

    private fun requestRuntimePermissions() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            needed += Manifest.permission.RECORD_AUDIO
        }
        if (android.os.Build.VERSION.SDK_INT <= 32 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) {
            needed += Manifest.permission.ACCESS_FINE_LOCATION
        }
        if (needed.isNotEmpty()) permissionLauncher.launch(needed.toTypedArray())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SyinixApp(viewModel: RemoteViewModel = viewModel()) {
    var tab by remember { mutableStateOf(Tab.REMOTE) }

    Scaffold(
        containerColor = SyinixBg,
        topBar = {
            TopAppBar(
                title = { Text("Syinix Remote", color = SyinixText) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SyinixSurface),
            )
        },
        bottomBar = {
            NavigationBar(containerColor = SyinixSurface) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
    ) { padding ->
        androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
            when (tab) {
                Tab.REMOTE -> RemoteScreen(
                    viewModel = viewModel,
                    onGoConnect = { tab = Tab.CONNECT },
                )
                Tab.CONNECT -> ConnectScreen(viewModel = viewModel)
            }
        }
    }
}
