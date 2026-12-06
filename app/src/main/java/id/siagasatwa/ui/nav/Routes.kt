package id.siagasatwa.ui.nav

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"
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
    const val ACCOUNT = "account"
    const val EDIT_PROFILE = "account/edit"

    // Petugas
    const val INBOX = "inbox"
    const val OFFICER_MAP = "officer/map?filter={filter}&focus={focus}"
    const val OFFICER_DETAIL = "officer/report/{id}"
    const val ASSIGN = "officer/assign/{id}"
    const val OFFICER_ACCOUNT = "officer/account"

    // Tim Lapangan
    const val TEAM_TASKS = "team/tasks"
    const val TEAM_MAP = "team/map?focus={focus}"
    const val TEAM_DETAIL = "team/task/{id}"
    const val TEAM_ACCOUNT = "team/account"

    fun guide(tab: Int = 0) = "guide?tab=$tab"
    fun sent(id: String) = "sent/$id"
    fun detail(id: String) = "detail/$id"
    fun officerMap(filter: String? = null, focus: String? = null) = "officer/map?filter=${filter.orEmpty()}&focus=${focus.orEmpty()}"
    fun officerDetail(id: String) = "officer/report/$id"
    fun assign(id: String) = "officer/assign/$id"
    fun teamMap(focus: String? = null) = "team/map?focus=${focus.orEmpty()}"
    fun teamDetail(id: String) = "team/task/$id"

    /** Rute yang menampilkan navigasi bawah warga. */
    val tabRoutes = setOf(HOME, REPORTS, GUIDE, SOS, ACCOUNT)

    /** Rute yang menampilkan navigasi bawah petugas. */
    val officerTabRoutes = setOf(INBOX, OFFICER_MAP, OFFICER_ACCOUNT)

    /** Rute yang menampilkan navigasi bawah tim lapangan. */
    val teamTabRoutes = setOf(TEAM_TASKS, TEAM_MAP, TEAM_ACCOUNT)
}
