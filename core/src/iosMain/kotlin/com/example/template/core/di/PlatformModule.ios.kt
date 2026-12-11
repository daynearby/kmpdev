package com.example.template.core.di

import com.example.template.core.app.AppVersion
import com.example.template.core.database.DatabaseDriverFactory
import org.koin.dsl.module

val coreModuleIOS = module {
    single { AppVersion() }
    single { DatabaseDriverFactory() }
}