package com.cleanzip.app.jobs

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.cleanzip.app.Jumps
import com.cleanzip.app.MainActivity
import com.cleanzip.app.R
import com.cleanzip.app.desk.Ending
import com.cleanzip.app.desk.Job
import com.cleanzip.app.desk.JobKind
import com.cleanzip.app.quick.LiveWork
import com.cleanzip.app.quick.jumpIntent
import com.cleanzip.app.ui.together
import java.text.NumberFormat

/** What is told outside of the app: the work with its Stop, a question that waits, and how it ended. */
internal class WorkNotes(
    private val context: Context,
) {
    private val notes = NotificationManagerCompat.from(context)
    private val live = LiveWork(context, "work", context.getString(R.string.channel_work), R.drawable.ic_archive)
    private val open =
        PendingIntent.getActivity(
            context,
            0,
            jumpIntent(context, MainActivity::class, Jumps.JOBS),
            PendingIntent.FLAG_IMMUTABLE,
        )
    private val stop =
        PendingIntent.getService(
            context,
            0,
            Intent(context, WorkService::class.java).setAction(WorkService.STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )

    init {
        val news =
            NotificationChannelCompat
                .Builder(NEWS, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.channel_news))
                .build()
        notes.createNotificationChannel(news)
    }

    /** The name of the file is not in the title, because that can stand on a locked phone. */
    fun work(job: Job): Notification {
        val percent = NumberFormat.getPercentInstance(context.resources.configuration.locales[0])
        val far = percent.format(job.work.part)
        val title = if (job.kind == JobKind.EXTRACT) R.string.work_extract else R.string.work_compress
        val word = NotificationCompat.Action(R.drawable.ic_stop, context.getString(R.string.stop), stop)
        val detail = "${together(job.file.name)} \u00B7 $far"
        return live.build(context.getString(title), detail, job.work.part, far, open, word)
    }

    fun showWork(job: Job) = show(WORK, work(job))

    /** Null when nobody has to answer any more. */
    fun showQuestion(job: Job?) {
        if (job == null) notes.cancel(QUESTION) else show(QUESTION, news(job, R.string.asks_you))
    }

    fun showEnd(job: Job) {
        when (job.ending) {
            is Ending.Done -> show(END, news(job, R.string.is_ready))
            is Ending.Failed -> show(END, news(job, R.string.not_finished))
            else -> Unit // the person pressed Stop
        }
    }

    private fun news(
        job: Job,
        text: Int,
    ) = NotificationCompat
        .Builder(context, NEWS)
        .setSmallIcon(R.drawable.ic_archive)
        .setContentTitle(context.getString(text, together(job.file.name)))
        .setContentIntent(open)
        .setAutoCancel(true)
        .build()

    /** Refused by the person: the work goes on without it. */
    @SuppressLint("MissingPermission")
    private fun show(
        number: Int,
        note: Notification,
    ) {
        if (notes.areNotificationsEnabled()) notes.notify(number, note)
    }

    companion object {
        const val WORK = 1
        private const val QUESTION = 2
        private const val END = 3
        private const val NEWS = "news"
    }
}
