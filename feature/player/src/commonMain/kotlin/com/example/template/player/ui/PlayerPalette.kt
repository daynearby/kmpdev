package com.example.template.player.ui

import androidx.compose.ui.graphics.Color

/**
 * 播放器专用配色：影院级深色 + 玻璃质感。
 *
 * 不复用业务主题的 surface 色，因为视频页需要绝对中性的黑与高对比白，
 * 任何带色相的表面都会影响观看时的色彩判断。
 */
internal val PlayerBlack = Color(0xFF000000)
internal val PlayerScrim = Color(0xCC0B0F14)
internal val PlayerGlass = Color(0xF20B0F14)
internal val PlayerGlassBorder = Color(0x1AFFFFFF)

internal val BrandBlue = Color(0xFF1E88E5)
internal val BrandBlueLight = Color(0xFF64B5F6)

internal val TextPrimary = Color(0xFFFFFFFF)
internal val TextSecondary = Color(0xFFB3FFFFFF)
internal val TextTertiary = Color(0x66FFFFFF)

internal val TrackIdle = Color(0x33FFFFFF)
internal val TrackBuffered = Color(0x59FFFFFF)

internal val ErrorRed = Color(0xFFE53935)
