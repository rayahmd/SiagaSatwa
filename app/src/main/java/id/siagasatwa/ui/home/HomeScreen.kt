package id.siagasatwa.ui.home

import androidx.compose.foundation.background
import id.siagasatwa.core.ui.component.appearIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import id.siagasatwa.core.data.domain.Regions
import id.siagasatwa.core.data.auth.AuthRepository
import id.siagasatwa.core.data.local.UserPreferences
import id.siagasatwa.core.data.repository.ReportRepository
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.ui.component.AnimalIllustration
import id.siagasatwa.core.ui.component.formatRelative
import id.siagasatwa.core.ui.component.toAnimal
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.Divider
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.InkSubtle
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.feature.safety.SafetyGuides
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    repository: ReportRepository,
    auth: AuthRepository,
    private val prefs: UserPreferences,
) : ViewModel() {
    val latest = repository.observeMine().map { it.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val user = auth.currentUser.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Jumlah laporan yang statusnya berubah sejak terakhir dilihat (titik merah di lonceng). */
    val unseen = combine(repository.observeMine(), prefs.lastSeenStatusAt) { reports, seen ->
        reports.count { it.updatedAtMillis > seen && it.status !in setOf(ReportStatus.SUBMITTED, ReportStatus.RECEIVED) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    init {
        viewModelScope.launch {
            repository.seedDemoIfNeeded()
            repository.refreshMine()
        }
    }

    fun markSeen() = viewModelScope.launch { prefs.markStatusSeen() }
}

/** Beranda warga: tidak menampilkan laporan orang lain (laporan sekitar khusus petugas). */
@Composable
fun HomeScreen(
    onLapor: () -> Unit,
    onOpenReport: (String) -> Unit,
    onAllReports: () -> Unit,
    onGuide: (Int) -> Unit,
    onAccount: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val latest by viewModel.latest.collectAsStateWithLifecycle()
    val user by viewModel.user.collectAsStateWithLifecycle()
    val unseen by viewModel.unseen.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onAccount, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Menu, contentDescription = "Akun saya", tint = Ink)
            }
            Box(Modifier.padding(end = 12.dp)) {
                IconButton(
                    onClick = { viewModel.markSeen(); onAllReports() },
                    modifier = Modifier.size(48.dp).background(SurfaceMuted, CircleShape),
                ) {
                    Icon(
                        Icons.Rounded.NotificationsNone,
                        contentDescription = if (unseen > 0) "Notifikasi: $unseen status laporan baru" else "Notifikasi",
                        tint = Ink,
                    )
                }
                if (unseen > 0) Box(Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 13.dp).size(8.dp).background(ActionPink, CircleShape))
            }
        }
        HorizontalDivider(color = Divider.copy(alpha = 0.5f))
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Halo, ${user?.firstName ?: "warga"}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Ink,
                    maxLines = 1,
                )
                Text(
                    "Lihat satwa liar hari ini?",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkMuted,
                    maxLines = 1,
                )
            }
            LaporCard(onLapor, Modifier.padding(horizontal = 20.dp))
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Laporan terakhirmu", style = MaterialTheme.typography.titleMedium)
                    Text("Semua", style = MaterialTheme.typography.labelMedium, color = PinkDeep,
                        modifier = Modifier.clickable(role = Role.Button, onClick = onAllReports).padding(10.dp))
                }
                latest?.let { LatestCard(it) { onOpenReport(it.id) } }
                    ?: Text("Belum ada laporan. Laporanmu akan muncul di sini.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
            }
            Text("Panduan aman", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 20.dp))
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(SafetyGuides.all) { i, g ->
                    Column(
                        Modifier.appearIn(i, offsetDp = 10).width(140.dp).height(188.dp).clip(RoundedCornerShape(24.dp)).background(g.animal.tint)
                            .clickable(role = Role.Button) { onGuide(i) },
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(g.heading, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(14.dp))
                        AnimalIllustration(g.animal, Modifier.fillMaxWidth().height(110.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LaporCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().heightIn(min = 150.dp).clip(RoundedCornerShape(28.dp)).background(ActionPink)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(Modifier.size(170.dp).align(Alignment.BottomEnd).offset(x = 40.dp, y = 50.dp).background(Color(0xFFE0638E), CircleShape))
        Box(Modifier.size(110.dp).align(Alignment.BottomEnd).offset(x = 10.dp, y = 40.dp).background(Color(0xFFB32F5C), CircleShape))
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Lapor Cepat", style = MaterialTheme.typography.titleLarge, color = Color.White)
            Text("Kurang dari 1 menit. Lokasi GPS terkunci otomatis.", style = MaterialTheme.typography.bodySmall, color = Color.White, modifier = Modifier.width(210.dp))
            Row(
                Modifier.padding(top = 8.dp).background(Color.White, CircleShape).padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("LAPOR", style = MaterialTheme.typography.labelLarge, color = PinkDeep)
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = PinkDeep, modifier = Modifier.size(14.dp))
            }
        }
    }
}

private val steps = listOf(
    ReportStatus.RECEIVED,
    ReportStatus.VERIFIED,
    ReportStatus.HANDLED,
    ReportStatus.EN_ROUTE,
    ReportStatus.ON_SITE,
    ReportStatus.CLOSED,
)

@Composable
private fun LatestCard(r: Report, onClick: () -> Unit) {
    val animal = r.animalGroup.toAnimal()
    val photoModel: Any? = r.mediaPaths.firstOrNull()?.let { path ->
        if (path.startsWith("http")) path else File(path).takeIf { it.exists() }
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(animal.tint).clickable(role = Role.Button, onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)).background(Color.White), contentAlignment = Alignment.BottomCenter) {
            if (photoModel != null) {
                AsyncImage(model = photoModel, contentDescription = "Foto laporan", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                AnimalIllustration(animal, Modifier.size(64.dp, 52.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(r.title, style = MaterialTheme.typography.titleSmall)
            val reached = steps.indexOf(r.status)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                steps.forEachIndexed { i, _ ->
                    Box(
                        Modifier.weight(1f).height(5.dp).clip(CircleShape)
                            .background(
                                when {
                                    i < reached || (i == reached && r.status == ReportStatus.CLOSED) -> Ink
                                    i == reached -> ActionPink
                                    else -> Color.White
                                },
                            ),
                    )
                }
            }
            Text("${r.status.label} · ${formatRelative(r.occurredAtMillis)}", style = MaterialTheme.typography.bodySmall, color = InkSubtle)
        }
    }
}
