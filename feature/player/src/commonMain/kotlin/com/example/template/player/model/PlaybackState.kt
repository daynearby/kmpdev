package com.example.template.player.model

/**
 * 低频播放状态（状态/时长/倍速/错误）。
 *
 * 与高频的 position / buffered 拆开，页面只订阅本状态，
 * 避免每 250ms 的位置刷新触发整页重组。
 */
data class PlaybackState(
    val status: PlaybackStatus = PlaybackStatus.Idle,
    val isPlaying: Boolean = false,
    val durationMs: Long = 0L,
    val speed: Float = 1f,
    val error: PlayerError? = null,
) {
    /** 时长未知时（直播 / 尚未解析）进度条需降级为不可拖拽 */
    val hasDuration: Boolean
        get() = durationMs > 0L

    val isLoading: Boolean
        get() = status == PlaybackStatus.Buffering || status == PlaybackStatus.Idle

    val canTogglePlay: Boolean
        get() = status.isControllable
}
