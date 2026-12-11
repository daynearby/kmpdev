package com.example.template.player.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.UIKitView
import com.example.template.player.model.PlayerConfig
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import platform.AVFoundation.AVLayerVideoGravityResizeAspect
import platform.AVFoundation.AVPlayerLayer
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGRectZero
import platform.UIKit.UIView

/**
 * iOS 画面载体：UIView 容器 + AVPlayerLayer。
 *
 * 说明：Compose Multiplatform 1.11 的 [UIKitView] 已移除 `onResize` 参数，
 * 因此改为在 Compose 侧用 [onGloballyPositioned] 拿布局尺寸，
 * 换算成 point（1dp ≈ 1pt）后写入 layer.frame，
 * 避免子类化 UIView 重写 layoutSubviews（需 @ExportObjCClass，复杂度更高）。
 */
@Composable
@OptIn(ExperimentalForeignApi::class)
actual fun PlatformVideoSurface(
    controller: VideoPlayerController,
    modifier: Modifier,
) {
    val avPlayer = (controller as? AVPlayerController)?.player ?: return
    val holder = remember { SurfaceHolder() }
    val density = LocalDensity.current

    UIKitView(
        factory = {
            val container = UIView(frame = CGRectZero.readValue())
            val playerLayer = AVPlayerLayer()
            playerLayer.player = avPlayer
            playerLayer.videoGravity = AVLayerVideoGravityResizeAspect
            container.layer.addSublayer(playerLayer)
            holder.container = container
            holder.layer = playerLayer
            container
        },
        modifier = modifier.onGloballyPositioned { coordinates ->
            val widthPt = with(density) { coordinates.size.width.toDp().value.toDouble() }
            val heightPt = with(density) { coordinates.size.height.toDp().value.toDouble() }
            holder.layer?.frame = CGRectMake(0.0, 0.0, widthPt, heightPt)
        },
        update = { _ ->
            // 播放内核可能被重建，update 中确保 layer 始终指向当前 player
            holder.layer?.player = avPlayer
        },
        onRelease = { _ ->
            holder.layer?.player = null
            holder.layer = null
            holder.container = null
        },
    )
}

/** 跨 factory / update / onRelease 共享的平台对象引用 */
private class SurfaceHolder {
    var container: UIView? = null
    var layer: AVPlayerLayer? = null
}

/** AVPlayer 无需 Context，直接按配置创建 */
@Composable
actual fun rememberVideoPlayerController(config: PlayerConfig): VideoPlayerController =
    remember(config) { AVPlayerController(config) }
