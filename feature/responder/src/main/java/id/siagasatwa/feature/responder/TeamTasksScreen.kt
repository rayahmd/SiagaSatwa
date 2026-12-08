package id.siagasatwa.feature.responder

import androidx.compose.foundation.background
import id.siagasatwa.core.ui.component.appearIn
import androidx.compose.foundation.lazy.itemsIndexed
import id.siagasatwa.core.ui.component.animatedTabColor
import id.siagasatwa.core.ui.component.tabBounce
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.model.ResponseTeam
import id.siagasatwa.core.ui.component.RiskBadge
import id.siagasatwa.core.ui.component.TagChip
import id.siagasatwa.core.ui.component.formatRelative
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.Divider
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SiagaTheme
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintLime
import id.siagasatwa.core.ui.theme.TintPeach
import id.siagasatwa.core.ui.theme.TintPink
import id.siagasatwa.core.ui.theme.TintSage

enum class TeamTab { TASKS, MAP, ACCOUNT }

/** Navigasi bawah Tim Lapangan: Tugas, Peta, Akun. */
@Composable
fun TeamBottomBar(current: TeamTab?, onTasks: () -> Unit, onMap: () -> Unit, onAccount: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding()) {
        HorizontalDivider(color = Divider)
        Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
            TeamNavItem(Icons.Rounded.AssignmentTurnedIn, "Tugas", current == TeamTab.TASKS, onTasks, Modifier.weight(1f))
            TeamNavItem(Icons.Rounded.Map, "Peta", current == TeamTab.MAP, onMap, Modifier.weight(1f))
            TeamNavItem(Icons.Rounded.Groups, "Akun", current == TeamTab.ACCOUNT, onAccount, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TeamNavItem(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val color = animatedTabColor(active)
    Column(
        modifier.heightIn(min = 56.dp).clickable(role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.tabBounce(active))
        Text(label, fontSize = 11.sp, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp), color = color)
    }
}

private enum class TaskFilter(val label: String) { ACTIVE("Aktif"), DONE("Selesai") }

/** Daftar Tugas Tim Lapangan (1 Akun = 1 Tim). */
@Composable
fun TeamTasksScreen(
    onOpenTask: (String) -> Unit,
    onOpenMap: (String?) -> Unit,
    viewModel: TeamTasksViewModel = hiltViewModel(),
) {
    val team by viewModel.team.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf(TaskFilter.ACTIVE) }

    val counts = tasks.teamCounts()
    val shown = when (filter) {
        TaskFilter.ACTIVE -> tasks.filter { it.isOpen }
        TaskFilter.DONE -> tasks.filter { it.status == ReportStatus.CLOSED }
    }

    Column(Modifier.fillMaxSize().background(SurfaceMuted)) {
        TeamTopBar(
            team = team,
            onRefresh = viewModel::refresh,
            onOpenMap = { onOpenMap(null) },
        )
        Row(
            Modifier.fillMaxWidth().background(SurfaceMuted).padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TaskFilter.entries.forEach { f ->
                val on = f == filter
                val badgeCount = if (f == TaskFilter.ACTIVE) counts.waiting + counts.inProgress else counts.completed
                Pill(
                    text = "${f.label} ($badgeCount)",
                    bg = if (on) ActionPink else Color.White,
                    fg = if (on) Color.White else Ink,
                    onClick = { filter = f },
                )
            }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { TeamCountersStrip(team, counts) }
            if (shown.isEmpty()) {
                item {
                    Column(
                        Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                            .background(Color.White, RoundedCornerShape(24.dp))
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            if (filter == TaskFilter.ACTIVE) "Belum ada tugas aktif" else "Belum ada tugas selesai",
                            style = MaterialTheme.typography.titleMedium,
                            color = Ink,
                        )
                        Text(
                            if (filter == TaskFilter.ACTIVE) {
                                "Tugas yang ditugaskan Petugas Posko untuk tim ini akan muncul otomatis di sini."
                            } else {
                                "Riwayat tugas yang sudah diselesaikan tim akan tampil di sini."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                        )
                    }
                }
            }
            itemsIndexed(shown, key = { _, r -> r.id }) { i, report ->
                TeamTaskCard(
                    report = report,
                    onOpen = { onOpenTask(report.id) },
                    onEnRoute = { viewModel.markEnRoute(report.id) },
                    onOnSite = { viewModel.markOnSite(report.id) },
                    modifier = Modifier.animateItem().appearIn(i).padding(horizontal = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun TeamTopBar(
    team: ResponseTeam?,
    onRefresh: () -> Unit,
    onOpenMap: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(ForestGreen)
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Pill(
                text = "Tim Lapangan · ${team?.code ?: "TM"}",
                bg = Color(0x29FFFFFF),
                fg = Color.White,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Muat ulang tugas", tint = Color.White)
                }
                Pill("Peta Tugas", Color(0x29FFFFFF), Color.White, onClick = onOpenMap)
            }
        }
        Text(team?.label ?: "Tim Lapangan", style = MaterialTheme.typography.headlineMedium, color = Color.White)
    }
}

@Composable
private fun TeamCountersStrip(
    team: ResponseTeam?,
    counts: TeamTaskCounts,
) {
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .background(ForestGreen, RoundedCornerShape(24.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            team?.detail ?: "Ruang kerja penanganan lapangan",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = Color(0xFFD9EBD3),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TeamCounter(counts.waiting, "Tugas baru", Modifier.weight(1f))
            TeamCounter(counts.inProgress, "Berjalan", Modifier.weight(1f))
            TeamCounter(counts.completed, "Selesai", Modifier.weight(1f))
        }
    }
}

@Composable
private fun TeamCounter(n: Int, label: String, modifier: Modifier) {
    Column(modifier.background(Color(0x1FFFFFFF), RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 9.dp)) {
        Text(n.toString(), style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal), color = Color.White)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeamTaskCard(
    report: Report,
    onOpen: () -> Unit,
    onEnRoute: () -> Unit,
    onOnSite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val assignment = report.assignment
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            RiskBadge(report.riskLevel)
            Text(
                "${formatRelative(report.occurredAtMillis).removeSuffix(" lalu")} · ${report.displayCode}",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
            )
        }
        Text(
            "${report.title} — ${report.eventType.label.lowercase()} ›",
            style = MaterialTheme.typography.titleMedium,
            color = Ink,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val (statusBg, statusFg) = when (report.status) {
                ReportStatus.HANDLED -> TintPink to PinkDeep
                ReportStatus.EN_ROUTE -> TintPeach to SiagaTheme.status.waspadaText
                ReportStatus.ON_SITE -> TintLime to SiagaTheme.status.observasiText
                ReportStatus.CLOSED -> TintSage to ForestGreen
                else -> SurfaceMuted to Ink
            }
            TagChip(report.status.label, statusBg, statusFg)
            if (report.locationLabel.isNotBlank()) {
                TagChip(report.locationLabel.removePrefix("Kec. "), SurfaceMuted)
            }
        }
        if (assignment != null && (assignment.instructions.isNotEmpty() || assignment.note.isNotBlank())) {
            Column(
                Modifier.fillMaxWidth().background(SurfaceMuted, RoundedCornerShape(14.dp)).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (assignment.instructions.isNotEmpty()) {
                    Text(
                        "Instruksi: ${assignment.instructions.joinToString(" · ")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Ink,
                    )
                }
                if (assignment.note.isNotBlank()) {
                    Text(assignment.note, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
            }
        }
        if (report.status == ReportStatus.CLOSED && !report.resolutionOutcome.isNullOrBlank()) {
            Text(
                "Hasil: ${report.resolutionOutcome}" + (report.resolutionNote?.let { " — $it" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = ForestGreen,
                modifier = Modifier.fillMaxWidth().background(Color(0xFFE3EEDB), RoundedCornerShape(12.dp)).padding(10.dp),
            )
        }
        when (report.status) {
            ReportStatus.HANDLED -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton("Berangkat ke lokasi", ActionPink, Color.White, onEnRoute, Modifier.weight(1.4f))
                OutlineAction("Detail", onOpen, Modifier.weight(0.8f))
            }
            ReportStatus.EN_ROUTE -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton("Tiba di lokasi", ForestGreen, Color.White, onOnSite, Modifier.weight(1.4f))
                OutlineAction("Detail", onOpen, Modifier.weight(0.8f))
            }
            ReportStatus.ON_SITE -> ActionButton("Selesaikan tugas", ForestGreen, Color.White, onOpen, Modifier.fillMaxWidth())
            else -> Unit
        }
    }
}
