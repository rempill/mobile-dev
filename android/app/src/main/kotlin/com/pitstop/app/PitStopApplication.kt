package com.pitstop.app

import android.app.Application
import com.pitstop.app.di.AppContainer

class PitStopApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
