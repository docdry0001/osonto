package com.emergent.stryker

import android.app.Application
import com.emergent.stryker.data.repository.ServiceLocator

class StrykerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)
    }
}
