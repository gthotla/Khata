package com.example.khata

import android.app.Application
import com.example.khata.work.scheduleDaily
import dagger.hilt.android.HiltAndroidApp

/** Application class — builds DI graph and schedules daily background work. */
@HiltAndroidApp
class KhataApp : Application() {
    override fun onCreate() {
        super.onCreate()
        scheduleDaily(this)
    }
}
