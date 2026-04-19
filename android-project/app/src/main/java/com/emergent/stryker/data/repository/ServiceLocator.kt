package com.emergent.stryker.data.repository

import android.content.Context
import com.emergent.stryker.data.local.SettingsStore

/**
 * Tiny manual DI container. Keeps the project free of Hilt/Koin for
 * faster cold starts and simpler setup.
 */
object ServiceLocator {
    lateinit var settings: SettingsStore
        private set
    lateinit var osintRepository: OsintRepository
        private set

    fun init(context: Context) {
        settings = SettingsStore(context.applicationContext)
        osintRepository = RemoteOsintRepository(settings.backendUrlFlow)
    }
}
