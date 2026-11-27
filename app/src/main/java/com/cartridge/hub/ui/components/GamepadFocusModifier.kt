package com.cartridge.hub.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

fun Modifier.gamepadFocusRing(
    shape: Shape,
    focusedBorderColor: Color? = null
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val targetColor = focusedBorderColor ?: MaterialTheme.colorScheme.primary
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) targetColor else Color.Transparent,
        label = "focusBorderColor"
    )
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.03f else 1f,
        label = "focusScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .border(
            width = if (isFocused) 2.5.dp else 0.dp,
            color = borderColor,
            shape = shape
        )
        .onFocusChanged { isFocused = it.isFocused }
        .focusable()
}
