package id.siagasatwa.feature.responder

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagasatwa.core.data.domain.Regions
import id.siagasatwa.core.location.GeoMath
import id.siagasatwa.core.model.GeoPoint
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.ui.component.RiskBadge
import id.siagasatwa.core.ui.component.TagChip
import id.siagasatwa.core.ui.component.formatRelative
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintPink
import id.siagasatwa.feature.map.OfficerMap
import id.siagasatwa.feature.map.toPin
import kotlin.math.roundToInt

/** Peta khusus titik tugas aktif milik Tim Lapangan ini. */
@Composable
fun TeamMapScreen(
    mapsEnabled: Boolean,
    onOpenTask: (String) -> Unit,
    viewModel: TeamMapViewModel = hiltViewModel(),
) {
    val team by viewModel.team.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val me by viewModel.me.collectAsStateWithLifecycle()
    val selectedId by viewModel.selected.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val activeTasks = tasks.filter { it.isOpen }
    val pins = activeTasks.map { it.toPin() }
    val selected = activeTasks.firstOrNull { it.id == selectedId }

    Box(Modifier.fillMaxSize().background(Color(0xFFF1EEDC))) {
        OfficerMap(
            pins = pins,
            me = me,
            fallbackCenter = GeoPoint(Regions.DEMO.settlementLat, Regions.DEMO.settlementLng),
            mapsEnabled = mapsEnabled,
            selectedId = selectedId,
            hotspots = emptyList(),
            showHotspots = false,
            onSelect = { viewModel.select(it.id) },
            modifier = Modifier.fillMaxSize(),
        )
        Row(
            Modifier
                .statusBarsPadding()
                .padding(16.dp)
                .fillMaxWidth()
                .shadow(6.dp, CircleShape)
                .background(ForestGreen, CircleShape)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.Map, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            Column {
                Text("Peta Tugas · ${team?.code ?: "Tim"}", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = Color.White)
                Text(
                    "${pins.size} titik aktif · ${team?.label ?: "Tim Lapangan"}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal, letterSpacing = 0.sp),
                    color = Color(0xFFD9EBD3),
                )
            }
        }
        val sheetModifier = Modifier.align(Alignment.BottomCenter)
        when {
            selected != null -> TeamTaskSheet(
                report = selected,
                me = me,
                onClose = { viewModel.select(null) },
                onOpen = { onOpenTask(selected.id) },
                onRoute = {
                    val uri = Uri.parse("geo:${selected.bestLat},${selected.bestLng}?q=${selected.bestLat},${selected.bestLng}(${Uri.encode(selected.title)})")
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                },
                modifier = sheetModifier,
            )
            pins.isEmpty() -> Text(
                "Belum ada titik tugas aktif untuk tim ini.",
                style = MaterialTheme.typography.bodySmall,
                color = Ink,
                modifier = sheetModifier.padding(24.dp).background(Color.White, RoundedCornerShape(14.dp)).padding(12.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeamTaskSheet(
    report: Report,
    me: GeoPoint?,
    onClose: () -> Unit,
    onOpen: () -> Unit,
    onRoute: () -> Unit,
    modifier: Modifier,
) {
    Box(
        modifier
            .fillMaxWidth()
            .shadow(18.dp, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(Color.White, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)),
    ) {
        Box(Modifier.align(Alignment.TopCenter).padding(top = 10.dp).width(40.dp).size(40.dp, 4.dp).background(Color(0xFFD9D9D3), CircleShape))
        IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Tutup ringkasan", tint = InkMuted)
        }
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 44.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                RiskBadge(report.riskLevel)
                Text("${formatRelative(report.occurredAtMillis).removeSuffix(" lalu")} · ${report.displayCode}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
            }
            Text("${report.title} — ${report.eventType.label.lowercase()}", style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.ExtraBold))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TagChip(report.status.label, TintPink, PinkDeep)
                val dist = me?.let {
                    val d = GeoMath.haversineM(it.lat, it.lng, report.bestLat, report.bestLng)
                    if (d >= 1000) "${"%.1f".format(java.util.Locale("id", "ID"), d / 1000)} km dari tim" else "${d.roundToInt()} m dari tim"
                }
                TagChip(dist ?: report.locationLabel, SurfaceMuted)
            }
            report.assignment?.instructions?.takeIf { it.isNotEmpty() }?.let { inst ->
                Text("Instruksi: ${inst.joinToString(" · ")}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton("Buka tugas", ActionPink, Color.White, onOpen, Modifier.weight(1f))
                ActionButton("Rute ke TKP", ForestGreen, Color.White, onRoute, Modifier.weight(1f))
            }
        }
    }
}
