package com.example.template.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.template.player.core.VideoPlayerController
import com.example.template.player.model.PlaybackState
import com.example.template.player.model.PlaybackStatus
import com.example.template.player.model.PlayerConfig
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs

/** 顶部导航：返回 + 标题，背景透明渐变，随控制层一起显隐 */
@Composable
internal fun PlayerTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xCC000000), Color.Transparent),
                ),
            )
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerIconButton(onClick = onBack) { BackGlyph() }
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        // 右侧对称留白，保证标题视觉居中
        Spacer(modifier = Modifier.size(48.dp))
    }
}

/** 中央播放按钮：暂停/结束时出现，按压缩放反馈 */
@Composable
internal fun PlayerCenterPlayButton(
    ended: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        label = "playerCenterButtonScale",
    )

    Box(
        modifier = modifier
            .size(68.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(Color(0xB3000000), CircleShape)
            .border(1.dp, PlayerGlassBorder, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (ended) {
            ReplayGlyph(modifier = Modifier.size(28.dp))
        } else {
            PlayGlyph(modifier = Modifier.size(28.dp))
        }
    }
}

/** 底部控制层：进度条 + 时间 + 倍速 + 全屏 */
@Composable
internal fun PlayerBottomBar(
    controller: VideoPlayerController,
    state: PlaybackState,
    fullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    onSpeedClick: () -> Unit,
    onSeekingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0xB3000000), Color(0xF2000000)),
                ),
            )
            .navigationBarsPadding()
            .padding(horizontal = if (fullscreen) 24.dp else 16.dp)
            .padding(top = 32.dp, bottom = 12.dp),
    ) {
        PlayerProgressBar(
            positionMs = controller.positionMs,
            bufferedMs = controller.bufferedMs,
            durationMs = state.durationMs,
            enabled = state.hasDuration && state.status != PlaybackStatus.Error,
            onSeek = controller::seekTo,
            onSeekingChange = onSeekingChange,
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayerTimeLabel(positionMs = controller.positionMs, durationMs = state.durationMs)
            Spacer(modifier = Modifier.weight(1f))
            SpeedPill(speed = state.speed, onClick = onSpeedClick)
            Spacer(modifier = Modifier.width(4.dp))
            PlayerIconButton(onClick = onToggleFullscreen) {
                FullscreenGlyph(exit = fullscreen)
            }
        }
    }
}

/** 时间单独订阅高频位置流，避免整条控制栏每 250ms 重组 */
@Composable
private fun PlayerTimeLabel(
    positionMs: StateFlow<Long>,
    durationMs: Long,
) {
    val position by positionMs.collectAsState()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = formatDuration(position),
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
        )
        Text(
            text = " / ${formatDuration(durationMs)}",
            color = TextTertiary,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun SpeedPill(speed: Float, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x1FFFFFFF))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = "${speed}x",
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** 倍速面板：玻璃卡片自底部滑入，选中项用品牌蓝竖条标记 */
@Composable
internal fun SpeedPanel(
    visible: Boolean,
    currentSpeed: Float,
    onSelect: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(PlayerGlass)
                .border(1.dp, PlayerGlassBorder, RoundedCornerShape(18.dp))
                .padding(vertical = 6.dp),
        ) {
            Text(
                text = "倍速播放",
                color = TextTertiary,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 6.dp),
            )
            PlayerConfig.SpeedOptions.forEach { speed ->
                SpeedRow(
                    speed = speed,
                    selected = abs(speed - currentSpeed) < 0.01f,
                    onClick = { onSelect(speed) },
                )
            }
        }
    }
}

@Composable
private fun SpeedRow(
    speed: Float,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) BrandBlue else Color.Transparent),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "${speed}x",
            color = if (selected) BrandBlueLight else TextSecondary,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Text(text = "✓", color = BrandBlueLight, fontSize = 14.sp)
        }
    }
}

/** 48dp 最小点击热区的图标按钮，去掉水波纹以保持沉浸感 */
@Composable
private fun PlayerIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
