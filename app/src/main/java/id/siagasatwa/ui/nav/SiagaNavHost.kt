package id.siagasatwa.ui.nav

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dagger.hilt.android.lifecycle.HiltViewModel
import id.siagasatwa.core.data.auth.AuthRepository
import id.siagasatwa.core.data.local.UserPreferences
import id.siagasatwa.core.model.UserAccount
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import id.siagasatwa.feature.account.AccountScreen
import id.siagasatwa.feature.account.EditProfileScreen
import id.siagasatwa.feature.account.LoginScreen
import id.siagasatwa.feature.account.RegisterScreen
import id.siagasatwa.feature.report.ai.AiResultScreen
import id.siagasatwa.feature.report.bidik.BidikScreen
import id.siagasatwa.feature.report.camera.CaptureScreen
import id.siagasatwa.feature.report.detail.ReportDetailScreen
import id.siagasatwa.feature.report.lapor.LaporScreen
import id.siagasatwa.feature.report.list.MyReportsScreen
import id.siagasatwa.feature.report.sent.SentScreen
import id.siagasatwa.feature.responder.AssignScreen
import id.siagasatwa.feature.responder.InboxScreen
import id.siagasatwa.feature.responder.OfficerAccountScreen
import id.siagasatwa.feature.responder.OfficerBottomBar
import id.siagasatwa.feature.responder.OfficerDetailScreen
import id.siagasatwa.feature.responder.OfficerMapScreen
import id.siagasatwa.feature.responder.OfficerTab
import id.siagasatwa.feature.responder.TeamAccountScreen
import id.siagasatwa.feature.responder.TeamBottomBar
import id.siagasatwa.feature.responder.TeamMapScreen
import id.siagasatwa.feature.responder.TeamTab
import id.siagasatwa.feature.responder.TeamTaskDetailScreen
import id.siagasatwa.feature.responder.TeamTasksScreen
import id.siagasatwa.feature.safety.GuideScreen
import id.siagasatwa.feature.safety.SosScreen
import id.siagasatwa.ui.home.HomeScreen
import id.siagasatwa.ui.onboarding.OnboardingScreen
import id.siagasatwa.core.ui.component.SiagaMotion
import id.siagasatwa.ui.splash.SplashScreen

@HiltViewModel
class AppViewModel @Inject constructor(prefs: UserPreferences, auth: AuthRepository) : ViewModel() {
    val onboardingDone = prefs.settings.map { it.onboardingDone }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        // Sinkronkan perubahan role (mis. akun baru didaftarkan ke teams) di latar tanpa menunda pembukaan app.
        viewModelScope.launch { auth.refreshCurrentUserRole() }
    }
}

private enum class BottomBarKind { CITIZEN, OFFICER, TEAM }

