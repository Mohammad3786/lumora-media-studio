package com.lumora.media

import android.app.Application
import com.lumora.media.di.AppContainer

class LumoraApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
