package id.siagasatwa.feature.responder

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Map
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagasatwa.core.data.domain.Regions
import id.siagasatwa.core.location.GeoMath
import id.siagasatwa.core.model.GeoPoint
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ResponseTeam
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.core.model.SosEvent
import id.siagasatwa.core.ui.component.RiskBadge
import id.siagasatwa.core.ui.component.TagChip
import id.siagasatwa.core.ui.component.formatDateTime
import id.siagasatwa.core.ui.component.formatRelative
import id.siagasatwa.core.ui.component.riskColor
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.SiagaTheme
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintLime
import id.siagasatwa.feature.map.OfficerMap
import id.siagasatwa.feature.map.PinKind
import id.siagasatwa.feature.map.toPin
import kotlin.math.roundToInt

/** 13 — Peta laporan petugas: filter level, lapisan area rawan, lembar ringkasan pin terpilih. */
@Composable
fun OfficerMapScreen(
    mapsEnabled: Boolean,
    onOpenReport: (String) -> Unit,
    onAssign: (String) -> Unit,
    viewModel: OfficerMapViewModel = hiltViewModel(),
) {
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val sos by viewModel.sos.collectAsStateWithLifecycle()
    val teams by viewModel.teams.collectAsStateWithLifecycle()
    val me by viewModel.me.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val selectedId by viewModel.selected.collectAsStateWithLifecycle()
    val hotspots by viewModel.hotspots.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val open = reports.filter { it.isOpen }
    val shownReports = when (filter) {
        MapFilter.ALL -> open
        MapFilter.DARURAT -> open.filter { it.riskLevel == RiskLevel.DARURAT }
        MapFilter.WASPADA -> open.filter { it.riskLevel == RiskLevel.WASPADA }
        MapFilter.OBSERVASI -> open.filter { it.riskLevel == RiskLevel.OBSERVASI }
        MapFilter.SOS, MapFilter.TIM -> emptyList()
    }
    val shownSos = if (filter == MapFilter.ALL || filter == MapFilter.SOS) sos else emptyList()
    val shownTeams = if (filter == MapFilter.ALL || filter == MapFilter.TIM) teams.filter { it.hasLocation } else emptyList()
    val pins = shownReports.map { it.toPin() } + shownSos.map { it.toPin() } + shownTeams.mapNotNull { it.toPin() }
    val selectedReport = shownReports.firstOrNull { it.id == selectedId }
    val selectedSos = shownSos.firstOrNull { it.id == selectedId }
    val selectedTeam = shownTeams.firstOrNull { "team:${it.id}" == selectedId }

    Box(Modifier.fillMaxSize().background(Color(0xFFF1EEDC))) {
        OfficerMap(
            pins = pins,
            me = me,
            fallbackCenter = GeoPoint(Regions.DEMO.settlementLat, Regions.DEMO.settlementLng),
            mapsEnabled = mapsEnabled,
            selectedId = selectedId,
            hotspots = reports.map { GeoPoint(it.bestLat, it.bestLng) },
            showHotspots = hotspots,
            onSelect = { viewModel.select(it.id) },
            modifier = Modifier.fillMaxSize(),
        )
        Column(Modifier.statusBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.weight(1f).shadow(6.dp, CircleShape).background(ForestGreen, CircleShape).padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Peta Laporan", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = Color.White)
                        Text(
                            "${pins.size} titik · ${if (me?.isDemo == false) "posisi Anda" else "pusat wilayah"} · koordinat presisi",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, letterSpacing = 0.sp),
                            color = Color(0xFFD9EBD3),
                        )
                    }
                }
                IconButton(
                    onClick = viewModel::toggleHotspots,
                    modifier = Modifier.size(48.dp).shadow(6.dp, CircleShape).background(if (hotspots) ActionPink else Color.White, CircleShape),
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = if (hotspots) "Sembunyikan area rawan" else "Tampilkan area rawan", tint = if (hotspots) Color.White else Ink)
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MapFilter.entries.forEach { f ->
                    val on = f == filter
                    val dot = when (f) {
                        MapFilter.ALL -> null
                        MapFilter.DARURAT, MapFilter.SOS -> SiagaTheme.status.darurat
                        MapFilter.WASPADA -> SiagaTheme.status.waspada
                        MapFilter.OBSERVASI -> SiagaTheme.status.observasi
                        MapFilter.TIM -> Color(0xFF1D63B8)
                    }
                    Pill(
                        f.label,
                        if (on) ActionPink else Color.White,
                        if (on) Color.White else Ink,
                        modifier = Modifier.shadow(3.dp, CircleShape),
                        dot = if (on) Color.White else dot,
                        onClick = { viewModel.setFilter(f) },
                    )
                }
            }
        }
        val sheetModifier = Modifier.align(Alignment.BottomCenter)
        when {
            selectedReport != null -> ReportSheet(
                selectedReport, me, onClose = { viewModel.select(null) },
                onOpen = { onOpenReport(selectedReport.id) }, onAssign = { onAssign(selectedReport.id) }, modifier = sheetModifier,
            )
            selectedSos != null -> SosSheet(
                selectedSos, me, onClose = { viewModel.select(null) },
                onCall = selectedSos.userPhone?.let { phone -> { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.filter { c -> c.isDigit() || c == '+' }}"))) } },
                onResolve = { viewModel.resolveSos(selectedSos.id) }, modifier = sheetModifier,
            )
            selectedTeam != null -> TeamPinSheet(
                team = selectedTeam,
                activeTasks = open.count { it.assignment?.team?.id == selectedTeam.id },
                me = me,
                onClose = { viewModel.select(null) },
                modifier = sheetModifier,
            )
            pins.isEmpty() -> Text(
                "Tidak ada titik untuk filter ini.",
                style = MaterialTheme.typography.bodySmall, color = Ink,
                modifier = sheetModifier.padding(24.dp).background(Color.White, RoundedCornerShape(14.dp)).padding(12.dp),
            )
        }
    }
}

