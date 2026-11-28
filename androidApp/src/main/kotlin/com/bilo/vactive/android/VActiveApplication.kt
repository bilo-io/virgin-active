package com.bilo.vactive.android

import android.app.Application
import com.bilo.vactive.core.config.AppConfig
import com.bilo.vactive.core.di.initKoin
import org.koin.android.ext.koin.androidContext

class VActiveApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin(AppConfig.of(BuildConfig.API_BASE_URL)) {
            androidContext(this@VActiveApplication)
        }
    }
}
