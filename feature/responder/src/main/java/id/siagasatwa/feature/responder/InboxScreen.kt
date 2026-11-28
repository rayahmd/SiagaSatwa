package id.siagasatwa.feature.responder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.siagasatwa.core.data.domain.Regions
import id.siagasatwa.core.data.repository.ReportRepository
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.ui.component.BackButton
import id.siagasatwa.core.ui.component.RiskBadge
import id.siagasatwa.core.ui.component.TagChip
import id.siagasatwa.core.ui.component.formatCoord
import id.siagasatwa.core.ui.component.formatRelative
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.InkSubtle
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SiagaTheme
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintLime
import id.siagasatwa.feature.map.NearbyReportsMap
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class InboxViewModel @Inject constructor(private val repository: ReportRepository) : ViewModel() {
    val reports = repository.observeInbox().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            repository.seedDemoIfNeeded()
            repository.refreshInbox()
        }
    }
    fun setStatus(id: String, status: ReportStatus) = viewModelScope.launch { repository.setStatus(id, status) }
}

private val actionable = setOf(ReportStatus.SUBMITTED, ReportStatus.RECEIVED)

/** F12: inbox petugas, diurutkan menurut level triase, dengan Verifikasi / Tugaskan / Tolak. */
@Composable
fun InboxScreen(onBack: () -> Unit, mapsEnabled: Boolean, viewModel: InboxViewModel = hiltViewModel()) {
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    LazyColumn(
        Modifier.fillMaxSize().background(SurfaceMuted),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Header(reports, onBack) }
        item {
            Column(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Peta laporan sekitar", style = MaterialTheme.typography.titleSmall)
                    Text("Radius 5 km · khusus petugas", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                }
                NearbyReportsMap(
                    reports = reports,
                    centerLat = Regions.DEMO.settlementLat,
                    centerLng = Regions.DEMO.settlementLng,
                    mapsEnabled = mapsEnabled,
                    modifier = Modifier.fillMaxWidth().height(180.dp),
                )
            }
        }
        items(reports, key = { it.id }) { r ->
            InboxCard(r, onStatus = { viewModel.setStatus(r.id, it) }, modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

@Composable
private fun Header(reports: List<Report>, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(ForestGreen, RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .statusBarsPadding().padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack, tint = Color.White)
            TagChip("Petugas · BKSDA", Color(0x29FFFFFF), Color.White)
        }
        Column(Modifier.padding(start = 12.dp)) {
            Text("Inbox Petugas", style = MaterialTheme.typography.displaySmall, color = Color.White)
            Text("Diurutkan menurut level triase", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD9EBD3))
        }
        Row(Modifier.padding(start = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Counter(reports.count { it.status in actionable }, "Perlu tindakan", Modifier.weight(1f))
            Counter(reports.count { it.status == ReportStatus.VERIFIED }, "Terverifikasi", Modifier.weight(1f))
            Counter(reports.count { it.status == ReportStatus.HANDLED }, "Ditugaskan", Modifier.weight(1f))
        }
    }
}

@Composable
private fun Counter(n: Int, label: String, modifier: Modifier) {
    Column(modifier.background(Color(0x1FFFFFFF), RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 8.dp)) {
        Text(n.toString(), style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InboxCard(r: Report, onStatus: (ReportStatus) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            RiskBadge(r.riskLevel)
            Text("${formatRelative(r.occurredAtMillis)} · ${r.displayCode}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
        }
        Text("${r.title} — ${r.eventType.label.lowercase()}", style = MaterialTheme.typography.titleMedium)
        Text("Alasan: ${r.riskReason}", style = MaterialTheme.typography.bodySmall, color = InkSubtle)
        if (r.description.isNotBlank()) Text(r.description, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            r.topSpecies?.let { TagChip("Saran AI: ${it.species} ${(it.confidence * 100).roundToInt()}%", TintLime, SiagaTheme.status.observasiText) }
            val lat = r.animalLat ?: r.reporterLat
            val lng = r.animalLng ?: r.reporterLng
            TagChip("${formatCoord(lat)}, ${formatCoord(lng)}" + (r.uncertaintyM?.let { " · ±${it.roundToInt()} m" } ?: ""), SurfaceMuted)
        }
        if (r.status in actionable) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = { onStatus(ReportStatus.VERIFIED) }, modifier = Modifier.weight(1f).height(48.dp), shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ActionPink),
                ) { Text("Verifikasi", style = MaterialTheme.typography.labelMedium) }
                Button(
                    onClick = { onStatus(ReportStatus.HANDLED) }, modifier = Modifier.weight(1f).height(48.dp), shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Ink),
                ) { Text("Tugaskan", style = MaterialTheme.typography.labelMedium) }
                OutlinedButton(onClick = { onStatus(ReportStatus.REJECTED) }, modifier = Modifier.weight(1f).height(48.dp), shape = CircleShape) {
                    Text("Tolak", style = MaterialTheme.typography.labelMedium, color = Ink)
                }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().background(SurfaceMuted, CircleShape).padding(start = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(r.status.label, style = MaterialTheme.typography.labelMedium)
                val next = when (r.status) {
                    ReportStatus.VERIFIED -> ReportStatus.HANDLED to "Tugaskan"
                    ReportStatus.HANDLED -> ReportStatus.CLOSED to "Selesaikan"
                    ReportStatus.REJECTED, ReportStatus.CLOSED -> ReportStatus.RECEIVED to "Buka lagi"
                    else -> null
                }
                next?.let { (status, label) ->
                    TextButton(onClick = { onStatus(status) }, modifier = Modifier.height(48.dp)) { Text(label, color = PinkDeep) }
                }
            }
        }
    }
}
