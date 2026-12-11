package com.example.template.app.di

import com.example.template.core.app.RequestParams
import com.example.template.core.util.AppConfig
import com.example.template.home.di.homeModule
import com.example.template.domain.di.domainModule
import com.example.template.player.di.playerModule
import com.example.template.user.di.userModule
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * app 级装配参数：环境 BASE_URL 与请求头参数。
 *
 * 由原 Android 壳 appModule / iOS 壳 iosModule 上移至 :app，
 * 使各平台壳可以以「一行 modules(rootModule)」完成装配。
 */
val appParamsModule = module {
    single<String>(named(AppConfig.BASE_URL)) { "https://baidu.com/" }   /* 这里应直接区分开发/生产环境注入 */
    single { requestParams() }
}

/**
 * 根装配：聚合 core + domain + feature 全部模块。
 *
 * 各平台壳（:androidApp / :iosApp）只负责初始化顺序（日志 → MMKV）与
 * startKoin 的 platform 上下文，再 `modules(rootModule)` 一行接入。
 * 新增 feature 模块时，仅需在下方 [Module.plus] 链追加对应 module。
 */
val rootModule: List<Module> =
    appParamsModule + coreAssembly + domainModule + userModule + homeModule + playerModule

/**
 * core 的 per-platform 装配（coreModule + coreModuleAndroid/IOS）。
 * 由各平台 actual 提供，壳端无需再 import 各 core 模块。
 */
internal expect val coreAssembly: List<Module>

/**
 * 请求头参数：按构建变体 / 环境定制，Android 与 iOS 各自 actual 提供。
 */
internal expect fun requestParams(): RequestParams
