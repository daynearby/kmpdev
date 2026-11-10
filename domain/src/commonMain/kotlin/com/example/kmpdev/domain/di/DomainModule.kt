package com.example.kmpdev.domain.di

import com.example.kmpdev.core.network.CacheThenNetworkStrategy
import com.example.kmpdev.domain.repository.AuthApi
import com.example.kmpdev.domain.repository.UserRepository
import com.example.kmpdev.domain.usecase.GetUserUseCase
import com.example.kmpdev.domain.usecase.LoginUseCase
import com.example.kmpdev.domain.usecase.ReadUserUseCase
import com.example.kmpdev.domain.usecase.SaveUserUseCase
import org.koin.dsl.module

/**
 * 注册 domain 层通用 UseCase（factory：每次注入创建新实例）。
 *
 * 依赖来自其它模块、运行时由 Koin 解析：
 * - [UserRepository] / [AuthApi] 接口绑定在 :feature:user
 * - [CacheThenNetworkStrategy] 单例在 core
 */
val domainModule = module {
    factory { GetUserUseCase(repository = get(), strategy = get()) }
    factory { LoginUseCase(strategy = get(), authApi = get()) }
    factory { SaveUserUseCase(repository = get()) }
    factory { ReadUserUseCase(repository = get()) }
}