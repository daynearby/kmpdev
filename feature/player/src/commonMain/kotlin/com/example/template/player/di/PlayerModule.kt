package com.example.template.player.di

import com.example.template.player.model.MediaSource
import com.example.template.player.model.PlayerConfig
import org.koin.dsl.module

/**
 * 播放器模块装配。
 *
 * 只注册"值型"依赖；播放内核实例与页面一一对应且需要 Context / 平台对象，
 * 由 [com.example.template.player.core.rememberPlayerController] 在组合中创建，
 * 不放 Koin 单例，避免跨页面复用一个已 release 的内核。
 */
val playerModule = module {
    /** 默认行为配置 */
    single { PlayerConfig.Default }

    /** 首版演示源，接入真实业务时替换为从路由或业务接口获取 */
    single { MediaSource.Demo }
}
