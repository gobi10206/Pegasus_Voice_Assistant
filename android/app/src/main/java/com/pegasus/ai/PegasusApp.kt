package com.pegasus.ai

import android.app.Application
import com.pegasus.ai.di.AppContainer

class PegasusApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
