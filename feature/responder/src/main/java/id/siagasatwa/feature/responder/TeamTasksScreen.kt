package id.siagasatwa.feature.responder

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import id.siagasatwa.core.ui.component.formatDateTime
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

private enum class TeamTaskCategory(val label: String) {
    ALL("Semua"),
    NEW("Tugas baru"),
    IN_PROGRESS("Berjalan"),
    COMPLETED("Selesai");

    fun matches(r: Report): Boolean = when (this) {
        ALL -> true
        NEW -> r.status == ReportStatus.HANDLED
        IN_PROGRESS -> r.status == ReportStatus.EN_ROUTE || r.status == ReportStatus.ON_SITE
        COMPLETED -> r.status == ReportStatus.CLOSED
    }
}

/** Daftar Tugas Tim Lapangan (1 Akun = 1 Tim). */
@Composable
fun TeamTasksScreen(
    onOpenTask: (String) -> Unit,
    onOpenMap: (String?) -> Unit,
    viewModel: TeamTasksViewModel = hiltViewModel(),
) {
    val team by viewModel.team.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val unseenCount by viewModel.unseenCount.collectAsStateWithLifecycle()
    var selectedCategory by remember { mutableStateOf(TeamTaskCategory.ALL) }
    var showNotifications by remember { mutableStateOf(false) }

    val counts = tasks.teamCounts()
    val shown = remember(tasks, selectedCategory) {
        tasks.filter { selectedCategory.matches(it) }
    }
    val toggleCategory: (TeamTaskCategory) -> Unit = { cat ->
        selectedCategory = if (selectedCategory == cat) TeamTaskCategory.ALL else cat
    }

    Column(Modifier.fillMaxSize().background(SurfaceMuted)) {
        TeamTopBar(
            team = team,
            unseenCount = unseenCount,
            onOpenNotifications = {
                viewModel.markNotificationsSeen()
                viewModel.refresh()
                showNotifications = true
            },
        )
        TeamCountersStrip(
            counts = counts,
            selected = selectedCategory,
            onSelect = toggleCategory,
        )
        if (selectedCategory != TeamTaskCategory.ALL) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(SurfaceMuted)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Kategori: ${selectedCategory.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Ink,
                )
                Text(
                    "Tampilkan semua",
                    style = MaterialTheme.typography.labelMedium,
                    color = PinkDeep,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { selectedCategory = TeamTaskCategory.ALL }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
                        val emptyTitle = when (selectedCategory) {
                            TeamTaskCategory.ALL -> "Belum ada tugas"
                            TeamTaskCategory.NEW -> "Belum ada tugas baru"
                            TeamTaskCategory.IN_PROGRESS -> "Belum ada tugas berjalan"
                            TeamTaskCategory.COMPLETED -> "Belum ada tugas selesai"
                        }
                        val emptyBody = when (selectedCategory) {
                            TeamTaskCategory.COMPLETED -> "Riwayat tugas yang sudah diselesaikan tim akan tampil di sini."
                            else -> "Tugas yang ditugaskan Petugas Posko untuk tim ini akan muncul otomatis di sini."
                        }
                        Text(emptyTitle, style = MaterialTheme.typography.titleMedium, color = Ink)
                        Text(emptyBody, style = MaterialTheme.typography.bodySmall, color = InkMuted)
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

    if (showNotifications) {
        TeamNotificationsDialog(
            tasks = tasks,
            onDismiss = { showNotifications = false },
            onOpenTask = { id ->
                showNotifications = false
                onOpenTask(id)
            },
        )
    }
}

@Composable
private fun TeamTopBar(
    team: ResponseTeam?,
    unseenCount: Int,
    onOpenNotifications: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(ForestGreen)
            .statusBarsPadding()
            .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            team?.label ?: "Tim Lapangan",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            modifier = Modifier.weight(1f),
        )
        Box {
            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier.size(44.dp).background(Color(0x29FFFFFF), CircleShape),
            ) {
                Icon(
                    Icons.Rounded.NotificationsNone,
                    contentDescription = if (unseenCount > 0) "Notifikasi: $unseenCount tugas baru" else "Notifikasi",
                    tint = Color.White,
                )
            }
            if (unseenCount > 0) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 9.dp, end = 10.dp)
                        .size(9.dp)
                        .background(ActionPink, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun TeamCountersStrip(
    counts: TeamTaskCounts,
    selected: TeamTaskCategory,
    onSelect: (TeamTaskCategory) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(ForestGreen, RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TeamCounter(
                n = counts.waiting,
                label = "Tugas baru",
                selected = selected == TeamTaskCategory.NEW,
                onClick = { onSelect(TeamTaskCategory.NEW) },
                modifier = Modifier.weight(1f),
            )
            TeamCounter(
                n = counts.inProgress,
                label = "Berjalan",
                selected = selected == TeamTaskCategory.IN_PROGRESS,
                onClick = { onSelect(TeamTaskCategory.IN_PROGRESS) },
                modifier = Modifier.weight(1f),
            )
            TeamCounter(
                n = counts.completed,
                label = "Selesai",
                selected = selected == TeamTaskCategory.COMPLETED,
                onClick = { onSelect(TeamTaskCategory.COMPLETED) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TeamCounter(
    n: Int,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color(0x47FFFFFF) else Color(0x1FFFFFFF))
            .then(
                if (selected) Modifier.border(1.5.dp, Color.White, RoundedCornerShape(14.dp))
                else Modifier,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
    ) {
        Text(n.toString(), style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal), color = Color.White)
    }
}

@Composable
private fun TeamNotificationsDialog(
    tasks: List<Report>,
    onDismiss: () -> Unit,
    onOpenTask: (String) -> Unit,
) {
    val updates = tasks.sortedByDescending { it.updatedAtMillis }.take(20)
    AlertDialog(
        containerColor = Color.White,
        onDismissRequest = onDismiss,
        title = { Text("Notifikasi Tugas", style = MaterialTheme.typography.titleLarge, color = Ink) },
        text = {
            if (updates.isEmpty()) {
                Text(
                    "Belum ada notifikasi tugas saat ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                )
            } else {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    updates.forEach { r ->
                        val summary = when (r.status) {
                            ReportStatus.HANDLED -> "Tugas baru ditugaskan oleh petugas posko."
                            ReportStatus.EN_ROUTE -> "Tim sedang dalam perjalanan ke lokasi."
                            ReportStatus.ON_SITE -> "Tim telah tiba di lokasi."
                            ReportStatus.CLOSED -> r.resolutionOutcome?.takeIf { it.isNotBlank() }?.let { "Selesai: $it" } ?: "Tugas selesai ditangani."
                            else -> r.status.label
                        }
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceMuted)
                                .clickable(role = Role.Button) { onOpenTask(r.id) }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(r.status.label, style = MaterialTheme.typography.labelSmall, color = if (r.status == ReportStatus.CLOSED) ForestGreen else PinkDeep)
                                Text(formatDateTime(r.updatedAtMillis), style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            }
                            Text(
                                "${r.title} — ${r.eventType.label.lowercase()}",
                                style = MaterialTheme.typography.titleSmall,
                                color = Ink,
                            )
                            Text(summary, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup", color = ForestGreen, fontWeight = FontWeight.Bold) }
        },
    )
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
                formatDateTime(report.occurredAtMillis),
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
