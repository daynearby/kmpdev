package com.example.template.player.model

/**
 * 播放器生命周期状态。
 *
 * UI 只依赖该枚举做分支，不感知底层是 ExoPlayer 还是 AVPlayer：
 * - [Idle] 尚未准备媒体
 * - [Buffering] 首次准备中或播放中卡顿
 * - [Ready] 已就绪，可播放/暂停
 * - [Ended] 播放到结尾
 * - [Error] 播放失败，需展示 [PlayerError] 与重试入口
 */
enum class PlaybackStatus {
    Idle,
    Buffering,
    Ready,
    Ended,
    Error,
    ;

    /** 画面可以正常呈现的阶段（Buffering 时可能只有首帧或黑屏） */
    val canRender: Boolean
        get() = this == Buffering || this == Ready

    /** 是否允许下发播放控制指令 */
    val isControllable: Boolean
        get() = this == Ready || this == Ended
}
