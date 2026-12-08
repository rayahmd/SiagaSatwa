package id.siagasatwa.feature.report.list

import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.itemsIndexed
import id.siagasatwa.core.ui.component.appearIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import id.siagasatwa.core.data.local.UserPreferences
import id.siagasatwa.core.data.repository.ReportRepository
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.model.SyncState
import id.siagasatwa.core.ui.component.AnimalIllustration
import id.siagasatwa.core.ui.component.StatusArt
import id.siagasatwa.core.ui.component.StatusIllustration
import id.siagasatwa.core.ui.component.formatRelative
import id.siagasatwa.core.ui.component.toAnimal
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.Divider
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.SiagaTheme
import id.siagasatwa.core.ui.theme.SurfaceMuted
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MyReportsViewModel @Inject constructor(repository: ReportRepository, prefs: UserPreferences) : ViewModel() {
    val reports = repository.observeMine().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            repository.refreshMine()
            prefs.markStatusSeen()
        }
    }
}

/** Laporan Saya: warga hanya melihat laporannya sendiri; laporan sekitar khusus petugas. */
@Composable
fun MyReportsScreen(onOpen: (String) -> Unit, viewModel: MyReportsViewModel = hiltViewModel()) {
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
            Text("Laporan Saya", style = MaterialTheme.typography.headlineMedium)
            Text("Hanya kamu dan petugas yang bisa melihat laporan ini", style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        HorizontalDivider(color = Divider)
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().background(ActionPink, RoundedCornerShape(24.dp)).padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(reports.size.toString(), style = MaterialTheme.typography.displaySmall, color = Color.White)
                    Text("laporanmu sudah jadi data riset konservasi. Terima kasih!", style = MaterialTheme.typography.bodySmall, color = Color.White)
                }
            }
            if (reports.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        StatusIllustration(StatusArt.EMPTY, Modifier.size(220.dp, 183.dp))
                        Text("Belum ada laporan. Tekan tombol + untuk melapor.", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                    }
                }
            }
            itemsIndexed(reports, key = { _, r -> r.id }) { i, r ->
                Box(Modifier.animateItem().appearIn(i)) { ReportRow(r) { onOpen(r.id) } }
            }
        }
    }
}

@Composable
fun ReportRow(r: Report, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val animal = r.animalGroup.toAnimal()
        val photoModel: Any? = r.mediaPaths.firstOrNull()?.let { path ->
            if (path.startsWith("http")) path else File(path).takeIf { it.exists() }
        }
        Box(
            Modifier.size(84.dp).clip(RoundedCornerShape(22.dp)).background(if (r.status == ReportStatus.REJECTED) SurfaceMuted else animal.tint),
            contentAlignment = if (r.status == ReportStatus.REJECTED) Alignment.Center else Alignment.BottomCenter,
        ) {
            when {
                r.status == ReportStatus.REJECTED -> Icon(Icons.Rounded.Close, contentDescription = null, tint = InkMuted, modifier = Modifier.size(36.dp))
                photoModel != null -> AsyncImage(model = photoModel, contentDescription = "Foto laporan", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else -> AnimalIllustration(animal, Modifier.size(76.dp, 62.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val (label, color) = statusLabel(r)
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = color)
            Text(r.title, style = MaterialTheme.typography.titleSmall)
            val detail = when {
                r.status == ReportStatus.REJECTED && r.rejectReason != null -> r.rejectReason!!.lowercase()
                (r.status == ReportStatus.HANDLED || r.status == ReportStatus.EN_ROUTE) && r.assignment != null -> "${r.assignment!!.team.code} menuju lokasi"
                r.status == ReportStatus.ON_SITE && r.assignment != null -> "${r.assignment!!.team.code} tiba di lokasi"
                r.status == ReportStatus.CLOSED && !r.resolutionOutcome.isNullOrBlank() -> r.resolutionOutcome!!.lowercase()
                else -> r.displayCode
            }
            Text("${formatRelative(r.occurredAtMillis)} · $detail", style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
    }
}

@Composable
private fun statusLabel(r: Report): Pair<String, Color> = when {
    r.syncState != SyncState.SYNCED && r.status == ReportStatus.SUBMITTED -> "Menunggu sinyal" to SiagaTheme.status.waspadaText
    r.status == ReportStatus.RECEIVED -> "Menunggu verifikasi" to ActionPink
    r.status == ReportStatus.REJECTED -> r.status.label to InkMuted
    else -> r.status.label to SiagaTheme.status.observasiText
}
