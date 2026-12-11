package com.example.template.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.template.core.logger.Slog
import com.example.template.core.ui.theme.RTDarkPressTheme
import com.example.template.player.core.PlatformVideoSurface
import com.example.template.player.core.PlayerFullscreenEffect
import com.example.template.player.core.rememberPlayerController
import com.example.template.player.model.MediaSource
import com.example.template.player.model.PlaybackStatus
import com.example.template.player.model.PlayerConfig
import com.example.template.player.model.PlayerError
import kotlinx.coroutines.delay

/** 控制层无操作自动隐藏时长 */
private const val CONTROLS_AUTO_HIDE_MS = 3_000L

/**
 * 播放器页面：竖屏页面内播放 ↔ 横屏沉浸全屏。
 *
 * 职责边界：
 * - 只与 [com.example.template.player.core.VideoPlayerController] 交互，不接触播放内核；
 * - 全屏副作用交给 [PlayerFullscreenEffect]，页面只维护一个布尔值；
 * - 播放源与配置通过参数注入（默认取演示源），不强制依赖全局 Koin 上下文，
 *   便于本模块被其他 feature 直接复用；需要全局默认值时由调用方从 Koin 取。
 *
 * @param onBack 返回上一页，由导航层注入
 * @param source 播放源
 * @param config 播放行为配置
 */
@Composable
fun PlayerScreen(
    onBack: () -> Unit = {},
    source: MediaSource = MediaSource.Demo,
    config: PlayerConfig = PlayerConfig.Default,
) {
    RTDarkPressTheme {
        val controller = rememberPlayerController(source = source, config = config)
        val state by controller.state.collectAsState()

        var fullscreen by remember { mutableStateOf(false) }
        var controlsVisible by remember { mutableStateOf(true) }
        var speedPanelVisible by remember { mutableStateOf(false) }
        var seeking by remember { mutableStateOf(false) }

        PlayerFullscreenEffect(enabled = fullscreen)

        // 播放中且无交互时自动隐藏控制层
        LaunchedEffect(controlsVisible, state.isPlaying, speedPanelVisible, seeking) {
            if (controlsVisible && state.isPlaying && !speedPanelVisible && !seeking) {
                delay(CONTROLS_AUTO_HIDE_MS)
                controlsVisible = false
            }
        }

        // 播放结束或出错时强制唤出控制层，避免用户无从操作
        LaunchedEffect(state.status) {
            if (state.status == PlaybackStatus.Ended || state.status == PlaybackStatus.Error) {
                controlsVisible = true
            }
        }

        Box(modifier = Modifier.fillMaxSize().background(PlayerBlack)) {
            // 1. 视频画面：竖屏按 16:9 居中，全屏铺满
            val surfaceModifier = if (fullscreen) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .align(Alignment.Center)
            }
            PlatformVideoSurface(controller = controller, modifier = surfaceModifier)

            // 2. 手势层：单击切换控制层，双击切换全屏
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(speedPanelVisible) {
                        detectTapGestures(
                            onTap = {
                                if (speedPanelVisible) {
                                    speedPanelVisible = false
                                } else {
                                    controlsVisible = !controlsVisible
                                }
                            },
                            onDoubleTap = {
                                speedPanelVisible = false
                                fullscreen = !fullscreen
                                controlsVisible = true
                            },
                        )
                    },
            )

            // 3. 错误蒙层（位于顶栏之下，保证返回键始终可点）
            state.error?.let { error ->
                PlayerErrorOverlay(
                    error = error,
                    onRetry = { controller.retry() },
                )
            }

            // 4. 首次准备 / 卡顿缓冲指示
            if (state.isLoading && state.error == null) {
                CircularProgressIndicator(
                    color = BrandBlueLight,
                    strokeWidth = 2.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(40.dp),
                )
            }

            // 5. 顶部返回栏（全屏沉浸时隐藏）
            if (!fullscreen) {
                AnimatedVisibility(
                    visible = controlsVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    PlayerTopBar(title = source.title, onBack = onBack)
                }
            }

            // 6. 中央播放按钮：播放中不遮挡画面
            AnimatedVisibility(
                visible = controlsVisible &&
                    !state.isPlaying &&
                    !state.isLoading &&
                    state.status != PlaybackStatus.Error,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center),
            ) {
                PlayerCenterPlayButton(
                    ended = state.status == PlaybackStatus.Ended,
                    onClick = { controller.play() },
                )
            }

            // 7. 底部控制层
            AnimatedVisibility(
                visible = controlsVisible && state.error == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                PlayerBottomBar(
                    controller = controller,
                    state = state,
                    fullscreen = fullscreen,
                    onToggleFullscreen = {
                        Slog.d("PlayerScreen", "点击全屏按钮，切到 fullscreen=${!fullscreen}")
                        fullscreen = !fullscreen
                        controlsVisible = true
                    },
                    onSpeedClick = { speedPanelVisible = !speedPanelVisible },
                    onSeekingChange = { seeking = it },
                )
            }

            // 8. 倍速面板
            SpeedPanel(
                visible = speedPanelVisible,
                currentSpeed = state.speed,
                onSelect = { speed ->
                    controller.setSpeed(speed)
                    speedPanelVisible = false
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 108.dp),
            )
        }
    }
}

/** 错误态：压暗画面 + 警示图标 + 文案 + 重试（不可重试的错误不展示按钮） */
@Composable
private fun PlayerErrorOverlay(
    error: PlayerError,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        WarningGlyph()
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = when (error.kind) {
                PlayerError.Kind.Network -> "网络连接异常"
                PlayerError.Kind.Source -> "视频暂不可用"
                PlayerError.Kind.Decode -> "解码失败"
                PlayerError.Kind.Unknown -> "播放出错了"
            },
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = error.message,
            color = TextTertiary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
        if (error.retryable) {
            Spacer(modifier = Modifier.height(20.dp))
            OutlinedRetryButton(onClick = onRetry)
        }
    }
}

@Composable
private fun OutlinedRetryButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, BrandBlueLight.copy(alpha = 0.6f), RoundedCornerShape(50))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RetryGlyph(modifier = Modifier.size(16.dp), color = BrandBlueLight)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "重试",
            color = BrandBlueLight,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
