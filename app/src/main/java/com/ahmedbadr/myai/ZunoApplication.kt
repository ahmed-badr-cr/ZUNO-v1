package com.ahmedbadr.myai

import android.app.Application
import android.content.Context

class ZunoApplication : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        installZunoFatalCrashLogging(this)
    }

    override fun onCreate() {
        super.onCreate()
        installZunoFatalCrashLogging(this)
    }
}
