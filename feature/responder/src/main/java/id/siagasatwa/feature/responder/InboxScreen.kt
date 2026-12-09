package id.siagasatwa.feature.responder

import android.content.Intent
import id.siagasatwa.core.ui.component.appearIn
import androidx.compose.foundation.lazy.itemsIndexed
import android.net.Uri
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagasatwa.core.data.domain.Regions
import id.siagasatwa.core.model.GeoPoint
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.model.SosEvent
import id.siagasatwa.core.ui.component.formatDateTime
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SiagaTheme
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.feature.map.OfficerMap
import id.siagasatwa.feature.map.toPin

private enum class InboxCategory(val label: String) {
    ALL("Semua"),
    ACTIONABLE("Perlu tindakan"),
    VERIFIED("Terverifikasi"),
    ASSIGNED("Ditugaskan"),
    CLOSED("Selesai"),
    REJECTED("Ditolak");

    fun matches(r: Report): Boolean = when (this) {
        ALL -> true
        ACTIONABLE -> r.status == ReportStatus.SUBMITTED || r.status == ReportStatus.RECEIVED
        VERIFIED -> r.status == ReportStatus.VERIFIED
        ASSIGNED -> r.status == ReportStatus.HANDLED || r.status == ReportStatus.EN_ROUTE || r.status == ReportStatus.ON_SITE
        CLOSED -> r.status == ReportStatus.CLOSED
        REJECTED -> r.status == ReportStatus.REJECTED
    }
}

private val INBOX_SECTION_ORDER = listOf(
    InboxCategory.ACTIONABLE,
    InboxCategory.VERIFIED,
    InboxCategory.ASSIGNED,
    InboxCategory.CLOSED,
    InboxCategory.REJECTED,
)

