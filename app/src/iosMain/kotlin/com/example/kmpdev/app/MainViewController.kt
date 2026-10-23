package com.example.kmpdev.app

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/**
 * iOS UI 入口，由 Swift 侧 `ContentView.swift` 调用。
 * 进入 Compose 前先完成 MMKV / Koin 等应用级初始化。
 */
fun MainViewController(): UIViewController {
    initIosApp()
    return ComposeUIViewController { App() }
}
