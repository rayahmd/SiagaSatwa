package id.siagasatwa.feature.report.sent

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.siagasatwa.core.data.local.UserPreferences
import id.siagasatwa.core.data.repository.ReportRepository
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.model.SyncState
import id.siagasatwa.core.ui.component.OutlinePillButton
import id.siagasatwa.core.ui.component.PillButton
import id.siagasatwa.core.ui.component.StatusArt
import id.siagasatwa.core.ui.component.StatusIllustration
import id.siagasatwa.core.ui.component.formatClock
import id.siagasatwa.core.ui.component.riskTextColor
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.InkSubtle
import id.siagasatwa.core.ui.theme.Outline
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.TintLime
import id.siagasatwa.core.ui.theme.TintPink
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SentViewModel @Inject constructor(
    savedState: SavedStateHandle,
    repository: ReportRepository,
    private val prefs: UserPreferences,
) : ViewModel() {
    private val id: String = checkNotNull(savedState["id"])
    val report = repository.observe(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val notify = prefs.settings.map { it.notifyStatusChanges }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    fun setNotify(on: Boolean) = viewModelScope.launch { prefs.setNotify(on) }
}

@Composable
fun SentScreen(onClose: () -> Unit, onOpenReport: (String) -> Unit, viewModel: SentViewModel = hiltViewModel()) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    val notify by viewModel.notify.collectAsStateWithLifecycle()
    val r = report ?: return
    val offline = r.status == ReportStatus.SUBMITTED && r.syncState != SyncState.SYNCED

    Column(
        Modifier.fillMaxSize().background(Color.White).statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) { Icon(Icons.Rounded.Close, contentDescription = "Tutup") }
        }
        Box(Modifier.fillMaxWidth().height(150.dp).background(TintPink, RoundedCornerShape(32.dp)), contentAlignment = Alignment.Center) {
            StatusIllustration(StatusArt.SENT, Modifier.size(160.dp, 133.dp))
        }
        Text(if (offline) "Laporan Tersimpan" else "Laporan Terkirim!", style = MaterialTheme.typography.displaySmall)
        Text(
            if (offline) "Belum ada sinyal. Laporan akan terkirim otomatis begitu ponsel tersambung, dengan waktu kejadian asli."
            else "Terima kasih. Laporanmu sudah diterima petugas dan tim respon desa. Hanya kamu dan petugas yang bisa melihatnya.",
            style = MaterialTheme.typography.bodyMedium,
            color = InkMuted,
        )
        SummaryCard(r)
        Timeline(r, offline)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Kabari saya saat status berubah", style = MaterialTheme.typography.labelMedium)
            Switch(
                checked = notify,
                onCheckedChange = viewModel::setNotify,
                colors = SwitchDefaults.colors(checkedTrackColor = ActionPink),
            )
        }
        Spacer(Modifier.height(4.dp))
        PillButton("Lihat laporan", onClick = { onOpenReport(r.id) })
        OutlinePillButton("Kembali ke Beranda", onClick = onClose, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun SummaryCard(r: Report) {
    Column(Modifier.fillMaxWidth().background(TintLime, RoundedCornerShape(22.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row {
            Cell("ID laporan", r.displayCode, Ink, Modifier.weight(1f))
            Cell("Urgensi", r.riskLevel.label, riskTextColor(r.riskLevel), Modifier.weight(1f))
        }
        Row {
            Cell("Satwa", r.title, Ink, Modifier.weight(1f))
            Cell("Waktu", formatClock(r.occurredAtMillis), Ink, Modifier.weight(1f))
        }
        if (r.locationLabel.isNotBlank()) {
            Cell("Lokasi", r.locationLabel, Ink, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Cell(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = InkSubtle)
        Text(value, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
private fun Timeline(r: Report, offline: Boolean) {
    val steps = if (offline) {
        listOf("Tersimpan di ponsel", "Menunggu sinyal", "Diterima petugas", "Selesai")
    } else {
        listOf(
            ReportStatus.RECEIVED.label,
            ReportStatus.VERIFIED.label,
            ReportStatus.HANDLED.label,
            ReportStatus.EN_ROUTE.label,
            ReportStatus.ON_SITE.label,
            ReportStatus.CLOSED.label,
        )
    }
    val current = when {
        offline -> 1
        r.status == ReportStatus.RECEIVED -> 1
        r.status == ReportStatus.VERIFIED -> 2
        r.status == ReportStatus.HANDLED -> 3
        r.status == ReportStatus.EN_ROUTE -> 4
        r.status == ReportStatus.ON_SITE -> 5
        r.status == ReportStatus.CLOSED -> 6
        else -> 1
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        steps.forEachIndexed { i, label ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    i < current -> Box(Modifier.size(28.dp).background(Ink, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                    i == current -> Box(Modifier.size(28.dp).background(TintPink, CircleShape).border(3.dp, ActionPink, CircleShape))
                    else -> Box(Modifier.size(28.dp).border(2.dp, Outline, CircleShape))
                }
                Text(label, style = MaterialTheme.typography.labelMedium, color = if (i <= current) Ink else InkMuted, modifier = Modifier.weight(1f))
                if (i == current) Text(if (offline) "Antre" else "Diproses", style = MaterialTheme.typography.labelSmall, color = PinkDeep)
            }
        }
    }
}
