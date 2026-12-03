package com.bilo.vactive.core.di

import com.bilo.vactive.auth.data.authDataModule
import com.bilo.vactive.auth.presentation.authPresentationModule
import com.bilo.vactive.booking.data.bookingDataModule
import com.bilo.vactive.booking.presentation.bookingPresentationModule
import com.bilo.vactive.core.config.AppConfig
import com.bilo.vactive.core.network.networkModule
import com.bilo.vactive.home.data.homeDataModule
import com.bilo.vactive.home.presentation.homePresentationModule
import com.bilo.vactive.reminder.reminderModule
import com.bilo.vactive.timetable.data.timetableDataModule
import com.bilo.vactive.timetable.presentation.timetablePresentationModule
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
fun appModules(config: AppConfig): List<Module> =
    listOf(coreModule(config), platformModule(), reminderModule()) + dataModules() + presentationModules()

/** The data layer: HTTP clients, session, and one repository module per feature (T1). */
fun dataModules(): List<Module> =
    listOf(networkModule, authDataModule, homeDataModule, timetableDataModule, bookingDataModule)

/** ViewModels, one module per feature. */
fun presentationModules(): List<Module> =
    listOf(timetablePresentationModule, authPresentationModule, homePresentationModule, bookingPresentationModule)

/** App-wide singletons: configuration and the clock (inject it, never call `Clock.System` directly). */
fun coreModule(config: AppConfig): Module =
    module {
        single { config }
        single<Clock> { Clock.System }
    }
