package dev.bogda.drivenext

import android.app.Application
import dev.bogda.drivenext.di.AppContainer

class DriveNextApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
