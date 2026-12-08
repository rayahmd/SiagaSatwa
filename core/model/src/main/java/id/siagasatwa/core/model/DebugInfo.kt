package id.siagasatwa.core.model

/** Info khusus build debug yang perlu dilihat pengguna tanpa Logcat. */
object DebugInfo {
    /** Token debug App Check HP ini (null di build release / tanpa Firebase). */
    @Volatile
    var appCheckDebugToken: String? = null

    /** Catatan error/respons terakhir Gemini (khusus debug, null bila berhasil/release). */
    @Volatile
    var lastAiDebug: String? = null
}
