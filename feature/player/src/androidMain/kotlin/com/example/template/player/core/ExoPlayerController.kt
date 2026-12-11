package com.example.template.player.core

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import com.example.template.core.logger.Slog
import com.example.template.player.model.MediaSource
import com.example.template.player.model.PlaybackState
import com.example.template.player.model.PlaybackStatus
import com.example.template.player.model.PlayerConfig
import com.example.template.player.model.PlayerError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "ExoPlayerController"

/** 播放中 250ms 刷新一次进度；暂停时降频到 1s，避免空转耗电 */
private const val PROGRESS_INTERVAL_PLAYING_MS = 250L
private const val PROGRESS_INTERVAL_IDLE_MS = 1_000L

/**
 * Android 播放内核：Media3 ExoPlayer。
 *
 * 只在 [Dispatchers.Main] 上操作播放器（ExoPlayer 要求单线程访问），
 * 对外只暴露 [VideoPlayerController] 的语义，UI 不接触任何 media3 类型。
 */
@androidx.annotation.OptIn(UnstableApi::class)
internal class ExoPlayerController(
    context: Context,
    private val config: PlayerConfig,
) : VideoPlayerController {

    internal val player: ExoPlayer = ExoPlayer.Builder(
        context.applicationContext,
        DefaultRenderersFactory(context.applicationContext)
            // 解码器初始化失败时允许回退到候选列表中的下一个解码器
            .setEnableDecoderFallback(true)
            .setMediaCodecSelector(EmulatorFriendlyCodecSelector),
    ).build()

    private val _state = MutableStateFlow(
        PlaybackState(speed = PlayerConfig.normalizeSpeed(config.initialSpeed)),
    )
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    override val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _bufferedMs = MutableStateFlow(0L)
    override val bufferedMs: StateFlow<Long> = _bufferedMs.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressJob: Job? = null

    private var currentSource: MediaSource? = null
    private var lastKnownPositionMs = 0L
    private var released = false

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_IDLE -> {
                    // 出错后也会回到 IDLE，此时保留 Error 状态由 UI 展示
                    if (_state.value.error == null) {
                        _state.update { it.copy(status = PlaybackStatus.Idle, isPlaying = false) }
                    }
                }

                Player.STATE_BUFFERING -> _state.update {
                    it.copy(status = PlaybackStatus.Buffering)
                }

                Player.STATE_READY -> {
                    val duration = player.duration.sanitizedDuration()
                    _state.update {
                        it.copy(status = PlaybackStatus.Ready, durationMs = duration, error = null)
                    }
                }

                Player.STATE_ENDED -> {
                    val duration = player.duration.sanitizedDuration()
                    if (duration > 0) _positionMs.value = duration
                    _state.update {
                        it.copy(
                            status = PlaybackStatus.Ended,
                            isPlaying = false,
                            durationMs = if (duration > 0) duration else it.durationMs,
                        )
                    }
                }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            _state.update { it.copy(speed = playbackParameters.speed) }
        }

        override fun onPlayerError(error: PlaybackException) {
            Slog.e(TAG, "播放失败：${error.errorCodeName}(${error.errorCode})", error)
            _state.update {
                it.copy(
                    status = PlaybackStatus.Error,
                    isPlaying = false,
                    error = error.toPlayerError(),
                )
            }
            progressJob?.cancel()
            progressJob = null
        }
    }

    init {
        player.addListener(listener)
        player.repeatMode = if (config.loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        player.setPlaybackSpeed(PlayerConfig.normalizeSpeed(config.initialSpeed))
    }

    override fun setSource(source: MediaSource, autoPlay: Boolean) {
        if (released) return
        if (currentSource?.url == source.url && _state.value.status.isControllable) {
            // 同一源重复设置（如重组）不重建 pipeline，避免画面闪黑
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

        val mediaItem = MediaItem.Builder()
            .setUri(source.url)
            .apply { source.mimeType?.let { setMimeType(it) } }
            .build()

        player.setMediaItem(mediaItem)
        player.playWhenReady = autoPlay
        player.prepare()
        startProgressLoop()
    }

    override fun play() {
        if (released || currentSource == null) return
        if (player.playbackState == Player.STATE_ENDED) {
            player.seekTo(0L)
            _positionMs.value = 0L
            lastKnownPositionMs = 0L
        }
        player.play()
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
        val duration = player.duration.sanitizedDuration()
        val target = if (duration > 0) {
            positionMs.coerceIn(0L, duration)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        player.seekTo(target)
        _positionMs.value = target
        lastKnownPositionMs = target
        if (_state.value.status == PlaybackStatus.Ended) {
            _state.update { it.copy(status = PlaybackStatus.Ready) }
        }
    }

    override fun setSpeed(speed: Float) {
        if (released) return
        val normalized = PlayerConfig.normalizeSpeed(speed)
        player.setPlaybackSpeed(normalized)
        _state.update { it.copy(speed = normalized) }
    }

    override fun retry() {
        if (released) return
        if (currentSource == null) return
        val resumeAt = lastKnownPositionMs
        _state.update {
            it.copy(status = PlaybackStatus.Buffering, error = null, isPlaying = false)
        }
        // 先定位再 prepare，保证断点续播；ExoPlayer 在 IDLE 态的 seek 会被 prepare 应用
        if (resumeAt > 0L) {
            player.seekTo(resumeAt)
            _positionMs.value = resumeAt
        }
        player.prepare()
        startProgressLoop()
    }

    override fun release() {
        if (released) return
        released = true
        progressJob?.cancel()
        progressJob = null
        scope.cancel()
        player.removeListener(listener)
        player.release()
    }

    private fun startProgressLoop() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive && !released) {
                syncProgress()
                delay(
                    if (player.isPlaying) PROGRESS_INTERVAL_PLAYING_MS else PROGRESS_INTERVAL_IDLE_MS,
                )
            }
        }
    }

    private fun syncProgress() {
        if (released) return
        val duration = player.duration.sanitizedDuration()
        val position = player.currentPosition.coerceAtLeast(0L)
        val buffered = player.bufferedPosition.coerceAtLeast(position)

        if (position != _positionMs.value) {
            _positionMs.value = position
            lastKnownPositionMs = position
        }
        if (buffered != _bufferedMs.value) {
            _bufferedMs.value = buffered
        }
        if (duration > 0L && duration != _state.value.durationMs) {
            _state.update { it.copy(durationMs = duration) }
        }
    }
}

