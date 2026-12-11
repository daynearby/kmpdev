package com.example.template.core.ui.theme

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.node.DelegatableNode

/**
 * 作为替换点击指示器的内容
 */
object DarkPressIndication : IndicationNodeFactory {

    private val pressColor: Color = Color.Black

    override fun create(interactionSource: InteractionSource): DelegatableNode =
        DarkPressNode(interactionSource, pressColor)

    override fun hashCode(): Int = -1

    override fun equals(other: Any?) = other === this
}