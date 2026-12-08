package id.siagasatwa

import com.google.firebase.FirebaseApp
import id.siagasatwa.core.model.DebugInfo

/**
 * Build debug: App Check dinonaktifkan sementara agar tim & penguji bisa langsung memakai
 * AI Gemini di HP mana pun tanpa mendaftarkan debug token satu per satu (selama App Check
 * belum di-Enforce di Firebase Console). Build release tetap memakai Play Integrity.
 */
internal object AppCheckSetup {
    fun install(@Suppress("UNUSED_PARAMETER") app: FirebaseApp) {
        DebugInfo.appCheckDebugToken = null
    }
}
