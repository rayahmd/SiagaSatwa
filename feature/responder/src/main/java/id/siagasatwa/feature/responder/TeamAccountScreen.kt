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
import id.siagasatwa.core.ui.component.formatCoord
import id.siagasatwa.core.ui.component.formatRelative
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintPink
import id.siagasatwa.core.ui.theme.TintSage

private val TeamMuted = Color(0xFF53564E)
private val TeamHeaderCard = Color(0xFF376849)

/** Akun Tim Lapangan (1 Akun = 1 Tim): identitas tim, ringkasan tugas, dan keluar. */
@Composable
fun TeamAccountScreen(onLoggedOut: () -> Unit, viewModel: TeamAccountViewModel = hiltViewModel()) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val team by viewModel.team.collectAsStateWithLifecycle()
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    val updatingLocation by viewModel.updatingLocation.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(SurfaceMuted)) {
        Column(
            Modifier.fillMaxWidth().background(ForestGreen).statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                "SIAGASATWA · TIM LAPANGAN",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier.background(TeamHeaderCard, RoundedCornerShape(15.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
            )
            Text("Akun Tim", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            Box(
                Modifier.fillMaxWidth().background(ForestGreen, RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 16.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().background(TeamHeaderCard, RoundedCornerShape(20.dp)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(Modifier.size(56.dp, 48.dp).background(TintSage, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                        Text(
                            team?.code ?: user?.initials ?: "TM",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ForestGreen,
                        )
                    }
                    Column {
                        Text(team?.label ?: user?.name ?: "Tim Lapangan", style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp), color = Color.White)
                        Text(
                            listOfNotNull(team?.detail, user?.email).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = TintSage,
                        )
                    }
                }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Identitas tim", style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp), color = Ink, modifier = Modifier.padding(top = 4.dp))
                Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(21.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoRow("Nama tim", team?.label ?: "—")
                    HorizontalDivider(color = Color(0xFFE8EAE2))
                    InfoRow("Kode singkat", team?.code ?: "—")
                    HorizontalDivider(color = Color(0xFFE8EAE2))
                    InfoRow("Keterangan / personel", team?.detail ?: "Tim respons lapangan")
                    HorizontalDivider(color = Color(0xFFE8EAE2))
                    InfoRow("Email akun tim", user?.email ?: team?.accountEmail ?: "—")
                    HorizontalDivider(color = Color(0xFFE8EAE2))
                    val locText = team?.takeIf { it.hasLocation }?.let { t ->
                        val label = t.locationLabel ?: "${formatCoord(t.lat!!)}, ${formatCoord(t.lng!!)}"
                        val whenText = t.locationUpdatedAtMillis?.let { " · ${formatRelative(it)}" }.orEmpty()
                        "$label$whenText"
                    } ?: "Belum tercatat (tekan tombol di bawah untuk kirim GPS)"
                    InfoRow("Posisi terakhir tim", locText)
                }
                ActionButton(
                    text = if (updatingLocation) "Memperbarui posisi GPS…" else "Perbarui posisi GPS tim",
                    bg = ForestGreen,
                    fg = Color.White,
                    onClick = viewModel::updateMyLocation,
                    enabled = !updatingLocation,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Ringkasan tugas", style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp), color = Ink, modifier = Modifier.padding(top = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TeamStat(counts.waiting, "Tugas baru", TintPink, PinkDeep, PinkDeep, Modifier.weight(1f))
                    TeamStat(counts.inProgress, "Berjalan", Color.White, ForestGreen, TeamMuted, Modifier.weight(1f))
                    TeamStat(counts.completed, "Selesai", Color.White, ForestGreen, TeamMuted, Modifier.weight(1f))
                }

                OutlinePillButton("Keluar dari akun", onClick = { confirm = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }
    }

    if (confirm) {
        AlertDialog(
            containerColor = Color.White,
            onDismissRequest = { confirm = false },
            title = { Text(style = MaterialTheme.typography.titleLarge, text = "Keluar dari akun tim?") },
            confirmButton = { TextButton(onClick = { confirm = false; viewModel.logout(onLoggedOut) }) { Text("Keluar", color = PinkDeep) } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal", color = Ink) } },
        )
    }
}

@Composable
private fun InfoRow(title: String, body: String) {
    Column {
        Text(title, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = Ink)
        Text(body, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal), color = TeamMuted)
    }
}

@Composable
private fun TeamStat(n: Int, label: String, bg: Color, numberColor: Color, labelColor: Color, modifier: Modifier) {
    Column(modifier.background(bg, RoundedCornerShape(17.dp)).padding(12.dp)) {
        Text(n.toString(), style = MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp), color = numberColor)
        Text(label, style = MaterialTheme.typography.labelSmall, color = labelColor)
    }
}
