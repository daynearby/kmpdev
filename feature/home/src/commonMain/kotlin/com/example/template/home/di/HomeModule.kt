package com.example.template.home.di

import com.example.template.domain.repository.HomeRepository
import com.example.template.home.data.HomeRepositoryImpl
import com.example.template.home.domain.api.HomeApiKtorfit
import com.example.template.home.domain.api.createHomeApiKtorfit
import de.jensklingenberg.ktorfit.Ktorfit
import org.koin.dsl.module

val homeModule = module {
    // ── ★ 绑定 domain 接口 → feature 实现 ──
    single { get<Ktorfit>().createHomeApiKtorfit() }
    single<HomeRepository> { HomeRepositoryImpl(get()) }
}