@Composable
fun SiagaNavHost(mapsEnabled: Boolean, nav: NavHostController = rememberNavController(), app: AppViewModel = hiltViewModel()) {
    val onboardingDone by app.onboardingDone.collectAsStateWithLifecycle()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val activeBar = when {
        route in Routes.tabRoutes -> BottomBarKind.CITIZEN
        route in Routes.officerTabRoutes -> BottomBarKind.OFFICER
        route in Routes.teamTabRoutes -> BottomBarKind.TEAM
        else -> null
    }

    /** Pindah ke [target] dan hapus seluruh riwayat (setelah login/keluar). */
    fun replaceAll(target: String) = nav.navigate(target) {
        popUpTo(nav.graph.id) { inclusive = true }
        launchSingleTop = true
    }

    fun goTab(target: String) {
        if (target == Routes.HOME) {
            if (!nav.popBackStack(Routes.HOME, inclusive = false)) replaceAll(Routes.HOME)
            return
        }
        nav.navigate(target) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    /** Kembali langsung ke Inbox petugas (membersihkan tab/layar di atasnya agar tidak pernah macet). */
    fun goOfficerInbox() {
        if (!nav.popBackStack(Routes.INBOX, inclusive = false)) {
            replaceAll(Routes.INBOX)
        }
    }

    /** Pindah tab petugas tanpa menyimpan sub-stack usang (mencegah konflik saveState pada Peta berparameter). */
    fun goOfficerTab(target: String) {
        if (target == Routes.INBOX) {
            goOfficerInbox()
            return
        }
        nav.navigate(target) {
            popUpTo(Routes.INBOX) {
                inclusive = false
                saveState = false
            }
            launchSingleTop = true
            restoreState = false
        }
    }

    fun goTeamTasks() {
        if (!nav.popBackStack(Routes.TEAM_TASKS, inclusive = false)) {
            replaceAll(Routes.TEAM_TASKS)
        }
    }

    fun goTeamTab(target: String) {
        if (target == Routes.TEAM_TASKS) {
            goTeamTasks()
            return
        }
        nav.navigate(target) {
            popUpTo(Routes.TEAM_TASKS) {
                inclusive = false
                saveState = false
            }
            launchSingleTop = true
            restoreState = false
        }
    }

    fun afterSignIn(user: UserAccount, onboardingDone: Boolean) = replaceAll(
        when {
            user.isOfficer -> Routes.INBOX
            user.isTeam -> Routes.TEAM_TASKS
            !onboardingDone -> Routes.ONBOARDING
            else -> Routes.HOME
        },
    )

    Scaffold(
        containerColor = Color.White,
        bottomBar = {
            when (activeBar) {
                BottomBarKind.CITIZEN -> SiagaBottomBar(
                    current = route,
                    onHome = { goTab(Routes.HOME) },
                    onReports = { goTab(Routes.REPORTS) },
                    onLapor = { nav.navigate(Routes.LAPOR) },
                    onGuide = { goTab(Routes.guide()) },
                    onSos = { goTab(Routes.SOS) },
                )
                BottomBarKind.OFFICER -> OfficerBottomBar(
                    current = when (route) {
                        Routes.INBOX -> OfficerTab.INBOX
                        Routes.OFFICER_MAP -> OfficerTab.MAP
                        else -> OfficerTab.ACCOUNT
                    },
                    onInbox = { goOfficerInbox() },
                    onMap = { goOfficerTab(Routes.officerMap()) },
                    onAccount = { goOfficerTab(Routes.OFFICER_ACCOUNT) },
                )
                BottomBarKind.TEAM -> TeamBottomBar(
                    current = when (route) {
                        Routes.TEAM_TASKS -> TeamTab.TASKS
                        Routes.TEAM_MAP -> TeamTab.MAP
                        else -> TeamTab.ACCOUNT
                    },
                    onTasks = { goTeamTasks() },
                    onMap = { goTeamTab(Routes.teamMap()) },
                    onAccount = { goTeamTab(Routes.TEAM_ACCOUNT) },
                )
                null -> Unit
            }
        },
    ) { padding ->
        val bottom = if (activeBar != null) padding.calculateBottomPadding() else 0.dp
        Box(Modifier.fillMaxSize().padding(bottom = bottom)) {
            NavHost(
                navController = nav,
                startDestination = Routes.SPLASH,
                enterTransition = { screenEnter(forward = true) },
                exitTransition = { screenExit(forward = true) },
                popEnterTransition = { screenEnter(forward = false) },
                popExitTransition = { screenExit(forward = false) },
            ) {
                composable(Routes.SPLASH) {
                    SplashScreen(onStart = { next -> nav.navigate(next) { popUpTo(Routes.SPLASH) { inclusive = true } } })
                }
                composable(Routes.LOGIN) {
                    LoginScreen(
                        onBack = { replaceAll(Routes.SPLASH) },
                        onRegister = { nav.navigate(Routes.REGISTER) { launchSingleTop = true } },
                        onSignedIn = { user -> afterSignIn(user, onboardingDone = onboardingDone) },
                    )
                }
                composable(Routes.REGISTER) {
                    RegisterScreen(
                        onBack = { if (!nav.popBackStack()) replaceAll(Routes.SPLASH) },
                        onLogin = { nav.navigate(Routes.LOGIN) { popUpTo(Routes.LOGIN) { inclusive = true }; launchSingleTop = true } },
                        onSignedIn = { user -> afterSignIn(user, onboardingDone = false) },
                    )
                }
                composable(Routes.ONBOARDING) {
                    OnboardingScreen(
                        onCitizen = { replaceAll(Routes.HOME) },
                        onOfficer = { replaceAll(Routes.INBOX) },
                    )
                }
                composable(Routes.HOME) {
                    HomeScreen(
                        onLapor = { nav.navigate(Routes.LAPOR) },
                        onOpenReport = { nav.navigate(Routes.detail(it)) },
                        onAllReports = { goTab(Routes.REPORTS) },
                        onGuide = { goTab(Routes.guide(it)) },
                        onAccount = { goTab(Routes.ACCOUNT) },
                    )
                }
                composable(Routes.REPORTS) { MyReportsScreen(onOpen = { nav.navigate(Routes.detail(it)) }) }
                composable(Routes.GUIDE, arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 })) {
                    GuideScreen(onOpenSos = { goTab(Routes.SOS) }, initialTab = it.arguments?.getInt("tab") ?: 0)
                }
                composable(Routes.SOS) { SosScreen() }
                composable(Routes.ACCOUNT) {
                    AccountScreen(
                        onBack = { goTab(Routes.HOME) },
                        onEdit = { nav.navigate(Routes.EDIT_PROFILE) },
                        onAllReports = { goTab(Routes.REPORTS) },
                        onOpenReport = { nav.navigate(Routes.detail(it)) },
                        onLoggedOut = { replaceAll(Routes.LOGIN) },
                    )
                }
                composable(Routes.EDIT_PROFILE) {
                    EditProfileScreen(onClose = { nav.popBackStack() }, onSaved = { nav.popBackStack() })
                }
                composable(Routes.LAPOR) {
                    LaporScreen(
                        onBack = { nav.popBackStack() },
                        onOpenCamera = { nav.navigate(Routes.CAPTURE) },
                        onOpenBidik = { nav.navigate(Routes.BIDIK) },
                        onOpenAiResult = { nav.navigate(Routes.AI) },
                        onSubmitted = { id -> nav.navigate(Routes.sent(id)) { popUpTo(Routes.LAPOR) { inclusive = true } } },
                    )
                }
                composable(Routes.CAPTURE) {
                    CaptureScreen(
                        onClose = { nav.popBackStack(Routes.LAPOR, inclusive = false) },
                        onCaptured = {
                            nav.navigate(Routes.AI) {
                                popUpTo(Routes.CAPTURE) { inclusive = true }
                            }
                        },
                    )
                }
                composable(Routes.BIDIK) {
                    BidikScreen(
                        onClose = { nav.popBackStack(Routes.LAPOR, inclusive = false) },
                        onDone = { nav.popBackStack(Routes.LAPOR, inclusive = false) },
                    )
                }
                composable(Routes.AI) {
                    AiResultScreen(
                        onBack = { nav.popBackStack(Routes.LAPOR, inclusive = false) },
                        onOpenGuide = { nav.navigate(Routes.guide()) },
                    )
                }
                composable(Routes.SENT, arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                    SentScreen(
                        onClose = { nav.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } } },
                        onOpenReport = { id -> nav.navigate(Routes.detail(id)) { popUpTo(Routes.HOME) } },
                    )
                }
                composable(Routes.DETAIL, arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                    ReportDetailScreen(
                        onBack = { nav.popBackStack() },
                        onOpenGuide = { nav.navigate(Routes.guide()) },
                        onSendUpdate = { nav.navigate(Routes.LAPOR) },
                    )
                }

                // ---------- Petugas ----------
                composable(Routes.INBOX) {
                    InboxScreen(
                        mapsEnabled = mapsEnabled,
                        onOpenMap = { filter, focus -> goOfficerTab(Routes.officerMap(filter, focus)) },
                        onOpenReport = { nav.navigate(Routes.officerDetail(it)) },
                        onAssign = { nav.navigate(Routes.assign(it)) },
                    )
                }
                composable(
                    Routes.OFFICER_MAP,
                    arguments = listOf(
                        navArgument("filter") { type = NavType.StringType; defaultValue = "" },
                        navArgument("focus") { type = NavType.StringType; defaultValue = "" },
                    ),
                ) {
                    OfficerMapScreen(
                        mapsEnabled = mapsEnabled,
                        onOpenReport = { nav.navigate(Routes.officerDetail(it)) },
                        onAssign = { nav.navigate(Routes.assign(it)) },
                    )
                }
                composable(Routes.OFFICER_DETAIL, arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                    OfficerDetailScreen(
                        onBack = { if (!nav.popBackStack()) goOfficerInbox() },
                        onOpenMap = { goOfficerTab(Routes.officerMap(focus = it)) },
                        onAssign = { nav.navigate(Routes.assign(it)) },
                    )
                }
                composable(Routes.ASSIGN, arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                    AssignScreen(
                        onBack = { if (!nav.popBackStack()) goOfficerInbox() },
                        onOpenMap = { goOfficerTab(Routes.officerMap(focus = it)) },
                        onInbox = { goOfficerInbox() },
                    )
                }
                composable(Routes.OFFICER_ACCOUNT) {
                    OfficerAccountScreen(onLoggedOut = { replaceAll(Routes.LOGIN) })
                }

                // ---------- Tim Lapangan ----------
                composable(Routes.TEAM_TASKS) {
                    TeamTasksScreen(
                        onOpenTask = { nav.navigate(Routes.teamDetail(it)) },
                        onOpenMap = { goTeamTab(Routes.teamMap(focus = it)) },
                    )
                }
                composable(
                    Routes.TEAM_MAP,
                    arguments = listOf(navArgument("focus") { type = NavType.StringType; defaultValue = "" }),
                ) {
                    TeamMapScreen(
                        mapsEnabled = mapsEnabled,
                        onOpenTask = { nav.navigate(Routes.teamDetail(it)) },
                    )
                }
                composable(Routes.TEAM_DETAIL, arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                    TeamTaskDetailScreen(
                        onBack = { if (!nav.popBackStack()) goTeamTasks() },
                        onOpenMap = { goTeamTab(Routes.teamMap(focus = it)) },
                    )
                }
                composable(Routes.TEAM_ACCOUNT) {
                    TeamAccountScreen(onLoggedOut = { replaceAll(Routes.LOGIN) })
                }
            }
        }
    }
}

