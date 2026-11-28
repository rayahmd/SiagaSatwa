package id.siagasatwa.push

import android.Manifest
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import id.siagasatwa.R
import id.siagasatwa.SiagaApp

/**
 * F8: push notification perubahan status (dan nanti peringatan sekitar F14).
 * Hanya aktif bila Firebase terpasang. Data payload: title, body, type = "status" | "alert".
 */
class SiagaMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        // TODO: simpan token ke Firestore users/{uid}.fcmToken agar Cloud Function bisa mengirim notifikasi.
    }

    override fun onMessageReceived(message: RemoteMessage) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            android.os.Build.VERSION.SDK_INT >= 33
        ) return
        val data = message.data
        val channel = if (data["type"] == "alert") SiagaApp.CHANNEL_ALERT else SiagaApp.CHANNEL_STATUS
        val notification = NotificationCompat.Builder(this, channel)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(data["title"] ?: message.notification?.title ?: getString(R.string.app_name))
            .setContentText(data["body"] ?: message.notification?.body)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(this).notify(System.currentTimeMillis().toInt(), notification)
    }
}
