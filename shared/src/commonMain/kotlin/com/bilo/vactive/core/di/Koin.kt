package com.bilo.vactive.core.di

import com.bilo.vactive.core.config.AppConfig
import com.bilo.vactive.reminder.reminderModule
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module
import kotlin.time.Clock

/**
 * Starts Koin once per process. Android calls it from `Application.onCreate`,
 * iOS from `iOSApp.init` through `initKoinIos`.
 */
fun initKoin(
    config: AppConfig,
    platformDeclaration: KoinAppDeclaration = {},
): KoinApplication =
    startKoin {
        platformDeclaration()
        modules(appModules(config))
    }

/** Every module the app runs with. Feature tasks add their modules here. */
fun appModules(config: AppConfig): List<Module> = listOf(coreModule(config), reminderModule())

/** App-wide singletons: configuration and the clock (inject it, never call `Clock.System` directly). */
fun coreModule(config: AppConfig): Module =
    module {
        single { config }
        single<Clock> { Clock.System }
    }
