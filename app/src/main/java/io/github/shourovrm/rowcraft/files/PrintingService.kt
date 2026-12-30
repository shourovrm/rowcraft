package io.github.shourovrm.rowcraft.files

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import io.github.shourovrm.rowcraft.R

private const val CHANNEL = "printing"
private const val NOTIFICATION = 1

/**
 * Runs while the print screen covers the app. Without it Android freezes the app after a minute,
 * and the print screen then waits forever for the pages of a newly chosen paper.
 */
class PrintingService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val title = getString(R.string.app_printing)
        val channel = NotificationChannel(CHANNEL, title, NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_app_file)
            .setContentTitle(title)
            .build()
        startForeground(NOTIFICATION, notification)
        return START_NOT_STICKY
    }

    /** Android allows a short service about three minutes, and stops the app if it goes on. */
    override fun onTimeout(startId: Int) = stopSelf()
}
