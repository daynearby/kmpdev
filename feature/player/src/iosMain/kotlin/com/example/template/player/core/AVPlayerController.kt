package com.example.template.player.core

import com.example.template.core.logger.Slog
import com.example.template.player.model.MediaSource
import com.example.template.player.model.PlaybackState
import com.example.template.player.model.PlaybackStatus
import com.example.template.player.model.PlayerConfig
import com.example.template.player.model.PlayerError
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.AVFoundation.AVPlayerItemFailedToPlayToEndTimeNotification
import platform.AVFoundation.AVPlayerItemStatusFailed
import platform.AVFoundation.AVPlayerItemStatusReadyToPlay
import platform.AVFoundation.AVPlayerItemStatusUnknown
import platform.AVFoundation.AVPlayerTimeControlStatusPlaying
import platform.AVFoundation.AVPlayerTimeControlStatusWaitingToPlayAtSpecifiedRate
import platform.AVFoundation.CMTimeRangeValue
import platform.AVFoundation.addPeriodicTimeObserverForInterval
import platform.AVFoundation.currentItem
import platform.AVFoundation.duration
import platform.AVFoundation.error
import platform.AVFoundation.loadedTimeRanges
import platform.AVFoundation.pause
import platform.AVFoundation.rate
import platform.AVFoundation.removeTimeObserver
import platform.AVFoundation.replaceCurrentItemWithPlayerItem
import platform.AVFoundation.seekToTime
import platform.AVFoundation.status
import platform.AVFoundation.timeControlStatus
import platform.CoreMedia.CMTime
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMake
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.CoreMedia.CMTimeRangeGetEnd
import platform.Foundation.NSError
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.Foundation.NSValue
import platform.darwin.dispatch_get_main_queue

private const val TAG = "AVPlayerController"

/** 与 Android 侧对齐：250ms 一次时间观察，保证进度条刷新节奏一致 */
private const val TIME_OBSERVER_INTERVAL = 4L // 1/4 秒

/**
 * iOS 播放内核：AVPlayer。
 *
 * 状态采集采用「周期性时间观察者 + Item 通知」而非 KVO：
 * KVO 的 keyPath 绑定在 Kotlin/Native 侧不稳定，轮询方式对 status / error /
 * timeControlStatus 的读取更可控，且天然在主队列回调。
 *
 * 注意：时间观察者与通知监听必须在 [release] 中移除，
 * 否则 AVPlayer 会持有旧页面闭包造成泄漏。
 */
