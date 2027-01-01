package com.cleanfolder.app.update

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.cleanfolder.app.MainActivity
import com.cleanfolder.app.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/** Looks for a new version at its time of the day, also when CleanFolder is closed, and tells it once. */
class UpdateJob : JobService() {
    private val scope = MainScope()
    private var work: Job? = null // why: Android can end it, as when the internet is gone

    override fun onStartJob(params: JobParameters): Boolean {
        val updates = Updates.of(this)
        if (!updates.state.value.isOn) return false
        work =
            scope.launch {
                val before = updates.state.value.newer
                val isAnswered = updates.lookNow()
                val new = updates.state.value.newer
                if (new != null && new.version != before?.version) tell(new)
                // Without an answer Android tries it again after a while
                jobFinished(params, !isAnswered)
                if (isAnswered) schedule(this@UpdateJob, updates)
            }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        work?.cancel()
        return true
    }

    companion object {
        private const val ID = 1
        private const val NOTE = 40
        private const val CHANNEL = "updates"

        /** The next look, or none when the person turned it off. */
        fun schedule(
            context: Context,
            updates: Updates,
        ) {
            val jobs = context.getSystemService(JobScheduler::class.java)
            if (!updates.state.value.isOn) return jobs.cancel(ID)
            val job =
                JobInfo
                    .Builder(ID, ComponentName(context, UpdateJob::class.java))
                    .setMinimumLatency(updates.untilNext())
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .build()
            jobs.schedule(job)
        }

        /** The person sees it in the app now. */
        fun seen(context: Context) = NotificationManagerCompat.from(context).cancel(NOTE)
    }

    private fun tell(release: Release) {
        val notes = NotificationManagerCompat.from(this)
        val isAllowed =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                checkSelfPermission(POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!isAllowed) return
        val channel =
            NotificationChannelCompat
                .Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(getString(R.string.update_channel))
                .build()
        notes.createNotificationChannel(channel)
        val app = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val note =
            NotificationCompat
                .Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_download)
                .setContentTitle(getString(R.string.update_title, release.version))
                .setContentText(getString(R.string.update_touch))
                .setContentIntent(PendingIntent.getActivity(this, NOTE, app, PendingIntent.FLAG_IMMUTABLE))
                .setAutoCancel(true)
                .build()
        notes.notify(NOTE, note)
    }
}
