package com.example.template.player.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.template.core.logger.Slog

private const val TAG = "PlayerFullscreen"

/**
 * Android 全屏：真横屏 + 隐藏系统栏。
 *
 * 恢复策略：进入时记住宿主 Activity 原有 `requestedOrientation`，
 * 退出全屏或离开页面（onDispose）时原样写回，避免把 App 卡在横屏。
 */
@Composable
actual fun PlayerFullscreenEffect(enabled: Boolean) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val originalOrientation = remember(activity) { activity?.requestedOrientation }

    DisposableEffect(enabled) {
        val window = activity?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        Slog.d(TAG, "fullscreen=$enabled activity=${activity?.javaClass?.simpleName} original=$originalOrientation")

        if (enabled) {
            // 固定横屏而非 SENSOR_LANDSCAPE：模拟器/无传感器设备在 SENSOR 系列下可能不旋转
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            insetsController?.apply {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }

        onDispose {
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation =
                originalOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
}

/** Compose 的 LocalContext 可能是 ContextWrapper，逐层向上找到宿主 Activity */
private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