private fun distanceLabel(me: GeoPoint?, lat: Double, lng: Double): String? = me?.let {
    val d = GeoMath.haversineM(it.lat, it.lng, lat, lng)
    if (d >= 1000) "${"%.1f".format(java.util.Locale("id", "ID"), d / 1000)} km dari Anda" else "${d.roundToInt()} m dari Anda"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReportSheet(r: Report, me: GeoPoint?, onClose: () -> Unit, onOpen: () -> Unit, onAssign: () -> Unit, modifier: Modifier) {
    SheetFrame(onClose, modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            RiskBadge(r.riskLevel)
            Text("${formatDateTime(r.occurredAtMillis)} · ${r.displayCode}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        Text("${r.title} — ${r.eventType.label.lowercase()}", style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            r.topSpecies?.let {
                val label = if (it.isManual) it.species else "${it.species} · ${(it.confidence * 100).roundToInt()}%"
                TagChip(label, TintLime, SiagaTheme.status.observasiText)
            }
            TagChip(
                listOfNotNull(distanceLabel(me, r.bestLat, r.bestLng), r.uncertaintyM?.let { "±${it.roundToInt()} m" }).joinToString(" · ").ifBlank { r.locationLabel },
                SurfaceMuted,
            )
            TagChip(r.status.label, Color(0xFFFBE1EA), Color(0xFFA82D58))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionButton("Buka detail", ActionPink, Color.White, onOpen, Modifier.weight(1f))
            ActionButton(if (r.assignment == null) "Tugaskan tim" else "Ubah tim", Ink, Color.White, onAssign, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SosSheet(e: SosEvent, me: GeoPoint?, onClose: () -> Unit, onCall: (() -> Unit)?, onResolve: () -> Unit, modifier: Modifier) {
    SheetFrame(onClose, modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Pill("SOS", riskColor(RiskLevel.DARURAT), Color.White, dot = Color.White)
            Text(formatDateTime(e.createdAtMillis), style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        Text("${e.userName ?: "Warga"} meminta bantuan", style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp))
        Text(
            listOfNotNull(distanceLabel(me, e.lat, e.lng), e.accuracyM?.let { "±${it.roundToInt()} m" }, e.userPhone).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall, color = Ink,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onCall != null) ActionButton("Telepon", SiagaTheme.status.darurat, Color.White, onCall, Modifier.weight(1f))
            ActionButton("Tandai ditangani", Ink, Color.White, onResolve, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TeamPinSheet(team: ResponseTeam, activeTasks: Int, me: GeoPoint?, onClose: () -> Unit, modifier: Modifier) {
    SheetFrame(onClose, modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Pill("TIM · ${team.code}", Color(0xFF1D63B8), Color.White, dot = Color.White)
            team.locationUpdatedAtMillis?.let {
                Text("Update ${formatRelative(it)}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
            }
        }
        Text(team.label, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold))
        Text(team.detail, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        Text(
            listOfNotNull(
                team.locationLabel,
                if (team.hasLocation) distanceLabel(me, team.lat!!, team.lng!!) else null,
                "$activeTasks tugas aktif",
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = Ink,
        )
    }
}

@Composable
private fun SheetFrame(onClose: () -> Unit, modifier: Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.fillMaxWidth().shadow(18.dp, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(Color.White, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)),
    ) {
        Box(Modifier.align(Alignment.TopCenter).padding(top = 10.dp).width(40.dp).size(40.dp, 4.dp).background(Color(0xFFD9D9D3), CircleShape))
        IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Tutup ringkasan", tint = InkMuted)
        }
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 44.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            content()
        }
    }
}
