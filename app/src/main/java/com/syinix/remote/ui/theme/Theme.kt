package com.syinix.remote.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SyinixDarkScheme = darkColorScheme(
    primary = SyinixBlueLight,
    onPrimary = SyinixBg,
    primaryContainer = SyinixBlue,
    onPrimaryContainer = SyinixText,
    secondary = SyinixBlueLight,
    background = SyinixBg,
    onBackground = SyinixText,
    surface = SyinixSurface,
    onSurface = SyinixText,
    surfaceVariant = SyinixSurface2,
    onSurfaceVariant = SyinixTextDim,
    error = SyinixRed,
)

@Composable
fun SyinixRemoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SyinixDarkScheme,
        content = content,
    )
}
