package id.siagasatwa

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import id.siagasatwa.core.model.DebugInfo
import java.util.UUID

/**
 * Build debug: penyedia App Check "debug". Token debug HP ini ditampilkan di layar Akun saya
 * (tanpa perlu Logcat); daftarkan di Firebase console › App Check › Apps › id.siagasatwa ›
 * Manage debug tokens.
 */
internal object AppCheckSetup {
    // Tempat penyimpanan yang dipakai penyedia debug Firebase (firebase-appcheck-debug StorageHelper).
    private const val STORE = "com.google.firebase.appcheck.debug.store.%s"
    private const val KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

    fun install(app: FirebaseApp) {
        val prefs = app.applicationContext.getSharedPreferences(STORE.format(app.persistenceKey), Context.MODE_PRIVATE)
        val token = prefs.getString(KEY, null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString(KEY, it).commit()
        }
        DebugInfo.appCheckDebugToken = token
        FirebaseAppCheck.getInstance(app).installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    }
}
