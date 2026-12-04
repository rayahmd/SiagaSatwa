package id.siagasatwa.core.data.notify

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

/** Menyimpan token FCM ke users/{uid} agar Cloud Function bisa mengirim notifikasi status. */
object PushTokens {
    fun save(token: String) {
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() ?: return
        runCatching {
            FirebaseFirestore.getInstance().collection("users").document(uid).set(mapOf("fcmToken" to token), SetOptions.merge())
        }
    }
}