/** C.TIME_UNSET（Long.MIN_VALUE + 1）与负值统一视为"时长未知" */
private fun Long.sanitizedDuration(): Long =
    if (this == C.TIME_UNSET || this <= 0L) 0L else this

/**
 * Media3 错误码归一化到 [PlayerError.Kind]：
 * 网络类可重试；4xx/5xx 与容器解析失败归为源问题；解码器问题不可重试。
 */
private fun PlaybackException.toPlayerError(): PlayerError = when (errorCode) {
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
    PlaybackException.ERROR_CODE_TIMEOUT,
    -> PlayerError.network()

    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
    PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
    -> PlayerError.source()

    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
    -> PlayerError.decode()

    else -> PlayerError.unknown()
}

/**
 * 解码器候选排序：模拟器自带的 c2.goldfish.* 在部分视频（如 H.264 High profile）
 * 的 MediaCodec configure 阶段会报 `config failed => CORRUPTED`，随后
 * `queueInputBuffer` 因 codec 已进入 error 状态直接失败。
 * 系统同时提供 AOSP 软解 c2.android.avc.decoder，这里把 goldfish 排到候选末尾让软解优先。
 *
 * 真机不存在 goldfish 解码器，命中 early-return，候选顺序与默认行为完全一致。
 */
@androidx.annotation.OptIn(UnstableApi::class)
private object EmulatorFriendlyCodecSelector : MediaCodecSelector {
    override fun getDecoderInfos(
        mimeType: String,
        requiresSecureDecoder: Boolean,
        requiresTunnelingDecoder: Boolean,
    ): List<MediaCodecInfo> {
        val infos = MediaCodecSelector.DEFAULT.getDecoderInfos(
            mimeType,
            requiresSecureDecoder,
            requiresTunnelingDecoder,
        )
        if (infos.none { it.name.contains("goldfish", ignoreCase = true) }) return infos
        // sortedBy 为稳定排序，非 goldfish 解码器之间保持原有性能顺序
        return infos.sortedBy { info ->
            if (info.name.contains("goldfish", ignoreCase = true)) 1 else 0
        }
    }
}
