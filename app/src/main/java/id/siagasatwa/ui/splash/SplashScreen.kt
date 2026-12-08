package id.siagasatwa.ui.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.siagasatwa.core.data.local.UserPreferences
import id.siagasatwa.core.data.auth.AuthRepository
import id.siagasatwa.core.ui.component.Animal
import id.siagasatwa.core.ui.component.AnimalIllustration
import id.siagasatwa.core.ui.component.PillButton
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.ui.nav.Routes
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(prefs: UserPreferences, auth: AuthRepository) : ViewModel() {
    /** Tujuan setelah splash: login dulu; lalu izin (sekali per ponsel), Beranda (warga), Inbox (petugas), atau Tugas (tim). */
    val next = combine(prefs.settings, auth.currentUser) { settings, user ->
        when {
            user == null -> Routes.LOGIN
            user.isOfficer -> Routes.INBOX
            user.isTeam -> Routes.TEAM_TASKS
            !settings.onboardingDone -> Routes.ONBOARDING
            else -> Routes.HOME
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Bila sudah login, langsung lompat ke halaman utama tanpa jeda jaringan atau klik "Mulai". */
    val autoTarget = next.map { route ->
        if (route != null && route != Routes.LOGIN) route else null
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
}

@Composable
fun SplashScreen(onStart: (String) -> Unit, viewModel: SplashViewModel = hiltViewModel()) {
    val next by viewModel.next.collectAsStateWithLifecycle()
    val autoTarget by viewModel.autoTarget.collectAsStateWithLifecycle()

    LaunchedEffect(autoTarget) {
        autoTarget?.let(onStart)
    }
    Box(Modifier.fillMaxSize().background(ForestGreen)) {
        Box(Modifier.size(220.dp).offset(x = 230.dp, y = (-20).dp).background(Color(0xFF2E7044), CircleShape))
        Box(Modifier.size(260.dp).align(Alignment.BottomStart).offset(x = (-70).dp, y = (-60).dp).background(Color(0xFF2E7044), CircleShape))
        AnimalIllustration(Animal.MONKEY, Modifier.statusBarsPadding().padding(start = 8.dp, top = 12.dp).size(140.dp, 115.dp))
        AnimalIllustration(Animal.HORNBILL, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 28.dp).size(200.dp, 175.dp))
        AnimalIllustration(Animal.ELEPHANT, Modifier.align(Alignment.BottomStart).offset(x = (-20).dp, y = (-150).dp).size(220.dp, 180.dp))
        AnimalIllustration(Animal.TIGER, Modifier.align(Alignment.BottomEnd).offset(y = (-150).dp).size(190.dp, 158.dp))

        Column(
            Modifier.align(Alignment.Center).padding(horizontal = 28.dp).offset(y = (-40).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("CITIZEN SCIENCE", style = MaterialTheme.typography.labelLarge, color = Color(0xFFFBE1EA), letterSpacing = 2.4.sp)
            Text("Siaga\nSatwa", style = MaterialTheme.typography.displaySmall, fontSize = 60.sp, lineHeight = 60.sp, color = Color.White, textAlign = TextAlign.Center)
            Text(
                "Lapor satwa liar di sekitarmu, lindungi warga dan hutan.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 280.dp),
            )
        }
        // Tombol "Mulai" hanya tampil bila belum login; pengguna yang sudah login langsung masuk otomatis.
        if (next == Routes.LOGIN) {
            PillButton(
                text = "Mulai",
                onClick = { onStart(Routes.LOGIN) },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 80.dp, vertical = 56.dp),
            )
        }
    }
}
