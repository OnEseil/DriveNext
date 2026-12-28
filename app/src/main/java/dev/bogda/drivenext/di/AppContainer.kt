package dev.bogda.drivenext.di

import android.content.Context
import dev.bogda.drivenext.data.auth.SupabaseAuthRepository
import dev.bogda.drivenext.data.local.AppPreferences
import dev.bogda.drivenext.data.cars.CarRepository
import dev.bogda.drivenext.data.cars.SupabaseCarRepository
import dev.bogda.drivenext.data.remote.SupabaseClientProvider
import dev.bogda.drivenext.network.NetworkMonitor

class AppContainer(context: Context) {
    private val applicationContext = context.applicationContext

    val appPreferences: AppPreferences by lazy {
        AppPreferences(applicationContext)
    }

    val networkMonitor: NetworkMonitor by lazy {
        NetworkMonitor(applicationContext)
    }

    val carRepository: CarRepository by lazy {
        SupabaseCarRepository(SupabaseClientProvider.publicClient)
    }

    val authRepository: SupabaseAuthRepository by lazy {
        SupabaseAuthRepository(SupabaseClientProvider.client)
    }
}
