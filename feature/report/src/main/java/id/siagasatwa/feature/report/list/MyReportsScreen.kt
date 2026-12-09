package id.siagasatwa.feature.report.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import id.siagasatwa.core.ui.component.appearIn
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
import id.siagasatwa.core.ui.component.formatDateTime
import id.siagasatwa.core.ui.component.toAnimal
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.Divider
import id.siagasatwa.core.ui.theme.Ink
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

private enum class MyReportCategory(val label: String) {
    ALL("Semua"),
    PENDING("Menunggu verifikasi"),
    IN_PROGRESS("Diproses"),
    CLOSED("Selesai"),
    REJECTED("Tidak valid"),
}

private fun Report.matches(cat: MyReportCategory): Boolean = when (cat) {
    MyReportCategory.ALL -> true
    MyReportCategory.PENDING -> status == ReportStatus.SUBMITTED || status == ReportStatus.RECEIVED
    MyReportCategory.IN_PROGRESS -> status in setOf(ReportStatus.VERIFIED, ReportStatus.HANDLED, ReportStatus.EN_ROUTE, ReportStatus.ON_SITE)
    MyReportCategory.CLOSED -> status == ReportStatus.CLOSED
    MyReportCategory.REJECTED -> status == ReportStatus.REJECTED
}

/** Laporan Saya: warga hanya melihat laporannya sendiri; dipisahkan & bisa difilter per kategori status. */
@Composable
fun MyReportsScreen(onOpen: (String) -> Unit, viewModel: MyReportsViewModel = hiltViewModel()) {
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    var selectedCategory by remember { mutableStateOf(MyReportCategory.ALL) }
    val filtered = reports.filter { it.matches(selectedCategory) }
    val sections = remember(reports) {
        listOf(
            MyReportCategory.PENDING,
            MyReportCategory.IN_PROGRESS,
            MyReportCategory.CLOSED,
            MyReportCategory.REJECTED,
        ).mapNotNull { cat ->
            val list = reports.filter { it.matches(cat) }
            if (list.isEmpty()) null else cat to list
        }
    }

    Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column {
                Text("Laporan Saya", style = MaterialTheme.typography.headlineMedium)
                Text("Hanya kamu dan petugas yang bisa melihat laporan ini", style = MaterialTheme.typography.bodySmall, color = InkMuted)
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MyReportCategory.entries.forEach { cat ->
                    val on = cat == selectedCategory
                    val count = if (cat == MyReportCategory.ALL) reports.size else reports.count { it.matches(cat) }
                    Text(
                        "${cat.label} ($count)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (on) Color.White else Ink,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (on) ActionPink else SurfaceMuted)
                            .clickable(role = Role.Tab) { selectedCategory = cat }
                            .heightIn(min = 36.dp)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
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
            } else if (selectedCategory == MyReportCategory.ALL) {
                sections.forEach { (cat, list) ->
                    item(key = "header-${cat.name}") {
                        Text(
                            "${cat.label} (${list.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = Ink,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    itemsIndexed(list, key = { _, r -> r.id }) { i, r ->
                        Box(Modifier.animateItem().appearIn(i)) { ReportRow(r) { onOpen(r.id) } }
                    }
                }
            } else if (filtered.isEmpty()) {
                item {
                    Text(
                        "Belum ada laporan di kategori ${selectedCategory.label.lowercase()}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            } else {
                itemsIndexed(filtered, key = { _, r -> r.id }) { i, r ->
                    Box(Modifier.animateItem().appearIn(i)) { ReportRow(r) { onOpen(r.id) } }
                }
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
            Text("${formatDateTime(r.occurredAtMillis)} · $detail", style = MaterialTheme.typography.bodySmall, color = InkMuted)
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