/* ---------- Transisi antar layar ---------- */

/** Semua rute yang punya navigasi bawah: pindah antar-tab cukup memudar, tanpa geser. */
private val allTabRoutes = Routes.tabRoutes + Routes.officerTabRoutes + Routes.teamTabRoutes

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean =
    initialState.destination.route in allTabRoutes && targetState.destination.route in allTabRoutes

/** Splash → layar pertama memakai pudar + sedikit membesar agar terasa "terbuka". */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.fromSplash(): Boolean =
    initialState.destination.route == Routes.SPLASH

private fun AnimatedContentTransitionScope<NavBackStackEntry>.screenEnter(forward: Boolean): EnterTransition {
    val fade = fadeIn(tween(SiagaMotion.SHORT))
    return when {
        fromSplash() -> EnterTransition.None
        isTabSwitch() -> fadeIn(tween(SiagaMotion.SHORT))
        else -> fade + slideIntoContainer(
            towards = if (forward) AnimatedContentTransitionScope.SlideDirection.Start else AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = tween(SiagaMotion.MEDIUM, easing = FastOutSlowInEasing),
            initialOffset = { it / 6 },
        )
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.screenExit(forward: Boolean): ExitTransition {
    val fade = fadeOut(tween(SiagaMotion.SHORT))
    return when {
        fromSplash() -> ExitTransition.None
        isTabSwitch() -> fadeOut(tween(SiagaMotion.SHORT - 40))
        else -> fade + slideOutOfContainer(
            towards = if (forward) AnimatedContentTransitionScope.SlideDirection.Start else AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = tween(SiagaMotion.MEDIUM, easing = FastOutSlowInEasing),
            targetOffset = { it / 10 },
        ) + scaleOut(tween(SiagaMotion.MEDIUM), targetScale = 0.98f)
    }
}
