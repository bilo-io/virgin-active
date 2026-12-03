package com.bilo.vactive.android

import android.app.Application
import android.content.Context
import com.bilo.vactive.core.config.AppConfig
import com.bilo.vactive.core.di.initKoin
import org.koin.android.ext.koin.androidContext

class VActiveApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startDependencyGraph(this)
    }
}

/** Starts the app's Koin graph. Also used by the e2e tests to rebuild it, the way a cold start would. */
internal fun startDependencyGraph(context: Context) {
    initKoin(AppConfig.of(BuildConfig.API_BASE_URL)) {
        androidContext(context.applicationContext)
    }
}
