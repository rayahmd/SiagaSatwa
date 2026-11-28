package id.siagasatwa.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import id.siagasatwa.feature.report.ai.AiResultScreen
import id.siagasatwa.feature.report.bidik.BidikScreen
import id.siagasatwa.feature.report.camera.CaptureScreen
import id.siagasatwa.feature.report.detail.ReportDetailScreen
import id.siagasatwa.feature.report.lapor.LaporScreen
import id.siagasatwa.feature.report.list.MyReportsScreen
import id.siagasatwa.feature.report.sent.SentScreen
import id.siagasatwa.feature.responder.InboxScreen
import id.siagasatwa.feature.safety.GuideScreen
import id.siagasatwa.feature.safety.SosScreen
import id.siagasatwa.ui.home.HomeScreen
import id.siagasatwa.ui.onboarding.OnboardingScreen
import id.siagasatwa.ui.splash.SplashScreen

@Composable
fun SiagaNavHost(mapsEnabled: Boolean, nav: NavHostController = rememberNavController()) {
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = route in Routes.tabRoutes

    fun goTab(target: String) = nav.navigate(target) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    Scaffold(
        containerColor = Color.White,
        bottomBar = {
            if (showBar) {
                SiagaBottomBar(
                    current = route,
                    onHome = { goTab(Routes.HOME) },
                    onReports = { goTab(Routes.REPORTS) },
                    onLapor = { nav.navigate(Routes.LAPOR) },
                    onGuide = { goTab(Routes.guide()) },
                    onSos = { goTab(Routes.SOS) },
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(bottom = if (showBar) padding.calculateBottomPadding() else androidx.compose.ui.unit.Dp(0f))) {
            NavHost(navController = nav, startDestination = Routes.SPLASH) {
                composable(Routes.SPLASH) {
                    SplashScreen(onStart = { next ->
                        nav.navigate(next) { popUpTo(Routes.SPLASH) { inclusive = true } }
                    })
                }
                composable(Routes.ONBOARDING) {
                    OnboardingScreen(
                        onCitizen = { nav.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING) { inclusive = true } } },
                        onOfficer = { nav.navigate(Routes.INBOX) { popUpTo(Routes.ONBOARDING) { inclusive = true } } },
                    )
                }
                composable(Routes.HOME) {
                    HomeScreen(
                        onLapor = { nav.navigate(Routes.LAPOR) },
                        onOpenReport = { nav.navigate(Routes.detail(it)) },
                        onAllReports = { goTab(Routes.REPORTS) },
                        onGuide = { goTab(Routes.guide(it)) },
                    )
                }
                composable(Routes.REPORTS) { MyReportsScreen(onOpen = { nav.navigate(Routes.detail(it)) }) }
                composable(Routes.GUIDE, arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 })) {
                    GuideScreen(onOpenSos = { goTab(Routes.SOS) }, initialTab = it.arguments?.getInt("tab") ?: 0)
                }
                composable(Routes.SOS) { SosScreen() }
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
                    CaptureScreen(onClose = { nav.popBackStack() }, onCaptured = { nav.popBackStack() })
                }
                composable(Routes.BIDIK) {
                    BidikScreen(onClose = { nav.popBackStack() }, onDone = { nav.popBackStack() })
                }
                composable(Routes.AI) {
                    AiResultScreen(onBack = { nav.popBackStack() }, onOpenGuide = { nav.navigate(Routes.guide()) })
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
                composable(Routes.INBOX) {
                    InboxScreen(
                        onBack = { nav.navigate(Routes.ONBOARDING) { popUpTo(Routes.INBOX) { inclusive = true } } },
                        mapsEnabled = mapsEnabled,
                    )
                }
            }
        }
    }
}
