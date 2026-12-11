package com.example.template.player.core

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.PlayerSurface
import com.example.template.player.model.PlayerConfig

/**
 * Android 画面载体：直接使用 Media3 官方 Compose 版 [PlayerSurface]，
 * 只渲染画面，不启用内置控制器（控制层完全由 commonMain 自绘）。
 *
 * 使用默认的 SurfaceView（零拷贝、功耗更低）。模拟器上曾出现的解码失败
 * 已定位为 goldfish 解码器问题，与 Surface 类型无关（见 ExoPlayerController 的解码器排序）。
 */
@Composable
@androidx.annotation.OptIn(UnstableApi::class)
actual fun PlatformVideoSurface(
    controller: VideoPlayerController,
    modifier: Modifier,
) {
    val exoPlayer = (controller as? ExoPlayerController)?.player ?: return
    PlayerSurface(
        player = exoPlayer,
        modifier = modifier.background(Color.Black),
    )
}

/** ExoPlayer 需要 Context，因此工厂做成 Composable，从 LocalContext 取宿主 */
@Composable
actual fun rememberVideoPlayerController(config: PlayerConfig): VideoPlayerController {
    val context = LocalContext.current
    return remember(config) { ExoPlayerController(context, config) }
}
