package com.dl.lostifind.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/**
 * Local notifications only. There is no backend/push server behind this app
 * (everything lives in on-device SharedPreferences), so this can't deliver a
 * real push notification when e.g. someone else messages you about your
 * report from their own phone — that needs a server + Firebase Cloud
 * Messaging (or similar) to relay events between devices.
 *
 * What this *can* do locally, and does: notify the user right on their own
 * device when an AI match search they ran turns up results.
 */
object NotificationHelper {

    private const val CHANNEL_ID = "lostifind_matches"
    private const val CHANNEL_NAME = "Match alerts"
    private const val NOTIFICATION_ID_MATCHES = 1001

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts when AI finds a potential match for your lost/found report."
        }
        manager.createNotificationChannel(channel)
    }

    fun showMatchesFoundNotification(context: Context, postTitle: String, matchCount: Int) {
        // Respect the Android 13+ runtime notification permission; if it hasn't
        // been granted, just skip silently rather than crashing.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ActivityCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val text = if (matchCount == 1)
            "1 potential match found for \"$postTitle\"."
        else
            "$matchCount potential matches found for \"$postTitle\"."

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("DL LostiFind")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_MATCHES, notification)
    }
}
