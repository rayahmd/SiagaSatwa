package id.siagasatwa.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import id.siagasatwa.core.data.local.UserPreferences
import id.siagasatwa.core.model.UserRole
import id.siagasatwa.feature.account.OfficerCodePanel
import id.siagasatwa.core.ui.component.PillButton
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.InkSubtle
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintLime
import id.siagasatwa.core.ui.theme.TintPeach
import id.siagasatwa.core.ui.theme.TintPink
import id.siagasatwa.core.ui.theme.TintSage
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(private val prefs: UserPreferences) : ViewModel() {
    /** Disimpan di viewModelScope (thread utama) lalu [onDone] dipanggil untuk navigasi. */
    fun finish(consent: Boolean, anonymous: Boolean, role: UserRole, onDone: () -> Unit) {
        viewModelScope.launch {
            prefs.completeOnboarding(consent, anonymous, role)
            onDone()
        }
    }
}

private data class Perm(val name: String, val why: String, val icon: ImageVector, val tint: Color, val permissions: List<String>)

/** Onboarding izin + persetujuan data sesuai UU No. 27/2022 (PDP). */
@Composable
fun OnboardingScreen(onCitizen: () -> Unit, onOfficer: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val perms = remember {
        buildList {
            add(Perm("Lokasi", "Wajib. Mengunci titik laporan secara otomatis.", Icons.Rounded.Place, TintLime,
                listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)))
            add(Perm("Kamera", "Foto bukti dan fitur Bidik Satwa.", Icons.Rounded.PhotoCamera, TintPink, listOf(Manifest.permission.CAMERA)))
            if (Build.VERSION.SDK_INT >= 33) {
                add(Perm("Notifikasi", "Peringatan satwa dan status laporan.", Icons.Rounded.Notifications, TintPeach, listOf(Manifest.permission.POST_NOTIFICATIONS)))
            }
            add(Perm("Mikrofon", "Opsional, untuk rekaman suara.", Icons.Rounded.Mic, TintSage, listOf(Manifest.permission.RECORD_AUDIO)))
        }
    }
    val enabled = remember { mutableStateListOf(*perms.map { it.name != "Mikrofon" }.toTypedArray()) }
    var consent by remember { mutableStateOf(false) }
    var anonymous by remember { mutableStateOf(false) }
    var officerDialog by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        viewModel.finish(consent, anonymous, UserRole.WARGA, onCitizen)
    }

    Column(
        Modifier.fillMaxSize().background(Color.White).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text("IZIN & PRIVASI", style = MaterialTheme.typography.labelSmall, color = PinkDeep)
            Text("Sebelum\nmulai", style = MaterialTheme.typography.displaySmall)
            Text("SiagaSatwa butuh beberapa izin agar laporanmu cepat sampai ke petugas.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        perms.forEachIndexed { i, p ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).background(SurfaceMuted, RoundedCornerShape(20.dp))
                    .clickable(role = Role.Switch) { enabled[i] = !enabled[i] }.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(48.dp).background(p.tint, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                    Icon(p.icon, contentDescription = null)
                }
                Column(Modifier.weight(1f)) {
                    Text(p.name, style = MaterialTheme.typography.titleSmall)
                    Text(p.why, style = MaterialTheme.typography.labelSmall, color = InkSubtle)
                }
                Switch(checked = enabled[i], onCheckedChange = { enabled[i] = it }, colors = SwitchDefaults.colors(checkedTrackColor = ActionPink))
            }
        }
        Column(Modifier.fillMaxWidth().background(TintLime, RoundedCornerShape(22.dp)).padding(14.dp)) {
            Row(Modifier.clickable(role = Role.Checkbox) { consent = !consent }, verticalAlignment = Alignment.Top) {
                Checkbox(checked = consent, onCheckedChange = { consent = it }, colors = CheckboxDefaults.colors(checkedColor = ActionPink))
                Text(
                    buildAnnotatedString {
                        append("Saya setuju lokasi, foto, dan waktu laporan dipakai untuk mitigasi konflik dan riset konservasi, sesuai ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("UU No. 27/2022 tentang Pelindungan Data Pribadi") }
                        append(". Akun bisa dihapus kapan saja.")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Switch) { anonymous = !anonymous }.padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Lapor sebagai anonim", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                Switch(checked = anonymous, onCheckedChange = { anonymous = it }, colors = SwitchDefaults.colors(checkedTrackColor = ActionPink))
            }
        }
        PillButton(
            text = "Setuju & lanjut",
            enabled = consent && enabled[0],
            onClick = {
                val requested = perms.filterIndexed { i, _ -> enabled[i] }.flatMap { it.permissions }
                launcher.launch(requested.toTypedArray())
            },
        )
        if (officerDialog) {
            OfficerCodePanel(
                onCancel = { officerDialog = false },
                onOfficer = { viewModel.finish(consent = true, anonymous = false, role = UserRole.PETUGAS, onDone = onOfficer) },
            )
        } else {
            Text(
                "Masuk sebagai Petugas",
                style = MaterialTheme.typography.labelMedium,
                color = PinkDeep,
                modifier = Modifier.align(Alignment.CenterHorizontally).clickable(role = Role.Button) { officerDialog = true }.padding(14.dp),
            )
        }
    }
}
