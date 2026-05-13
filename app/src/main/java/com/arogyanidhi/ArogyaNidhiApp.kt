package com.arogyanidhi

import android.app.Application
import timber.log.Timber

class ArogyaNidhiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Plant Timber debug tree so all logs show in logcat
        Timber.plant(Timber.DebugTree())
        Timber.d("ArogyaNidhiApp initialized")
    }
}
