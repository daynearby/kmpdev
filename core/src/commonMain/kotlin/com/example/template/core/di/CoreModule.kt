package com.example.template.core.di

import com.ctrip.flight.mmkv.defaultMMKV
import com.example.template.core.app.AppVersion
import com.example.template.core.cache.CacheManager
import com.example.template.core.cache.MMKVCacheManagerImpl
import com.example.template.core.database.CoreDatabase
import com.example.template.core.database.DatabaseDriverFactory
import com.example.template.core.network.CacheThenNetworkStrategyImpl
import com.example.template.core.network.auth.AuthCoordinator
import com.example.template.core.network.auth.AuthRetryHandler
import com.example.template.core.network.auth.TokenManager
import com.example.template.core.network.auth.TokenManagerImpl
import com.example.template.core.network.auth.TokenRefreshManager
import com.example.template.core.network.createHttpClient
import com.example.template.core.network.createKtorfit
import com.example.template.core.util.AppConfig
import com.example.template.domain.network.CacheThenNetworkStrategy
import org.koin.core.qualifier.named
import org.koin.dsl.module

val coreModule = module {
    //缓存
    single { defaultMMKV() }
    single<CacheManager> { MMKVCacheManagerImpl(get(), get<AppVersion>().versionCode) }
    //single { CacheEvictionScheduler(get(), get()) }

    // ── HttpClient（安装了 HttpCachePlugin、HttpRequestRetry、HttpAuthInterceptor）──
    single { createHttpClient(cacheManager = get(), tokenManager = get(), get()) }

    // ── Ktorfit（类型安全 API）──
    single {
        createKtorfit(
            get(),
            get<String>(named(AppConfig.BASE_URL)),
        )
    }

    // ── 缓存策略（单例，所有 Repository 共享）：domain 端口的实现 ──
    single<CacheThenNetworkStrategy> { CacheThenNetworkStrategyImpl(get(), get()) }

    // ── Auth ──
    single<TokenManager> { TokenManagerImpl(get()) }
    single { AuthCoordinator(get()) }
    single { TokenRefreshManager(get(), get()) }   // token刷新
    single { AuthRetryHandler(get(), get()) }      // 401→刷新→重试 完整链路

    // ── 数据库（SQLDelight）：驱动由平台模块提供，建库时自动执行 .sq 中的 CREATE TABLE ──
    single { CoreDatabase(get<DatabaseDriverFactory>().createDriver()) }
    single { get<CoreDatabase>().noteQueries }
}