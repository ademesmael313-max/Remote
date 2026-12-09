package com.syinix.remote.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syinix.remote.ui.theme.SyinixSurface2
import com.syinix.remote.ui.theme.SyinixText
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * One remote button: haptic tick on every press, optional press-and-hold
 * repeat (volume, channel, D-Pad) that stops on release, and a greyed-out
 * disabled state for buttons this TV/profile cannot do.
 */
@Composable
fun RemoteButton(
    label: String,
    onPress: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    background: Color = SyinixSurface2,
    textColor: Color = SyinixText,
    fontSize: Int = 13,
    repeatOnLongPress: Boolean = false,
    enabled: Boolean = true,
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .size(size)
            .clip(if (size > 64.dp) RoundedCornerShape(18.dp) else CircleShape)
            .background(background)
            .alpha(if (enabled) 1f else 0.32f)
            .then(
                if (!enabled) {
                    // No gesture handling at all: a disabled key must not fire.
                    Modifier
                } else {
                    Modifier.pointerInput(label, repeatOnLongPress) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPress()

                            val job: Job? = if (repeatOnLongPress) {
                                scope.launch {
                                    delay(450)
                                    while (isActive) {
                                        onPress()
                                        delay(120)
                                    }
                                }
                            } else {
                                null
                            }

                            if (job != null) {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    if (event.changes.none { it.pressed }) break
                                    if (event.changes.any { it.isConsumed }) break
                                }
                                job.cancel()
                            }
                        }
                    }
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                color = textColor,
                fontSize = fontSize.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
            )
        }
    }
}