/** 12 — Inbox Petugas: diurutkan menurut level triase; SOS aktif di paling atas. */
@Composable
fun InboxScreen(
    mapsEnabled: Boolean,
    onOpenMap: (filter: String?, focusId: String?) -> Unit,
    onOpenReport: (String) -> Unit,
    onAssign: (String) -> Unit,
    viewModel: InboxViewModel = hiltViewModel(),
) {
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val sos by viewModel.sos.collectAsStateWithLifecycle()
    val teams by viewModel.teams.collectAsStateWithLifecycle()
    val me by viewModel.me.collectAsStateWithLifecycle()
    val undo by viewModel.undo.collectAsStateWithLifecycle()
    val unseenCount by viewModel.unseenCount.collectAsStateWithLifecycle()
    var rejecting by remember { mutableStateOf<Report?>(null) }
    var selectedCategory by remember { mutableStateOf(InboxCategory.ALL) }
    var showNotifications by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val filteredReports = remember(reports, selectedCategory) {
        reports.filter { selectedCategory.matches(it) }
    }
    val groupedReports = remember(reports) {
        INBOX_SECTION_ORDER.mapNotNull { cat ->
            val items = reports.filter { cat.matches(it) }
            if (items.isEmpty()) null else cat to items
        }
    }

    Box(Modifier.fillMaxSize().background(SurfaceMuted)) {
        Column(Modifier.fillMaxSize()) {
            InboxTopBar(
                sos = sos,
                unseenCount = unseenCount,
                onSos = { onOpenMap("SOS", sos.firstOrNull()?.id) },
                onOpenNotifications = {
                    viewModel.markNotificationsSeen()
                    viewModel.refresh()
                    showNotifications = true
                },
            )
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    InboxCountersHeader(
                        reports = reports,
                        selectedCategory = selectedCategory,
                        onSelectCategory = { selectedCategory = it },
                    )
                }
                item {
                    Column(
                        Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White)
                            .clickable(role = Role.Button, onClickLabel = "Buka peta penuh") { onOpenMap(null, null) }.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Peta laporan sekitar", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp))
                            Text("Buka peta penuh ›", style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = PinkDeep)
                        }
                        OfficerMap(
                            pins = reports.filter { it.isOpen }.map { it.toPin() } +
                                sos.map { it.toPin() } +
                                teams.mapNotNull { it.toPin() },
                            me = me,
                            fallbackCenter = GeoPoint(Regions.DEMO.settlementLat, Regions.DEMO.settlementLng),
                            mapsEnabled = mapsEnabled,
                            interactive = false,
                            modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(18.dp)),
                        )
                    }
                }
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        InboxCategory.entries.forEach { cat ->
                            val on = cat == selectedCategory
                            val count = if (cat == InboxCategory.ALL) reports.size else reports.count { cat.matches(it) }
                            Pill(
                                text = "${cat.label} ($count)",
                                bg = if (on) ActionPink else Color.White,
                                fg = if (on) Color.White else Ink,
                                onClick = { selectedCategory = cat },
                            )
                        }
                    }
                }
                itemsIndexed(sos, key = { _, e -> "sos-${e.id}" }) { i, e ->
                    SosCard(
                        e,
                        onMap = { onOpenMap("SOS", e.id) },
                        onCall = e.userPhone?.let { phone -> { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.filter { c -> c.isDigit() || c == '+' }}"))) } },
                        onResolve = { viewModel.resolveSos(e) },
                        modifier = Modifier.animateItem().appearIn(i).padding(horizontal = 16.dp),
                    )
                }
                if (reports.isEmpty()) {
                    item { Text("Belum ada laporan masuk.", style = MaterialTheme.typography.bodyMedium, color = InkMuted, modifier = Modifier.padding(24.dp)) }
                } else if (filteredReports.isEmpty()) {
                    item {
                        Text(
                            "Tidak ada laporan pada kategori ${selectedCategory.label}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted,
                            modifier = Modifier.padding(24.dp),
                        )
                    }
                } else if (selectedCategory == InboxCategory.ALL) {
                    var offset = sos.size
                    groupedReports.forEach { (cat, list) ->
                        item(key = "cat-${cat.name}") {
                            Text(
                                "${cat.label} (${list.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                                color = Ink,
                                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp),
                            )
                        }
                        val base = offset
                        itemsIndexed(list, key = { _, r -> r.id }) { i, r ->
                            InboxCard(
                                r,
                                onOpen = { onOpenReport(r.id) },
                                onVerify = { viewModel.verify(r) },
                                onAssign = { onAssign(r.id) },
                                onReject = { rejecting = r },
                                onClose = { viewModel.close(r) },
                                onReopen = { viewModel.reopen(r) },
                                modifier = Modifier.animateItem().appearIn(base + i).padding(horizontal = 16.dp),
                            )
                        }
                        offset += list.size
                    }
                } else {
                    itemsIndexed(filteredReports, key = { _, r -> r.id }) { i, r ->
                        InboxCard(
                            r,
                            onOpen = { onOpenReport(r.id) },
                            onVerify = { viewModel.verify(r) },
                            onAssign = { onAssign(r.id) },
                            onReject = { rejecting = r },
                            onClose = { viewModel.close(r) },
                            onReopen = { viewModel.reopen(r) },
                            modifier = Modifier.animateItem().appearIn(sos.size + i).padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
        UndoBar(undo, viewModel::undo, viewModel::dismissUndo, Modifier.align(Alignment.BottomCenter))
    }
    rejecting?.let { r ->
        RejectDialog(r, onDismiss = { rejecting = null }, onReject = { reason -> viewModel.reject(r, reason); rejecting = null })
    }
    if (showNotifications) {
        OfficerNotificationsDialog(
            sos = sos,
            reports = reports,
            onDismiss = { showNotifications = false },
            onOpenSos = { id ->
                showNotifications = false
                onOpenMap("SOS", id)
            },
            onOpenReport = { id ->
                showNotifications = false
                onOpenReport(id)
            },
        )
    }
}

@Composable
private fun InboxTopBar(
    sos: List<SosEvent>,
    unseenCount: Int,
    onSos: () -> Unit,
    onOpenNotifications: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().background(ForestGreen).statusBarsPadding()
            .padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (sos.isNotEmpty()) {
                Pill("${sos.size} SOS aktif", SiagaTheme.status.darurat, Color.White, dot = Color.White, onClick = onSos)
            } else {
                Pill("Tidak ada SOS", Color(0x29FFFFFF), Color.White)
            }
            Box {
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.size(44.dp).background(Color(0x29FFFFFF), CircleShape),
                ) {
                    Icon(
                        Icons.Rounded.NotificationsNone,
                        contentDescription = if (unseenCount > 0) "Notifikasi: $unseenCount laporan baru" else "Notifikasi",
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
        Text("Inbox Petugas", style = MaterialTheme.typography.headlineMedium, color = Color.White)
    }
}

@Composable
private fun OfficerNotificationsDialog(
    sos: List<SosEvent>,
    reports: List<Report>,
    onDismiss: () -> Unit,
    onOpenSos: (String) -> Unit,
    onOpenReport: (String) -> Unit,
) {
    val updates = reports.sortedByDescending { it.updatedAtMillis }.take(20)
    AlertDialog(
        containerColor = Color.White,
        onDismissRequest = onDismiss,
        title = { Text("Notifikasi Petugas", style = MaterialTheme.typography.titleLarge, color = Ink) },
        text = {
            if (sos.isEmpty() && updates.isEmpty()) {
                Text(
                    "Belum ada notifikasi laporan, proses tim, atau SOS aktif.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                )
            } else {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    sos.forEach { e ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SiagaTheme.status.daruratTint)
                                .clickable(role = Role.Button) { onOpenSos(e.id) }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("SOS DARURAT", style = MaterialTheme.typography.labelSmall, color = SiagaTheme.status.daruratText)
                                Text(formatDateTime(e.createdAtMillis), style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            }
                            Text("${e.userName ?: "Warga"} meminta bantuan", style = MaterialTheme.typography.titleSmall, color = SiagaTheme.status.daruratText)
                        }
                    }
                    updates.forEach { r ->
                        val teamLabel = r.assignment?.team?.label
                        val summary = when (r.status) {
                            ReportStatus.SUBMITTED, ReportStatus.RECEIVED -> "Laporan masuk · perlu verifikasi"
                            ReportStatus.VERIFIED -> "Terverifikasi · menunggu penugasan tim"
                            ReportStatus.HANDLED -> "${teamLabel ?: "Tim"} ditugaskan"
                            ReportStatus.EN_ROUTE -> "${teamLabel ?: "Tim"} sedang menuju lokasi"
                            ReportStatus.ON_SITE -> "${teamLabel ?: "Tim"} tiba di lokasi"
                            ReportStatus.CLOSED -> r.resolutionOutcome?.takeIf { it.isNotBlank() }?.let { "Selesai: $it" } ?: "Penanganan selesai"
                            ReportStatus.REJECTED -> r.rejectReason?.takeIf { it.isNotBlank() }?.let { "Ditolak: $it" } ?: "Laporan ditolak"
                        }
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceMuted)
                                .clickable(role = Role.Button) { onOpenReport(r.id) }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${r.riskLevel.label} · ${r.status.label}", style = MaterialTheme.typography.labelSmall, color = PinkDeep)
                                Text(formatDateTime(r.updatedAtMillis), style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            }
                            Text("${r.title} — ${r.eventType.label.lowercase()}", style = MaterialTheme.typography.titleSmall, color = Ink)
                            Text(summary, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = ForestGreen, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun InboxCountersHeader(
    reports: List<Report>,
    selectedCategory: InboxCategory,
    onSelectCategory: (InboxCategory) -> Unit,
) {
    val c = reports.counts()
    Column(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().background(ForestGreen, RoundedCornerShape(24.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Diurutkan menurut level triase", style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), color = Color(0xFFD9EBD3))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Counter(
                n = c.actionable,
                label = "Perlu tindakan",
                selected = selectedCategory == InboxCategory.ACTIONABLE,
                onClick = { onSelectCategory(if (selectedCategory == InboxCategory.ACTIONABLE) InboxCategory.ALL else InboxCategory.ACTIONABLE) },
                modifier = Modifier.weight(1f),
            )
            Counter(
                n = c.verified,
                label = "Terverifikasi",
                selected = selectedCategory == InboxCategory.VERIFIED,
                onClick = { onSelectCategory(if (selectedCategory == InboxCategory.VERIFIED) InboxCategory.ALL else InboxCategory.VERIFIED) },
                modifier = Modifier.weight(1f),
            )
            Counter(
                n = c.assigned,
                label = "Ditugaskan",
                selected = selectedCategory == InboxCategory.ASSIGNED,
                onClick = { onSelectCategory(if (selectedCategory == InboxCategory.ASSIGNED) InboxCategory.ALL else InboxCategory.ASSIGNED) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun Counter(n: Int, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color(0x40FFFFFF) else Color(0x1FFFFFFF))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
    ) {
        Text(n.toString(), style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal), color = Color.White)
    }
}

@Composable
private fun SosCard(e: SosEvent, onMap: () -> Unit, onCall: (() -> Unit)?, onResolve: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().background(SiagaTheme.status.daruratTint, RoundedCornerShape(24.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Pill("SOS", SiagaTheme.status.darurat, Color.White, dot = Color.White)
            Text(formatDateTime(e.createdAtMillis), style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        Text("${e.userName ?: "Warga"} meminta bantuan", style = MaterialTheme.typography.titleMedium, color = SiagaTheme.status.daruratText)
        Text(
            "Lokasi ${"%.4f".format(java.util.Locale.US, e.lat)}, ${"%.4f".format(java.util.Locale.US, e.lng)}" +
                (e.accuracyM?.let { " · ±${it.toInt()} m" } ?: "") + (e.userPhone?.let { " · $it" } ?: ""),
            style = MaterialTheme.typography.bodySmall, color = Ink,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ActionButton("Lihat peta", SiagaTheme.status.darurat, Color.White, onMap, Modifier.weight(1f))
            if (onCall != null) ActionButton("Telepon", Ink, Color.White, onCall, Modifier.weight(1f))
            OutlineAction("Ditangani", onResolve, Modifier.weight(1f))
        }
    }
}
