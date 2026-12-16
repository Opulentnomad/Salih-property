package com.sanad.hadith

import android.app.Application
import androidx.annotation.VisibleForTesting

class SanadApplication : Application() {
    lateinit var container: AppContainer
        @VisibleForTesting set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
