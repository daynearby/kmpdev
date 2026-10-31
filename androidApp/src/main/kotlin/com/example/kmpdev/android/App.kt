package com.example.kmpdev.android

import android.app.Application
import com.example.kmpdev.app.setupAndroidApp

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        // 日志 → MMKV → Koin 的初始化顺序与 iOS 的 setupIosApp 保持一致
        setupAndroidApp(this)
    }
}
