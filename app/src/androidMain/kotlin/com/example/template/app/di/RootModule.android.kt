package com.example.template.app.di

import com.example.template.core.app.RequestParams
import com.example.template.core.di.coreModule
import com.example.template.core.di.coreModuleAndroid
import org.koin.core.module.Module

internal actual val coreAssembly: List<Module> = coreModule + coreModuleAndroid

internal actual fun requestParams(): RequestParams = RequestParams("", "", "", "", "", "", "")
