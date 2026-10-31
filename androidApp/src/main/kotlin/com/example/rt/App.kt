package com.example.rt

import android.app.Application
import android.content.pm.ApplicationInfo
import com.example.kmpdev.app.di.rootModule
import com.example.kmpdev.core.cache.initMMKV
import com.example.kmpdev.core.logger.initLogStorage
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import java.io.File

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        // ① 日志（kermit + XLog，子目录隔离）必须在 Koin 解析 core 之前完成
        initLogStorage()
        // ② MMKV：必须在 startKoin 解析 CoreModule 的 defaultMMKV() 之前
        initMMKV(this)
        // ③ DI：app/core/shared/feature 全部模块已在 :app 的 rootModule 聚合
        startKoin {
            androidContext(this@App)
            modules(rootModule)
        }
    }

    private fun initLogStorage() {
        val isDebug = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        var logCacheDir = File(externalCacheDir, "logCache")

        if (!logCacheDir.mkdirs()) {
            logCacheDir = File(cacheDir, "logCache")
            logCacheDir.mkdirs()
        }

        initLogStorage(context = this, logDir = logCacheDir.absolutePath, isDebug = isDebug)
    }
}
