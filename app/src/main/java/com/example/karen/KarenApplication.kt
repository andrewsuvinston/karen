package com.example.karen

import android.app.Application
import com.example.karen.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class KarenApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@KarenApplication)
            modules(appModule)
        }
    }
}
