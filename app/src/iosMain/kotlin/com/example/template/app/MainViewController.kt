package com.example.template.app

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/**
 * iOS UI 入口，由 Swift 侧 `ContentView.swift` 调用。
 *
 * 应用级初始化（日志 / MMKV / Koin）已在 Swift 的 `iOSApp.swift#init`
 * 中通过 `IosAppInitKt.setupIosApp()` 完成，这里只负责创建 Compose 控制器。
 */
fun MainViewController(): UIViewController =
    ComposeUIViewController { App() }
