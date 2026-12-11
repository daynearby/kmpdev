package com.example.template.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * 图标全部用 Canvas 自绘：
 * 1. 不引入 material-icons-extended（当前工程未使用，避免包体与版本对齐成本）；
 * 2. 播放器图标需要在线宽/比例上与玻璃质感控制层匹配，自绘可控。
 */
private val GlyphSize = 24.dp

@Composable
internal fun PlayGlyph(modifier: Modifier = Modifier, color: Color = TextPrimary) {
    Canvas(modifier.size(GlyphSize)) {
        val path = Path().apply {
            moveTo(size.width * 0.31f, size.height * 0.14f)
            lineTo(size.width * 0.86f, size.height * 0.5f)
            lineTo(size.width * 0.31f, size.height * 0.86f)
            close()
        }
        drawPath(path = path, color = color)
    }
}

@Composable
internal fun PauseGlyph(modifier: Modifier = Modifier, color: Color = TextPrimary) {
    Canvas(modifier.size(GlyphSize)) {
        val barWidth = size.width * 0.17f
        val top = size.height * 0.14f
        val barHeight = size.height * 0.72f
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width * 0.30f - barWidth / 2f, top),
            size = Size(barWidth, barHeight),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width * 0.70f - barWidth / 2f, top),
            size = Size(barWidth, barHeight),
            cornerRadius = corner,
        )
    }
}

@Composable
internal fun BackGlyph(modifier: Modifier = Modifier, color: Color = TextPrimary) {
    Canvas(modifier.size(GlyphSize)) {
        val stroke = 2.dp.toPx()
        drawLine(
            color = color,
            start = Offset(size.width * 0.62f, size.height * 0.18f),
            end = Offset(size.width * 0.34f, size.height * 0.5f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.34f, size.height * 0.5f),
            end = Offset(size.width * 0.62f, size.height * 0.82f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

/** 全屏图标：四个直角；[exit] 为 true 时改为向内收的四个角 */
@Composable
internal fun FullscreenGlyph(
    exit: Boolean,
    modifier: Modifier = Modifier,
    color: Color = TextPrimary,
) {
    Canvas(modifier.size(GlyphSize)) {
        val stroke = 2.dp.toPx()
        val pad = size.minDimension * 0.16f
        val arm = size.minDimension * 0.24f
        val far = size.minDimension - pad

        if (exit) {
            // 向内收拢，形如"退出全屏"
            drawLine(color, Offset(pad, pad + arm), Offset(pad + arm, pad + arm), stroke, StrokeCap.Round)
            drawLine(color, Offset(pad + arm, pad + arm), Offset(pad + arm, pad), stroke, StrokeCap.Round)
            drawLine(color, Offset(far - arm, pad + arm), Offset(far, pad + arm), stroke, StrokeCap.Round)
            drawLine(color, Offset(far - arm, pad + arm), Offset(far - arm, pad), stroke, StrokeCap.Round)
            drawLine(color, Offset(pad, far - arm), Offset(pad + arm, far - arm), stroke, StrokeCap.Round)
            drawLine(color, Offset(pad + arm, far - arm), Offset(pad + arm, far), stroke, StrokeCap.Round)
            drawLine(color, Offset(far - arm, far - arm), Offset(far, far - arm), stroke, StrokeCap.Round)
            drawLine(color, Offset(far - arm, far - arm), Offset(far - arm, far), stroke, StrokeCap.Round)
        } else {
            // 向外张开，形如"进入全屏"
            drawLine(color, Offset(pad, pad + arm), Offset(pad, pad), stroke, StrokeCap.Round)
            drawLine(color, Offset(pad, pad), Offset(pad + arm, pad), stroke, StrokeCap.Round)
            drawLine(color, Offset(far - arm, pad), Offset(far, pad), stroke, StrokeCap.Round)
            drawLine(color, Offset(far, pad), Offset(far, pad + arm), stroke, StrokeCap.Round)
            drawLine(color, Offset(pad, far - arm), Offset(pad, far), stroke, StrokeCap.Round)
            drawLine(color, Offset(pad, far), Offset(pad + arm, far), stroke, StrokeCap.Round)
            drawLine(color, Offset(far - arm, far), Offset(far, far), stroke, StrokeCap.Round)
            drawLine(color, Offset(far, far), Offset(far, far - arm), stroke, StrokeCap.Round)
        }
    }
}

/** 重试图标：顺时针圆弧 + 箭头 */
@Composable
internal fun RetryGlyph(modifier: Modifier = Modifier, color: Color = TextPrimary) {
    Canvas(modifier.size(GlyphSize)) {
        val stroke = 2.dp.toPx()
        val inset = size.minDimension * 0.2f
        drawArc(
            color = color,
            startAngle = -55f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2f, size.height - inset * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        val head = Path().apply {
            moveTo(size.width * 0.74f, size.height * 0.06f)
            lineTo(size.width * 0.94f, size.height * 0.22f)
            lineTo(size.width * 0.70f, size.height * 0.33f)
            close()
        }
        drawPath(path = head, color = color)
    }
}

/** 错误警示：三角形描边 + 感叹号 */
@Composable
internal fun WarningGlyph(modifier: Modifier = Modifier, color: Color = ErrorRed) {
    Canvas(modifier.size(GlyphSize * 1.6f)) {
        val stroke = 2.dp.toPx()
        val triangle = Path().apply {
            moveTo(size.width * 0.5f, size.height * 0.1f)
            lineTo(size.width * 0.95f, size.height * 0.86f)
            lineTo(size.width * 0.05f, size.height * 0.86f)
            close()
        }
        drawPath(
            path = triangle,
            color = color,
            style = Stroke(width = stroke, join = StrokeJoin.Round),
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.5f, size.height * 0.4f),
            end = Offset(size.width * 0.5f, size.height * 0.62f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = color,
            radius = stroke * 0.85f,
            center = Offset(size.width * 0.5f, size.height * 0.74f),
        )
    }
}

/** 播放结束回放：圆形箭头 */
@Composable
internal fun ReplayGlyph(modifier: Modifier = Modifier, color: Color = TextPrimary) {
    Canvas(modifier.size(GlyphSize)) {
        val stroke = 2.dp.toPx()
        val inset = size.minDimension * 0.18f
        drawArc(
            color = color,
            startAngle = 140f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2f, size.height - inset * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        val head = Path().apply {
            moveTo(size.width * 0.14f, size.height * 0.34f)
            lineTo(size.width * 0.30f, size.height * 0.52f)
            lineTo(size.width * 0.40f, size.height * 0.30f)
            close()
        }
        drawPath(path = head, color = color)
    }
}
