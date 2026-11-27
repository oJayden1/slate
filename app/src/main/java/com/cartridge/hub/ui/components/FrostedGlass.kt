package com.cartridge.hub.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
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

fun Modifier.hazeSourceIfAvailable(): Modifier = composed {
    val hazeState = LocalHazeState.current
    if (hazeState != null) {
        this.haze(state = hazeState)
    } else {
        this
    }
}

fun Modifier.frostedGlass(
    hazeState: HazeState?,
    shape: Shape,
    blurRadius: Dp = 18.dp
): Modifier = composed {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val borderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hazeState != null) {
        this
            .clip(shape)
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = base,
                    tint = HazeTint(base.copy(alpha = 0.72f)),
                    blurRadius = blurRadius
                )
            )
            .border(width = 1.dp, color = borderColor, shape = shape)
    } else {
        this
            .clip(shape)
            .background(color = base.copy(alpha = 0.90f), shape = shape)
            .border(width = 1.dp, color = borderColor, shape = shape)
    }
}
