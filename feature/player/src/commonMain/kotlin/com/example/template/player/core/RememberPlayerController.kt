package com.example.template.player.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import com.example.template.core.logger.Slog
import com.example.template.player.model.MediaSource
import com.example.template.player.model.PlayerConfig

private const val TAG = "PlayerScreen"

/**
 * 页面级入口：创建内核 → 设置播放源 → 离开组合时释放。
 *
 * 释放放在 [DisposableEffect] 而非 `LaunchedEffect` 的 finally，
 * 因为组合异常退出时协程可能已被取消，`onDispose` 一定会走到。
 */
@Composable
fun rememberPlayerController(
    source: MediaSource,
    config: PlayerConfig = PlayerConfig.Default,
): VideoPlayerController {
    val controller = rememberVideoPlayerController(config)

    LaunchedEffect(controller, source) {
        Slog.d(TAG, "准备播放：${source.title.ifBlank { "未命名" }}")
        controller.setSource(source, autoPlay = config.autoPlay)
    }

    DisposableEffect(controller) {
        onDispose {
            Slog.d(TAG, "释放播放器")
            controller.release()
        }
    }

    return controller
}
