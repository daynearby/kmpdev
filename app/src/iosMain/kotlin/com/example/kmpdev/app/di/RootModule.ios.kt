package com.example.kmpdev.app.di

import com.example.kmpdev.core.app.RequestParams
import com.example.kmpdev.core.di.coreModule
import com.example.kmpdev.core.di.coreModuleIOS
import org.koin.core.module.Module

internal actual val coreAssembly: List<Module> = coreModule + coreModuleIOS

internal actual fun requestParams(): RequestParams = RequestParams.empty()
