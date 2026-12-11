package com.example.template.player.core

import com.example.template.player.model.MediaSource
import com.example.template.player.model.PlaybackState
import kotlinx.coroutines.flow.StateFlow

/**
 * 跨平台播放控制接口：UI 唯一依赖的播放能力入口。
 *
 * 设计取舍：
 * - 用 interface 而非 `expect class`，避免构造签名被钉死在公共 ABI 上；
 *   后续增加 DRM、字幕、播放列表时只扩展接口，不破坏已有实现。
 * - 高频数据（进度/缓冲）与低频数据（状态/时长/倍速）分成三条流，
 *   进度条单独订阅，避免整页按 250ms 重组。
 *
 * 线程约定：所有方法都应在主线程调用（Android ExoPlayer 本身要求，
 * iOS AVPlayer 亦在主队列操作），实现内部自行切线程。
 */
interface VideoPlayerController {

    /** 低频状态：status / duration / speed / error / isPlaying */
    val state: StateFlow<PlaybackState>

    /** 当前播放位置（毫秒），播放中约 250ms 刷新一次 */
    val positionMs: StateFlow<Long>

    /** 已缓冲位置（毫秒），用于进度条第二层指示 */
    val bufferedMs: StateFlow<Long>

    /** 设置播放源；重复设置同一源由实现方做幂等处理 */
    fun setSource(source: MediaSource, autoPlay: Boolean = true)

    fun play()

    fun pause()

    fun togglePlayPause()

    /** 定位到指定位置，实现方需自行做 [0, duration] 收敛 */
    fun seekTo(positionMs: Long)

    /** 切换倍速，非法值由实现方归一化 */
    fun setSpeed(speed: Float)

    /** 错误后原地重试，恢复到出错前的播放位置 */
    fun retry()

    /** 释放底层资源，必须幂等；离开页面时调用 */
    fun release()
}
