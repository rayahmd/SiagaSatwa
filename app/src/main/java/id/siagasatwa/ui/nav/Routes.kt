package id.siagasatwa.ui.nav

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val REPORTS = "reports"
    const val GUIDE = "guide?tab={tab}"
    const val SOS = "sos"
    const val LAPOR = "lapor"
    const val CAPTURE = "capture"
    const val BIDIK = "bidik"
    const val AI = "ai"
    const val SENT = "sent/{id}"
    const val DETAIL = "detail/{id}"
    const val INBOX = "inbox"

    fun guide(tab: Int = 0) = "guide?tab=$tab"
    fun sent(id: String) = "sent/$id"
    fun detail(id: String) = "detail/$id"

    /** Rute yang menampilkan navigasi bawah warga. */
    val tabRoutes = setOf(HOME, REPORTS, GUIDE, SOS)
}
