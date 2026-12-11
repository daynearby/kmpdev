package com.example.template.core.ui.theme

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import kotlinx.coroutines.launch

/**
 * 直接绘制一层颜色
 */
class DarkPressNode(
    private val interactionSource: InteractionSource,
    private val pressColor: Color
) : Modifier.Node(),
    DrawModifierNode {

    private var pressAlpha by mutableStateOf(0f)

    override fun onAttach() {
        super.onAttach()

        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> pressAlpha = 0.12f
                    is PressInteraction.Release,
                    is PressInteraction.Cancel -> pressAlpha = 0f
                }

                invalidateDraw()
            }
        }

    }

    override fun ContentDrawScope.draw() {
        drawContent()

        if (pressAlpha > 0) {
            drawRect(color = pressColor.copy(alpha = pressAlpha), size = size)
        }

    }

}