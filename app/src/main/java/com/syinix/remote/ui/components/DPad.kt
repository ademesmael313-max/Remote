package com.syinix.remote.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.syinix.remote.ui.theme.SyinixBlue
import com.syinix.remote.ui.theme.SyinixSurface

/** Classic cross D-Pad with a big OK button in the centre. */
@Composable
fun DPad(
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onCenter: () -> Unit,
    modifier: Modifier = Modifier,
    upEnabled: Boolean = true,
    downEnabled: Boolean = true,
    leftEnabled: Boolean = true,
    rightEnabled: Boolean = true,
    centerEnabled: Boolean = true,
) {
    Box(modifier = modifier.size(220.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            RemoteButton(
                "▲", onUp, size = 64.dp, background = SyinixSurface, fontSize = 20,
                repeatOnLongPress = true, enabled = upEnabled,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                RemoteButton(
                    "◀", onLeft, size = 64.dp, background = SyinixSurface, fontSize = 20,
                    repeatOnLongPress = true, enabled = leftEnabled,
                )
                RemoteButton(
                    label = "OK",
                    onPress = onCenter,
                    size = 76.dp,
                    background = SyinixBlue,
                    fontSize = 17,
                    enabled = centerEnabled,
                )
                RemoteButton(
                    "▶", onRight, size = 64.dp, background = SyinixSurface, fontSize = 20,
                    repeatOnLongPress = true, enabled = rightEnabled,
                )
            }
            RemoteButton(
                "▼", onDown, size = 64.dp, background = SyinixSurface, fontSize = 20,
                repeatOnLongPress = true, enabled = downEnabled,
            )
        }
    }
}
