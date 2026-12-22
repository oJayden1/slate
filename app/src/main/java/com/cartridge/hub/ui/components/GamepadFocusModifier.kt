package com.cartridge.hub.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.focusable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun Modifier.gamepadFocusRing(
    shape: Shape,
    focusedBorderColor: Color? = null
): Modifier {
    val targetColor = focusedBorderColor ?: MaterialTheme.colorScheme.primary
    return this
        .then(GamepadFocusRingElement(shape = shape, focusedBorderColor = targetColor))
        .focusable()
}

private data class GamepadFocusRingElement(
    val shape: Shape,
    val focusedBorderColor: Color
) : ModifierNodeElement<GamepadFocusRingNode>() {
    override fun create(): GamepadFocusRingNode =
        GamepadFocusRingNode(shape = shape, focusedBorderColor = focusedBorderColor)

    override fun update(node: GamepadFocusRingNode) {
        val changed = node.shape != shape || node.focusedBorderColor != focusedBorderColor
        node.shape = shape
        node.focusedBorderColor = focusedBorderColor
        if (changed && node.hasActiveRing()) {
            node.invalidateDraw()
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "gamepadFocusRing"
        properties["shape"] = shape
        properties["focusedBorderColor"] = focusedBorderColor
    }
}

private class GamepadFocusRingNode(
    var shape: Shape,
    var focusedBorderColor: Color
) : Modifier.Node(), FocusEventModifierNode, DrawModifierNode {

    private var isFocused: Boolean = false
    private var animProgress: Animatable<Float, AnimationVector1D>? = null
    private var animJob: Job? = null

    fun hasActiveRing(): Boolean = (animProgress?.value ?: 0f) > 0.001f

    override fun onFocusEvent(focusState: FocusState) {
        val focused = focusState.isFocused
        if (focused == isFocused) return
        isFocused = focused

        val target = if (focused) 1f else 0f
        val anim = animProgress ?: if (focused) {
            Animatable(0f).also { animProgress = it }
        } else {
            return
        }

        animJob?.cancel()
        animJob = coroutineScope.launch {
            anim.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ) {
                invalidateDraw()
            }
            if (!isFocused && anim.value <= 0.001f) {
                animProgress = null
                invalidateDraw()
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val progress = animProgress?.value ?: 0f
        if (progress <= 0.001f) {
            drawContent()
            return
        }

        val scaleFactor = 1f + 0.03f * progress
        scale(scaleX = scaleFactor, scaleY = scaleFactor) {
            this@draw.drawContent()
            val outline = shape.createOutline(size, layoutDirection, this)
            drawOutline(
                outline = outline,
                color = focusedBorderColor.copy(alpha = focusedBorderColor.alpha * progress),
                style = Stroke(width = 2.5.dp.toPx() * progress)
            )
        }
    }

    override fun onDetach() {
        animJob?.cancel()
        animJob = null
    }
}
