package com.jarvis.ai

import android.app.Application
import com.jarvis.ai.di.AppContainer
import com.jarvis.ai.di.DefaultAppContainer

class JarvisApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}
