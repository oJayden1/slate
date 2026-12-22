package com.cartridge.hub.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild

val LocalHazeState = compositionLocalOf<HazeState?> { null }

@Composable
fun Modifier.hazeSourceIfAvailable(): Modifier {
    val hazeState = LocalHazeState.current
    return if (hazeState != null) {
        this.haze(state = hazeState)
    } else {
        this
    }
}

@Composable
fun Modifier.frostedGlass(
    hazeState: HazeState?,
    shape: Shape,
    blurRadius: Dp = 18.dp,
    enabled: Boolean = true
): Modifier {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val onSurface = MaterialTheme.colorScheme.onSurface
    val borderColor = remember(onSurface) { onSurface.copy(alpha = 0.10f) }
    val style = remember(base, blurRadius) {
        HazeStyle(
            backgroundColor = base,
            tint = HazeTint(base.copy(alpha = 0.72f)),
            blurRadius = blurRadius
        )
    }

    return if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hazeState != null) {
        this
            .clip(shape)
            .hazeChild(state = hazeState, style = style)
            .border(width = 1.dp, color = borderColor, shape = shape)
    } else {
        val fallbackBg = remember(base) { base.copy(alpha = 0.90f) }
        this
            .clip(shape)
            .background(color = fallbackBg, shape = shape)
            .border(width = 1.dp, color = borderColor, shape = shape)
    }
}
