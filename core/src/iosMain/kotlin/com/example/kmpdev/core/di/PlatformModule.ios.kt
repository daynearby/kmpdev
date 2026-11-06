package com.example.kmpdev.core.di

import com.example.kmpdev.core.app.AppVersion
import com.example.kmpdev.core.database.DatabaseDriverFactory
import org.koin.dsl.module

val coreModuleIOS = module {
    single { AppVersion() }
    single { DatabaseDriverFactory() }
}