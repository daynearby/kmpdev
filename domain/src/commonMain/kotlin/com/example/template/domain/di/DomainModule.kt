package com.example.template.domain.di

import com.example.template.domain.network.CacheThenNetworkStrategy
import com.example.template.domain.repository.AuthApi
import com.example.template.domain.repository.HomeRepository
import com.example.template.domain.repository.UserRepository
import com.example.template.domain.usecase.GetFeedUseCase
import com.example.template.domain.usecase.GetUserUseCase
import com.example.template.domain.usecase.LoginUseCase
import com.example.template.domain.usecase.ReadUserUseCase
import com.example.template.domain.usecase.SaveUserUseCase
import org.koin.dsl.module

/**
 * 注册 domain 层通用 UseCase（factory：每次注入创建新实例）。
 *
 * 依赖来自其它模块、运行时由 Koin 解析：
 * - [UserRepository] / [AuthApi] 接口绑定在 :feature:user
 * - [HomeRepository] 接口绑定在 :feature:home
 * - [CacheThenNetworkStrategy] 实现单例在 core
 */
val domainModule = module {
    factory { GetUserUseCase(repository = get(), strategy = get()) }
    factory { LoginUseCase(strategy = get(), authApi = get()) }
    factory { SaveUserUseCase(repository = get()) }
    factory { ReadUserUseCase(repository = get()) }
    factory { GetFeedUseCase(strategy = get(), homeRepository = get()) }
}