package id.siagasatwa.core.data.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Notifikasi di ponsel ini: perubahan status laporan (mode lokal) dan peringatan satwa sekitar.
 * Mode Firebase memakai FCM dari server; kelas ini tetap dipakai untuk menampilkan pesannya.
 */
@Singleton
class LocalNotifier @Inject constructor(@ApplicationContext private val context: Context) {

    fun status(title: String, body: String) = show(CHANNEL_STATUS, title, body)

    fun alert(title: String, body: String) = show(CHANNEL_ALERT, title, body)

    fun show(channel: String, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannels(context)
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val pending = launch?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(context.applicationInfo.icon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (channel == CHANNEL_ALERT) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify((System.nanoTime() % Int.MAX_VALUE).toInt(), notification) }
    }

    companion object {
        const val CHANNEL_STATUS = "report_status"
        const val CHANNEL_ALERT = "nearby_alert"

        fun ensureChannels(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            nm.createNotificationChannel(NotificationChannel(CHANNEL_STATUS, "Status laporan", NotificationManager.IMPORTANCE_DEFAULT))
            nm.createNotificationChannel(NotificationChannel(CHANNEL_ALERT, "Peringatan satwa sekitar", NotificationManager.IMPORTANCE_HIGH))
        }
    }
}
