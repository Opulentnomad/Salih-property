package app.mangafold.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import app.mangafold.MangaFoldApp
import app.mangafold.R
import app.mangafold.domain.JobProgress
import app.mangafold.domain.JobStatus
import app.mangafold.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** Foreground service (type dataSync) that hosts every download and library sync. */
class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var queueJob: Job? = null
    private var notifJob: Job? = null
    private val coordinator get() = (application as MangaFoldApp).coordinator

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // must reach startForeground() quickly, whatever the intent says
        ServiceCompat.startForeground(this, NOTIF_ID, buildNotification(coordinator.progress.value),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)

        if (intent?.action == ACTION_CANCEL) {
            coordinator.cancelCurrent()
        }
        if (queueJob?.isActive != true) {
            queueJob = scope.launch {
                do { coordinator.processQueue(this) } while (coordinator.hasQueued()) // jobs enqueued while finishing
                stopForeground(STOP_FOREGROUND_REMOVE)
                postFinal(coordinator.progress.value)
                stopSelf()
            }
        }
        if (notifJob?.isActive != true) {
            notifJob = scope.launch {
                coordinator.progress.collectLatest { p ->
                    if (p != null && p.status in LIVE) {
                        getSystemService(android.app.NotificationManager::class.java).notify(NOTIF_ID, buildNotification(p))
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    /** Android 15: dataSync services are time-limited (6 h per 24 h). Stop cleanly instead of being killed. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        coordinator.cancelCurrent()
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun postFinal(p: JobProgress?) {
        if (p == null) return
        val n = NotificationCompat.Builder(this, MangaFoldApp.CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(p.title)
            .setContentText(p.message)
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .build()
        getSystemService(android.app.NotificationManager::class.java).notify(NOTIF_ID + 1, n)
    }

    private fun buildNotification(p: JobProgress?): Notification {
        val cancel = PendingIntent.getService(
            this, 1, Intent(this, DownloadService::class.java).setAction(ACTION_CANCEL),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val b = NotificationCompat.Builder(this, MangaFoldApp.CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(p?.title ?: getString(R.string.app_name))
            .setContentText(
                when {
                    p == null -> getString(R.string.preparing)
                    p.status == JobStatus.EXPORTING -> getString(R.string.exporting)
                    p.currentLabel.isNotBlank() -> p.currentLabel
                    else -> getString(R.string.working)
                },
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent())
            .addAction(R.drawable.ic_notification, getString(R.string.cancel), cancel)
        if (p != null && p.fraction >= 0f) {
            b.setProgress(p.totalChapters, p.doneChapters, false)
            b.setSubText("${p.doneChapters}/${p.totalChapters}")
        } else {
            b.setProgress(0, 0, true)
        }
        return b.build()
    }

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        const val ACTION_START = "app.mangafold.START"
        const val ACTION_CANCEL = "app.mangafold.CANCEL"
        private const val NOTIF_ID = 100
        private val LIVE = setOf(JobStatus.QUEUED, JobStatus.RUNNING, JobStatus.EXPORTING)

        /** Enqueue happens on the coordinator; this just makes sure the service is running. */
        fun start(context: Context) {
            androidx.core.content.ContextCompat.startForegroundService(
                context, Intent(context, DownloadService::class.java).setAction(ACTION_START),
            )
        }
    }
}
