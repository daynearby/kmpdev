package com.example.template.user.di

import com.example.template.core.cache.CacheManager
import com.example.template.core.network.auth.TokenRefresher
import com.example.template.domain.repository.AuthApi
import com.example.template.domain.repository.UserRepository
import com.example.template.user.data.AuthApiImpl
import com.example.template.user.data.UserRepositoryImpl
import com.example.template.user.domain.api.AuthApiKtorfit
import com.example.template.user.domain.api.UserApi
import com.example.template.user.domain.api.createAuthApiKtorfit
import com.example.template.user.domain.api.createUserApi
import com.example.template.user.domain.repository.TokenRefreshRepository
import com.example.template.user.domain.repository.createTokenRefreshRepository
import com.example.template.user.domain.usecase.TokenRefreshUseCase
import de.jensklingenberg.ktorfit.Ktorfit
import org.koin.dsl.module

val userModule = module {
    // ── token 刷新 ──
    single { get<Ktorfit>().createTokenRefreshRepository() }
    single<TokenRefresher> { TokenRefreshUseCase(get()) }

    // ── AuthApi：Ktorfit 接口 → 实现类（供 domain 的 LoginUseCase 使用）──
    single { get<Ktorfit>().createAuthApiKtorfit() }
    single<AuthApi> { AuthApiImpl(get()) }

    // ── UserApi ──
    single { get<Ktorfit>().createUserApi() }

    // ── ★ 绑定 domain 接口 → feature 实现 ──
    single<UserRepository> { UserRepositoryImpl(userApi = get(), cacheManager = get()) }
}