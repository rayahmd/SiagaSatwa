package id.siagasatwa.feature.responder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagasatwa.core.ui.component.OutlinePillButton
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintPink
import id.siagasatwa.core.ui.theme.TintSage

private val Muted = Color(0xFF53564E)
private val HeaderCard = Color(0xFF376849)

/** 18 — Akun Petugas: profil, akses, ringkasan inbox, keluar. */
@Composable
fun OfficerAccountScreen(onLoggedOut: () -> Unit, viewModel: OfficerAccountViewModel = hiltViewModel()) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(SurfaceMuted).verticalScroll(rememberScrollState())) {
        Column(
            Modifier.fillMaxWidth().background(ForestGreen).statusBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "SIAGASATWA · PETUGAS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = Color.White, modifier = Modifier.padding(top = 6.dp).background(HeaderCard, RoundedCornerShape(15.dp)).padding(horizontal = 12.dp, vertical = 7.dp),
            )
            Text("Akun Petugas", style = MaterialTheme.typography.displaySmall, color = Color.White)
            Text("Profil dan akses penanganan laporan warga.", style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), color = TintSage)
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp).background(HeaderCard, RoundedCornerShape(20.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(56.dp, 48.dp).background(TintSage, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Text(user?.initials ?: "BK", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = ForestGreen)
                }
                Column {
                    Text(user?.name ?: "Petugas BKSDA", style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp), color = Color.White)
                    Text(
                        listOfNotNull("Ruang kerja Way Kambas", user?.email).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall, color = TintSage,
                    )
                }
            }
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Akses petugas", style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp), color = Ink, modifier = Modifier.padding(top = 4.dp))
            Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(21.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Access("Wilayah kerja", "Way Kambas dan sekitarnya")
                HorizontalDivider(color = Color(0xFFE8EAE2))
                Access("Penanganan laporan", "Verifikasi laporan dan tugaskan tim respons")
                HorizontalDivider(color = Color(0xFFE8EAE2))
                Access("Akses lokasi", "Koordinat presisi hanya untuk petugas")
            }
            Text("Ringkasan inbox", style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp), color = Ink, modifier = Modifier.padding(top = 8.dp))
            Text("Status laporan di ruang kerja petugas.", style = MaterialTheme.typography.bodySmall, color = Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat(counts.actionable, "Perlu tindakan", TintPink, PinkDeep, PinkDeep, Modifier.weight(1f))
                Stat(counts.verified, "Terverifikasi", Color.White, ForestGreen, Muted, Modifier.weight(1f))
                Stat(counts.assigned, "Ditugaskan", Color.White, ForestGreen, Muted, Modifier.weight(1f))
            }
            OutlinePillButton("Keluar dari akun", onClick = { confirm = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        }
    }
    if (confirm) {
        AlertDialog(
            containerColor = Color.White,
            onDismissRequest = { confirm = false },
            title = { Text(style = MaterialTheme.typography.titleLarge, text = "Keluar dari akun petugas?") },
            confirmButton = { TextButton(onClick = { confirm = false; viewModel.logout(onLoggedOut) }) { Text("Keluar", color = PinkDeep) } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal", color = Ink) } },
        )
    }
}

@Composable
private fun Access(title: String, body: String) {
    Column {
        Text(title, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = Ink)
        Text(body, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal), color = Muted)
    }
}

@Composable
private fun Stat(n: Int, label: String, bg: Color, numberColor: Color, labelColor: Color, modifier: Modifier) {
    Column(modifier.background(bg, RoundedCornerShape(17.dp)).padding(12.dp)) {
        Text(n.toString(), style = MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp), color = numberColor)
        Text(label, style = MaterialTheme.typography.labelSmall, color = labelColor)
    }
}
