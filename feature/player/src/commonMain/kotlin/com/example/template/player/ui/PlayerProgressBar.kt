package com.example.template.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToLong

/**
 * 进度条：双层绘制（已缓冲 / 已播放）+ 拖拽浮标。
 *
 * 拖拽期间只更新本地 [dragFraction]，抬手才回调 seek，
 * 避免 seek 风暴以及内核位置回传导致的视觉回弹。
 * 订阅放在本组件内部，位置每 250ms 变化只重组进度条，不影响整页。
 */
@Composable
internal fun PlayerProgressBar(
    positionMs: StateFlow<Long>,
    bufferedMs: StateFlow<Long>,
    durationMs: Long,
    enabled: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onSeekingChange: (Boolean) -> Unit = {},
) {
    val position by positionMs.collectAsState()
    val buffered by bufferedMs.collectAsState()
    var dragFraction by remember { mutableStateOf<Float?>(null) }

    val duration = durationMs.coerceAtLeast(0L)
    val canSeek = enabled && duration > 0L
    val playedFraction = (dragFraction ?: if (duration > 0L) position.toFloat() / duration else 0f)
        .coerceIn(0f, 1f)
    val bufferedFraction = (if (duration > 0L) buffered.toFloat() / duration else 0f)
        .coerceIn(0f, 1f)
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .pointerInput(canSeek, duration) {
                if (!canSeek) return@pointerInput
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                    onSeek((fraction * duration).roundToLong())
                }
            }
            .pointerInput(canSeek, duration) {
                if (!canSeek) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                        onSeekingChange(true)
                    },
                    onDragEnd = {
                        dragFraction?.let { onSeek((it * duration).roundToLong()) }
                        dragFraction = null
                        onSeekingChange(false)
                    },
                    onDragCancel = {
                        dragFraction = null
                        onSeekingChange(false)
                    },
                    onHorizontalDrag = { change, _ ->
                        dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                    },
                )
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackHeight = 3.dp.toPx()
            val centerY = size.height / 2f
            val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            val trackTopLeft = Offset(0f, centerY - trackHeight / 2f)
            val trackSize = Size(size.width, trackHeight)
            val activeAlpha = if (enabled) 1f else 0.4f

            drawRoundRect(
                color = TrackIdle.copy(alpha = TrackIdle.alpha * activeAlpha),
                topLeft = trackTopLeft,
                size = trackSize,
                cornerRadius = corner,
            )

            if (bufferedFraction > 0f) {
                drawRoundRect(
                    color = TrackBuffered.copy(alpha = TrackBuffered.alpha * activeAlpha),
                    topLeft = trackTopLeft,
                    size = Size(size.width * bufferedFraction, trackHeight),
                    cornerRadius = corner,
                )
            }

            if (playedFraction > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(BrandBlue, BrandBlueLight),
                    ),
                    topLeft = trackTopLeft,
                    size = Size(size.width * playedFraction, trackHeight),
                    cornerRadius = corner,
                )
            }

            val dragging = dragFraction != null
            val thumbX = size.width * playedFraction
            val thumbRadius = if (dragging) 7.dp.toPx() else 4.5.dp.toPx()

            if (canSeek || dragging) {
                drawCircle(
                    color = BrandBlue.copy(alpha = 0.28f),
                    radius = thumbRadius * 2.2f,
                    center = Offset(thumbX, centerY),
                )
                drawCircle(
                    color = Color.White.copy(alpha = activeAlpha),
                    radius = thumbRadius,
                    center = Offset(thumbX, centerY),
                )
            }

            if (dragging) {
                val label = formatDuration((playedFraction * duration).roundToLong())
                val layout = textMeasurer.measure(
                    text = label,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
                val bubbleWidth = layout.size.width + 16.dp.toPx()
                val bubbleHeight = layout.size.height + 8.dp.toPx()
                val bubbleCenterX = thumbX.coerceIn(bubbleWidth / 2f, size.width - bubbleWidth / 2f)
                val bubbleTop = (centerY - thumbRadius - 10.dp.toPx() - bubbleHeight)
                    .coerceAtLeast(0f)

                drawRoundRect(
                    color = PlayerGlass,
                    topLeft = Offset(bubbleCenterX - bubbleWidth / 2f, bubbleTop),
                    size = Size(bubbleWidth, bubbleHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(
                        x = bubbleCenterX - layout.size.width / 2f,
                        y = bubbleTop + (bubbleHeight - layout.size.height) / 2f,
                    ),
                )
            }
        }
    }
}

/** 毫秒转 mm:ss，超过一小时自动补小时位 */
internal fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val mm = minutes.toString().padStart(2, '0')
    val ss = seconds.toString().padStart(2, '0')
    return if (hours > 0) "$hours:$mm:$ss" else "$mm:$ss"
}
