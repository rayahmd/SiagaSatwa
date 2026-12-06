package id.siagasatwa.feature.report.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import id.siagasatwa.core.data.local.UserPreferences
import id.siagasatwa.core.data.repository.ReportRepository
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.ui.component.AnimalIllustration
import id.siagasatwa.core.ui.component.BackButton
import id.siagasatwa.core.ui.component.PillButton
import id.siagasatwa.core.ui.component.RiskBadge
import id.siagasatwa.core.ui.component.TagChip
import id.siagasatwa.core.ui.component.formatClock
import id.siagasatwa.core.ui.component.formatDateTime
import id.siagasatwa.core.ui.component.toAnimal
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.Outline
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SiagaTheme
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintLime
import id.siagasatwa.core.ui.theme.TintPink
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class ReportDetailViewModel @Inject constructor(
    savedState: SavedStateHandle,
    repository: ReportRepository,
    private val prefs: UserPreferences,
) : ViewModel() {
    private val id: String = checkNotNull(savedState["id"])
    val report = repository.observe(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val following = prefs.settings.map { it.notifyStatusChanges }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    fun toggleFollow() = viewModelScope.launch { prefs.setNotify(!following.value) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportDetailScreen(
    onBack: () -> Unit,
    onOpenGuide: () -> Unit,
    onSendUpdate: () -> Unit,
    viewModel: ReportDetailViewModel = hiltViewModel(),
) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    val following by viewModel.following.collectAsStateWithLifecycle()
    val r = report ?: return
    val animal = r.animalGroup.toAnimal()
    val photoModel: Any? = r.mediaPaths.firstOrNull()?.let { path ->
        if (path.startsWith("http")) path else File(path).takeIf { it.exists() }
    }

    Column(Modifier.fillMaxSize().background(Color.White)) {
        Box(Modifier.fillMaxWidth().height(300.dp)) {
            if (photoModel != null) {
                AsyncImage(
                    model = photoModel,
                    contentDescription = "Foto bukti laporan",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                        .background(animal.tint),
                )
                BackButton(onBack, Modifier.statusBarsPadding().padding(12.dp).background(Color.White, CircleShape))
            } else {
                Box(
                    Modifier.align(Alignment.TopEnd).fillMaxHeight().fillMaxWidth(0.74f)
                        .background(animal.tint, RoundedCornerShape(bottomStart = 40.dp)),
                )
                AnimalIllustration(animal, Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 12.dp).size(300.dp, 240.dp))
                BackButton(onBack, Modifier.statusBarsPadding().padding(8.dp))
            }
            RiskBadge(r.riskLevel, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(20.dp))
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.AccessTime, contentDescription = null, tint = InkMuted, modifier = Modifier.size(16.dp))
                Text("Laporanmu · ${formatDateTime(r.occurredAtMillis)}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
            }
            Text(r.title, style = MaterialTheme.typography.headlineMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                r.topSpecies?.let {
                    TagChip(
                        if (it.isManual) "Input manual pelapor" else "Saran AI · ${(it.confidence * 100).roundToInt()}% yakin",
                        TintLime,
                        SiagaTheme.status.observasiText,
                    )
                    TagChip(if (it.isProtected) "Dilindungi" else "Tidak dilindungi", SurfaceMuted)
                }
                TagChip(r.status.label, TintPink, PinkDeep)
            }
            if (r.description.isNotBlank()) {
                Text(r.description, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
            }
            Row(
                Modifier.fillMaxWidth().background(SiagaTheme.status.daruratTint, RoundedCornerShape(16.dp)).padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = SiagaTheme.status.daruratText, modifier = Modifier.size(16.dp))
                Text("Triase ${r.riskLevel.label}: ${r.riskReason}", style = MaterialTheme.typography.bodySmall, color = SiagaTheme.status.daruratText)
            }
            if (r.status == ReportStatus.REJECTED) {
                Text(
                    "Ditolak petugas${r.rejectReason?.let { ": $it" } ?: ""}. Kamu bisa melapor lagi dengan foto yang lebih jelas.",
                    style = MaterialTheme.typography.bodySmall, color = InkMuted,
                    modifier = Modifier.fillMaxWidth().background(SurfaceMuted, RoundedCornerShape(16.dp)).padding(12.dp),
                )
            }
            r.assignment?.let { a ->
                val progressLine = listOfNotNull(
                    r.enRouteAtMillis?.let { "Berangkat ${formatClock(it)}" },
                    r.arrivedAtMillis?.let { "Tiba di lokasi ${formatClock(it)}" },
                    r.resolvedAtMillis?.let { "Selesai ${formatClock(it)}" },
                ).joinToString(" · ")
                Text(
                    "${a.team.label} ditugaskan · perkiraan tiba ±${a.team.etaMinutes} menit" +
                        (if (a.instructions.isNotEmpty()) "\n${a.instructions.joinToString(", ")}" else "") +
                        (if (progressLine.isNotBlank()) "\n$progressLine" else ""),
                    style = MaterialTheme.typography.bodySmall, color = SiagaTheme.status.observasiText,
                    modifier = Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Color(0xFFE3EEDB), RoundedCornerShape(16.dp)).padding(12.dp),
                )
            }
            if (r.status == ReportStatus.CLOSED && (!r.resolutionOutcome.isNullOrBlank() || !r.resolutionNote.isNullOrBlank())) {
                Text(
                    buildString {
                        append("Hasil penanganan: ")
                        append(r.resolutionOutcome ?: "Selesai ditangani")
                        r.resolutionNote?.takeIf { it.isNotBlank() }?.let { append("\n$it") }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SiagaTheme.status.observasiText,
                    modifier = Modifier.fillMaxWidth().background(TintLime, RoundedCornerShape(16.dp)).padding(12.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("${r.count ?: 1} ekor", "Jumlah", Modifier.weight(1f))
                Stat(r.estimatedDistanceM?.let { "${it.roundToInt()} m" } ?: "—", "Jarak", Modifier.weight(1f))
                Stat(r.confirmationsCount.toString(), "Konfirmasi", Modifier.weight(1f))
            }
            if (r.status != ReportStatus.CLOSED && r.status != ReportStatus.REJECTED) {
                Text(
                    "+ Kirim update situasi",
                    style = MaterialTheme.typography.labelMedium,
                    color = ActionPink,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onSendUpdate).padding(vertical = 10.dp),
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PillButton("Panduan aman", onClick = onOpenGuide, modifier = Modifier.weight(1f))
            IconButton(
                onClick = viewModel::toggleFollow,
                modifier = Modifier.size(54.dp)
                    .background(if (following) TintPink else androidx.compose.ui.graphics.Color.White, CircleShape)
                    .border(1.5.dp, if (following) ActionPink else Outline, CircleShape),
            ) {
                Icon(
                    if (following) Icons.Rounded.Notifications else Icons.Rounded.NotificationsNone,
                    contentDescription = if (following) "Berhenti mengikuti laporan" else "Ikuti laporan ini",
                    tint = if (following) ActionPink else androidx.compose.ui.graphics.Color(0xFF1B1B1B),
                )
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(modifier.background(SurfaceMuted, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
    }
}
