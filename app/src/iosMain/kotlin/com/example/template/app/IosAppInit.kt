package com.example.template.app

import com.example.template.app.di.rootModule
import com.example.template.core.cache.initMMKV
import com.example.template.core.logger.Slog
import com.example.template.core.logger.initLogStorage
import com.example.template.core.logger.isDebugBuild
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

private const val TAG = "IosAppInit"

private fun documentsDirectory(): String =
    (NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
        .firstOrNull() as? String)
        ?: error("无法获取 iOS Documents 目录，MMKV 初始化失败")

/**
 * iOS 侧的应用级 DI 装配（对应 Android 的 `setupAndroidApp`）。
 *
 * 初始化顺序与 Android 保持一致：
 * 1. 日志（kermit + XLog）
 * 2. MMKV（必须在 Koin 解析 CoreModule 的 `defaultMMKV()` 之前完成）
 * 3. Koin（`rootModule` 已聚合 app 参数 + core + domain + feature 模块）
 *
 * 幂等：由 Swift `iOSApp.swift#init` 调用，重复调用直接返回。
 *
 * 注意：函数名不能以 `init` 开头，否则 Kotlin/Native 导出到 Swift 时会被改名
 * （如 `initIosApp` → `doInitIosApp`），违背 Swift 的 init 家族命名规则。
 */
fun setupIosApp() {
    if (KoinPlatform.getKoinOrNull() != null) return

    val documentsDir = documentsDirectory()
    val isDebug = isDebugBuild()

    // ① 日志：iOS 侧内部自行管理文件路径，logDir 仅保持与 Android 签名一致
    initLogStorage(context = null, logDir = documentsDir, isDebug = isDebug)

    // ② MMKV：以 Documents 作为根目录，与 iOS 沙箱要求一致
    initMMKV(documentsDir)

    // ③ DI：app/core/domain/feature 全部模块已在 :app 的 rootModule 聚合
    startKoin {
        modules(rootModule)
    }

    Slog.i(TAG, "iOS 应用初始化完成（MMKV 根目录: $documentsDir, debug=$isDebug）")
}
