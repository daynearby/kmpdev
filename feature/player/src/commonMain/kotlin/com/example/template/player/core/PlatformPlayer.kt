package com.example.template.player.core

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.template.player.model.PlayerConfig

/**
 * 平台互操作入口：整个模块只有这三个 expect，其余代码全部共享。
 *
 * - [PlatformVideoSurface]：画面载体（Android 用 Media3 PlayerSurface，iOS 用 AVPlayerLayer）
 * - [PlayerFullscreenEffect]：全屏副作用（横屏、系统栏显隐），失败时平台侧自行降级
 * - [rememberVideoPlayerController]：创建并记住播放内核（Android 需要 Context，故为 Composable）
 */

/** 视频画面载体，尺寸由外部 [modifier] 决定 */
@Composable
expect fun PlatformVideoSurface(
    controller: VideoPlayerController,
    modifier: Modifier,
)

/**
 * 全屏副作用：enabled 为 true 时进入横屏沉浸，false 时恢复进入前的方向与系统栏。
 * 实现必须在离开组合时还原，避免把 App 卡在横屏。
 */
@Composable
expect fun PlayerFullscreenEffect(enabled: Boolean)

/** 创建并记住一个与组合生命周期一致的播放内核实例（不负责释放，由调用方 release） */
@Composable
expect fun rememberVideoPlayerController(config: PlayerConfig): VideoPlayerController