@OptIn(ExperimentalForeignApi::class)
internal class AVPlayerController(
    private val config: PlayerConfig,
) : VideoPlayerController {

    internal val player = AVPlayer()

    private val _state = MutableStateFlow(
        PlaybackState(speed = PlayerConfig.normalizeSpeed(config.initialSpeed)),
    )
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    override val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _bufferedMs = MutableStateFlow(0L)
    override val bufferedMs: StateFlow<Long> = _bufferedMs.asStateFlow()

    private var currentSource: MediaSource? = null
    private var lastKnownPositionMs = 0L
    private var playbackSpeed = PlayerConfig.normalizeSpeed(config.initialSpeed)
    private var released = false

    private var timeObserver: Any? = null
    private var endObserver: Any? = null
    private var failedObserver: Any? = null

    init {
        player.rate = 0f
        installTimeObserver()
        observeItemNotifications()
    }

    override fun setSource(source: MediaSource, autoPlay: Boolean) {
        if (released) return
        if (currentSource?.url == source.url && _state.value.status.isControllable) {
            if (autoPlay) play()
            return
        }

        currentSource = source
        lastKnownPositionMs = 0L
        _positionMs.value = 0L
        _bufferedMs.value = 0L
        _state.update {
            it.copy(
                status = PlaybackStatus.Buffering,
                isPlaying = false,
                durationMs = 0L,
                error = null,
            )
        }

        val url = NSURL.URLWithString(source.url)
        if (url == null) {
            Slog.e(TAG, "非法播放地址")
            _state.update {
                it.copy(status = PlaybackStatus.Error, error = PlayerError.source("视频地址无效"))
            }
            return
        }

        playbackSpeed = PlayerConfig.normalizeSpeed(config.initialSpeed)
        player.replaceCurrentItemWithPlayerItem(AVPlayerItem(uRL = url))
        player.rate = if (autoPlay) playbackSpeed else 0f
    }

    override fun play() {
        if (released || currentSource == null) return
        if (_state.value.status == PlaybackStatus.Ended) {
            player.seekToTime(CMTimeMakeWithSeconds(0.0, 600)) { _ -> }
            _positionMs.value = 0L
            lastKnownPositionMs = 0L
            _state.update { it.copy(status = PlaybackStatus.Ready) }
        }
        player.rate = playbackSpeed
    }

    override fun pause() {
        if (released) return
        player.pause()
    }

    override fun togglePlayPause() {
        if (_state.value.isPlaying) pause() else play()
    }

    override fun seekTo(positionMs: Long) {
        if (released) return
        val duration = _state.value.durationMs
        val target = if (duration > 0L) {
            positionMs.coerceIn(0L, duration)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        player.seekToTime(CMTimeMakeWithSeconds(target / 1000.0, 600)) { _ -> }
        _positionMs.value = target
        lastKnownPositionMs = target
        if (_state.value.status == PlaybackStatus.Ended) {
            _state.update { it.copy(status = PlaybackStatus.Ready) }
        }
    }

    override fun setSpeed(speed: Float) {
        if (released) return
        playbackSpeed = PlayerConfig.normalizeSpeed(speed)
        if (_state.value.isPlaying) player.rate = playbackSpeed
        _state.update { it.copy(speed = playbackSpeed) }
    }

    override fun retry() {
        if (released) return
        val source = currentSource ?: return
        val url = NSURL.URLWithString(source.url) ?: return
        val resumeAt = lastKnownPositionMs

        _state.update {
            it.copy(status = PlaybackStatus.Buffering, error = null, isPlaying = false)
        }
        player.replaceCurrentItemWithPlayerItem(AVPlayerItem(uRL = url))
        if (resumeAt > 0L) {
            player.seekToTime(CMTimeMakeWithSeconds(resumeAt / 1000.0, 600)) { _ -> }
            _positionMs.value = resumeAt
        }
        player.rate = playbackSpeed
    }

    override fun release() {
        if (released) return
        released = true

        timeObserver?.let { player.removeTimeObserver(it) }
        timeObserver = null

        val center = NSNotificationCenter.defaultCenter
        endObserver?.let { center.removeObserver(it) }
        failedObserver?.let { center.removeObserver(it) }
        endObserver = null
        failedObserver = null

        player.pause()
        player.replaceCurrentItemWithPlayerItem(null)
    }

    private fun installTimeObserver() {
        timeObserver = player.addPeriodicTimeObserverForInterval(
            CMTimeMake(TIME_OBSERVER_INTERVAL, 4),
            dispatch_get_main_queue(),
        ) { time ->
            if (!released) syncFromPlayer(time)
        }
    }

    private fun observeItemNotifications() {
        val center = NSNotificationCenter.defaultCenter

        endObserver = center.addObserverForName(
            name = AVPlayerItemDidPlayToEndTimeNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue,
        ) { _ ->
            if (released) {
                // 已释放页面不再处理，避免闭包持有旧状态
            } else if (config.loop) {
                player.seekToTime(CMTimeMakeWithSeconds(0.0, 600)) { _ -> }
                player.rate = playbackSpeed
            } else {
                _state.update { it.copy(status = PlaybackStatus.Ended, isPlaying = false) }
            }
        }

        failedObserver = center.addObserverForName(
            name = AVPlayerItemFailedToPlayToEndTimeNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue,
        ) { _ ->
            if (!released) {
                val error = player.currentItem?.error.toPlayerError()
                Slog.e(TAG, "播放失败：${error.message}")
                _state.update {
                    it.copy(status = PlaybackStatus.Error, isPlaying = false, error = error)
                }
            }
        }
    }

    private fun syncFromPlayer(time: CValue<CMTime>) {
        val seconds = CMTimeGetSeconds(time)
        if (!seconds.isNaN() && seconds >= 0.0) {
            val position = (seconds * 1000).toLong()
            if (position != _positionMs.value) {
                _positionMs.value = position
                if (_state.value.isPlaying) lastKnownPositionMs = position
            }
        }

        val item = player.currentItem ?: return
        val durationSeconds = CMTimeGetSeconds(item.duration)
        val duration = if (durationSeconds.isNaN() || durationSeconds <= 0.0) {
            0L
        } else {
            (durationSeconds * 1000).toLong()
        }

        val timeControlStatus = player.timeControlStatus
        val isPlaying = timeControlStatus == AVPlayerTimeControlStatusPlaying
        val isWaiting = timeControlStatus == AVPlayerTimeControlStatusWaitingToPlayAtSpecifiedRate

        val status = when {
            item.status == AVPlayerItemStatusFailed -> PlaybackStatus.Error
            item.status == AVPlayerItemStatusUnknown -> PlaybackStatus.Buffering
            _state.value.status == PlaybackStatus.Ended -> PlaybackStatus.Ended
            isWaiting -> PlaybackStatus.Buffering
            item.status == AVPlayerItemStatusReadyToPlay -> PlaybackStatus.Ready
            else -> PlaybackStatus.Buffering
        }

        val buffered = readBufferedMs(item, _positionMs.value)
        if (buffered != _bufferedMs.value) {
            _bufferedMs.value = buffered
        }

        _state.update {
            it.copy(
                status = status,
                isPlaying = isPlaying,
                durationMs = if (duration > 0L) duration else it.durationMs,
                error = if (status == PlaybackStatus.Error) {
                    item.error.toPlayerError()
                } else {
                    null
                },
            )
        }
    }

    /**
     * 读取 loadedTimeRanges 最后一段的末尾，作为"已缓冲"位置。
     *
     * 注意：NSValue.CMTimeRangeValue 由 platform.AVFoundation 导出（不在 CoreMedia）。
     * 首帧前 loadedTimeRanges 为空属正常情况，直接回退当前播放位置，不产生日志噪音。
     */
    private fun readBufferedMs(item: AVPlayerItem, positionMs: Long): Long {
        val lastRange = item.loadedTimeRanges.lastOrNull() as? NSValue ?: return positionMs
        val endSeconds = CMTimeGetSeconds(CMTimeRangeGetEnd(lastRange.CMTimeRangeValue))
        if (endSeconds.isNaN() || endSeconds <= 0.0) return positionMs
        return (endSeconds * 1000).toLong().coerceAtLeast(positionMs)
    }
}

/**
 * NSError → 统一错误模型：
 * NSURLErrorDomain 归为网络问题（可重试），其余按源问题处理。
 */
private fun NSError?.toPlayerError(): PlayerError {
    if (this == null) return PlayerError.unknown()
    return if (domain?.contains("NSURLError") == true) {
        PlayerError.network()
    } else {
        PlayerError.source(localizedDescription)
    }
}
