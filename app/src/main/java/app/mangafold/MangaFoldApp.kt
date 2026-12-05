package app.mangafold

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import app.mangafold.data.AppDatabase
import app.mangafold.data.ExportManager
import app.mangafold.data.SettingsStore
import app.mangafold.engine.GoEngineRunner
import app.mangafold.service.JobCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Manual dependency graph (no DI framework needed for an app this size). */
class MangaFoldApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val db: AppDatabase by lazy { AppDatabase.create(this) }
    val settings: SettingsStore by lazy { SettingsStore(this) }
    val runner: GoEngineRunner by lazy { GoEngineRunner(this) }
    val exporter: ExportManager by lazy { ExportManager(this) }
    val coordinator: JobCoordinator by lazy { JobCoordinator(this, runner, exporter, db, settings) }

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_PROGRESS, getString(R.string.channel_progress), NotificationManager.IMPORTANCE_LOW),
        )
        appScope.launch { db.jobs().failStale(System.currentTimeMillis()) } // runs killed with the process
    }

    companion object {
        const val CHANNEL_PROGRESS = "progress"
    }
}
