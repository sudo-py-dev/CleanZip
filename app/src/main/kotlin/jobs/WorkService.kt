package com.cleanfolder.app.jobs

import android.app.ActivityManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import com.cleanfolder.app.CleanFolderApp
import com.cleanfolder.app.desk.Job
import com.cleanfolder.app.desk.Jobs
import com.cleanfolder.app.settings.inChosenLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Job as Following

/** Tells Android that a person waits for the work, so it goes on in the background. The work itself is not here. */
class WorkService : Service() {
    private val app get() = application as CleanFolderApp
    private val jobs get() = app.desk.jobs
    private val notes by lazy { WorkNotes(inChosenLanguage()) }
    private var follow: Following? = null // why: a second start must not follow twice
    private var last = 0 // why: only the newest start may end the service
    private val awake by lazy {
        val lock =
            getSystemService(
                PowerManager::class.java,
            ).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "CleanFolder:work")
        lock.apply { setReferenceCounted(false) } // several jobs need one release
    }

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        last = startId
        if (intent?.action == STOP) jobs.current()?.let { jobs.stop(it.id) }
        if (follow?.isActive != true) begin()
        return START_NOT_STICKY
    }

    private fun begin() {
        val job = jobs.current() ?: return stopSelf(last)
        try {
            val hasTypes = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
            val type = if (hasTypes) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
            ServiceCompat.startForeground(this, WorkNotes.WORK, notes.work(job), type)
        } catch (_: IllegalStateException) {
            // The person left in this moment. The work goes on as long as Android lets it
            return stopSelf(last)
        }
        awake.acquire(MOST_AWAKE_MS)
        follow =
            app.scope.launch {
                jobs.all.eachHalfSecond { job -> show(job) }
                notes.showQuestion(null)
                leave()
            }
    }

    private fun show(job: Job) {
        notes.showWork(job)
        notes.showQuestion(job.takeIf { it.asks != null && !isSeen() })
    }

    private fun leave() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf(last)
    }

    /** Android gives this work 6 hours a day. */
    override fun onTimeout(
        startId: Int,
        fgsType: Int,
    ) = leave()

    override fun onDestroy() {
        follow?.cancel()
        if (awake.isHeld) awake.release()
    }

    companion object {
        const val STOP = "stop"

        /** If something hangs, the battery is safe. */
        private val MOST_AWAKE_MS = TimeUnit.HOURS.toMillis(6)
    }
}

private const val STEP_MS = 500L // Android drops what comes faster

private fun Jobs.current() = all.value.firstOrNull { it.isOpen }

/** The job that runs, again and again until none is left. What comes between is left out, the newest never is. */
internal suspend fun StateFlow<List<Job>>.eachHalfSecond(onJob: (Job) -> Unit) =
    map { all -> all.firstOrNull { it.isOpen } }
        .takeWhile { it != null }
        .conflate()
        .collect { job ->
            if (job != null) onJob(job)
            delay(STEP_MS)
        }

/** In the app the person sees it already. */
private fun isSeen(): Boolean {
    val me = ActivityManager.RunningAppProcessInfo()
    ActivityManager.getMyMemoryState(me)
    return me.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
}

/** Starts the service with the first job, and tells how each one ended. Without it the work runs too, but not for long. */
internal fun Context.keepAlive(
    jobs: Jobs,
    scope: CoroutineScope,
) {
    scope.launch {
        jobs.all
            .map { all -> all.any { it.isOpen } }
            .distinctUntilChanged()
            .collect { if (it) startWork() }
    }
    scope.launch {
        jobs.ended.collect { if (!isSeen()) WorkNotes(inChosenLanguage()).showEnd(it) }
    }
}

private fun Context.startWork() {
    try {
        startService(Intent(this, WorkService::class.java))
    } catch (_: IllegalStateException) {
        return // Android does not allow it when the person left already
    }
}
