package com.example.khata

import android.app.Application
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.example.khata.data.KhataDb
import com.example.khata.data.Seeder
import com.example.khata.work.scheduleDaily
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Application class — builds DI graph, seeds defaults once, and schedules daily background work. */
@HiltAndroidApp
class KhataApp : Application() {
    @Inject lateinit var db: KhataDb
    @Inject lateinit var settings: DataStore<Preferences>

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            runCatching { Seeder.seedOnce(db, settings) }
        }
        scheduleDaily(this)
    }
}
