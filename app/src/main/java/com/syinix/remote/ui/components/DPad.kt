package com.syinix.remote.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syinix.remote.ui.theme.SyinixBlue
import com.syinix.remote.ui.theme.SyinixSurface
import com.syinix.remote.ui.theme.SyinixText

/** Classic cross D-Pad with a big OK button in the centre. */
@Composable
fun DPad(
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onCenter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.size(220.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            RemoteButton("▲", onUp, size = 64.dp, background = SyinixSurface, fontSize = 20, repeatOnLongPress = true)
            Row(verticalAlignment = Alignment.CenterVertically) {
                RemoteButton("◀", onLeft, size = 64.dp, background = SyinixSurface, fontSize = 20, repeatOnLongPress = true)
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(SyinixBlue),
                    contentAlignment = Alignment.Center,
                ) {
                    // Centre OK — reuse RemoteButton visuals via plain Text + click handling in parent layout
                    Text("OK", color = SyinixText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                RemoteButton("▶", onRight, size = 64.dp, background = SyinixSurface, fontSize = 20, repeatOnLongPress = true)
            }
            RemoteButton("▼", onDown, size = 64.dp, background = SyinixSurface, fontSize = 20, repeatOnLongPress = true)
        }
        // Transparent overlay so the centre OK is tappable
        RemoteButton(
            label = "",
            onPress = onCenter,
            size = 76.dp,
            background = androidx.compose.ui.graphics.Color.Transparent,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}
