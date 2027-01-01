package com.cleanfolder.app.quick

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/**
 * Work that goes on, that the person started and can stop. From Android 16 it can stand in the status bar and on top
 * of the lock screen, so [title] holds nothing private. It needs POST_PROMOTED_NOTIFICATIONS in the manifest.
 */
class LiveWork(
    private val context: Context,
    private val channel: String,
    channelName: String,
    @param:DrawableRes private val icon: Int,
) {
    init {
        NotificationManagerCompat.from(context).createNotificationChannel(
            NotificationChannelCompat
                .Builder(channel, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(channelName)
                .build(),
        )
    }

    /** [short] stands in the status bar, up to 7 letters: "42%", "3 min". */
    fun build(
        title: String,
        detail: String,
        part: Float,
        short: String,
        open: PendingIntent,
        stop: NotificationCompat.Action,
    ): Notification =
        NotificationCompat
            .Builder(context, channel)
            .setSmallIcon(icon)
            .setContentTitle(title)
            .setContentText(detail)
            .setContentIntent(open)
            .addAction(stop)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setRequestPromotedOngoing(true)
            .setShortCriticalText(short)
            .apply {
                // In thousandths, because steps of a hundredth can be seen
                val done = (part * WHOLE).toInt()
                if (Build.VERSION.SDK_INT >= 36) {
                    val line = listOf(NotificationCompat.ProgressStyle.Segment(WHOLE))
                    setStyle(NotificationCompat.ProgressStyle().setProgressSegments(line).setProgress(done))
                } else {
                    setProgress(WHOLE, done, false)
                }
            }.build()

    private companion object {
        const val WHOLE = 1_000
    }
}
