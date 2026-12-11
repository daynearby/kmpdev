package com.example.template.app

import android.app.Application
import android.content.pm.ApplicationInfo
import com.example.template.app.di.rootModule
import com.example.template.core.cache.initMMKV
import com.example.template.core.logger.Slog
import com.example.template.core.logger.initLogStorage
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform
import java.io.File

private const val TAG = "AndroidAppInit"

/**
 * Android 侧的应用级 DI 装配（与 iOS 的 [setupIosApp] 对称）。
 *
 * 初始化顺序与 iOS 保持一致：
 * 1. 日志（kermit + XLog）
 * 2. MMKV（必须在 Koin 解析 CoreModule 的 `defaultMMKV()` 之前完成）
 * 3. Koin（注册 app 级参数 + core/domain/feature 全部模块）
 *
 * 幂等：重复调用直接返回。
 */
fun setupAndroidApp(application: Application) {
    if (KoinPlatform.getKoinOrNull() != null) return

    val isDebug = (application.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    var logCacheDir = File(application.externalCacheDir, "logCache")
    if (!logCacheDir.mkdirs()) {
        logCacheDir = File(application.cacheDir, "logCache")
        logCacheDir.mkdirs()
    }

    // ① 日志（kermit + XLog，子目录隔离）必须在 Koin 解析 core 之前完成
    initLogStorage(context = application, logDir = logCacheDir.absolutePath, isDebug = isDebug)

    // ② MMKV：必须在 startKoin 解析 CoreModule 的 defaultMMKV() 之前
    initMMKV(application)

    // ③ DI：app/core/domain/feature 全部模块已在 :app 的 rootModule 聚合
    startKoin {
        androidContext(application)
        modules(rootModule)
    }

    Slog.i(TAG, "Android 应用初始化完成（日志目录: ${logCacheDir.absolutePath}, debug=$isDebug）")
}
