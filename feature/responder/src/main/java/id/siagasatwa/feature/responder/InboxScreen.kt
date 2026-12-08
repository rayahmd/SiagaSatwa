package id.siagasatwa.feature.responder

import android.content.Intent
import id.siagasatwa.core.ui.component.appearIn
import androidx.compose.foundation.lazy.itemsIndexed
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagasatwa.core.data.domain.Regions
import id.siagasatwa.core.model.GeoPoint
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.SosEvent
import id.siagasatwa.core.ui.component.formatRelative
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SiagaTheme
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.feature.map.OfficerMap
import id.siagasatwa.feature.map.toPin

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
    var rejecting by remember { mutableStateOf<Report?>(null) }
    val context = LocalContext.current

    Box(Modifier.fillMaxSize().background(SurfaceMuted)) {
        Column(Modifier.fillMaxSize()) {
            InboxTopBar(sos, onSos = { onOpenMap("SOS", sos.firstOrNull()?.id) }, onRefresh = viewModel::refresh)
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { InboxCountersHeader(reports) }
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
                }
                itemsIndexed(reports, key = { _, r -> r.id }) { i, r ->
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
        UndoBar(undo, viewModel::undo, viewModel::dismissUndo, Modifier.align(Alignment.BottomCenter))
    }
    rejecting?.let { r ->
        RejectDialog(r, onDismiss = { rejecting = null }, onReject = { reason -> viewModel.reject(r, reason); rejecting = null })
    }
}

@Composable
private fun InboxTopBar(sos: List<SosEvent>, onSos: () -> Unit, onRefresh: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(ForestGreen).statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (sos.isNotEmpty()) {
                Pill("${sos.size} SOS aktif", SiagaTheme.status.darurat, Color.White, dot = Color.White, onClick = onSos)
            } else {
                Pill("Tidak ada SOS", Color(0x29FFFFFF), Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, contentDescription = "Muat ulang inbox", tint = Color.White) }
                Pill("Petugas · BKSDA", Color(0x29FFFFFF), Color.White)
            }
        }
        Text("Inbox Petugas", style = MaterialTheme.typography.headlineMedium, color = Color.White)
    }
}

@Composable
private fun InboxCountersHeader(reports: List<Report>) {
    val c = reports.counts()
    Column(
        Modifier.fillMaxWidth().background(ForestGreen, RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Diurutkan menurut level triase", style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), color = Color(0xFFD9EBD3))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Counter(c.actionable, "Perlu tindakan", Modifier.weight(1f))
            Counter(c.verified, "Terverifikasi", Modifier.weight(1f))
            Counter(c.assigned, "Ditugaskan", Modifier.weight(1f))
        }
    }
}

@Composable
private fun Counter(n: Int, label: String, modifier: Modifier) {
    Column(modifier.background(Color(0x1FFFFFFF), RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 9.dp)) {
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
            Text(formatRelative(e.createdAtMillis), style = MaterialTheme.typography.bodySmall, color = InkMuted)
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
