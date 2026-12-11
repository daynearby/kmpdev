package com.example.template.player.core

import androidx.compose.runtime.Composable

/**
 * iOS 全屏副作用（首版降级实现）。
 *
 * 为什么不做强制旋转：
 * 1. 方向受宿主 ViewController 的 `supportedInterfaceOrientations` 约束，
 *    跨模块强制 `requestGeometryUpdate` 会与 iOS 壳的旋转策略冲突，
 *    表现为"退出全屏后方向错乱"；
 * 2. 首版全屏通过 commonMain 的布局铺满 + 隐藏控制层实现，视觉上已足够沉浸。
 *
 * 后续若需要真横屏：在 iosApp 壳暴露方向代理（supportedInterfaceOrientations），
 * 再在此处调用 `UIWindowScene.requestGeometryUpdate`，并在 onDispose 中还原。
 */
@Composable
actual fun PlayerFullscreenEffect(enabled: Boolean) {
    // iOS 侧无需额外副作用，布局层已完成铺满
    if (enabled) Unit
}
