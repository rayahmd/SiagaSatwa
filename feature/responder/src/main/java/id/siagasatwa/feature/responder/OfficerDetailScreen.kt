package id.siagasatwa.feature.responder

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import id.siagasatwa.core.location.GeoMath
import id.siagasatwa.core.model.DescriptionSource
import id.siagasatwa.core.model.DistanceMethod
import id.siagasatwa.core.model.HeadingAccuracy
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.core.ui.component.AnimalIllustration
import id.siagasatwa.core.ui.component.RiskBadge
import id.siagasatwa.core.ui.component.TagChip
import id.siagasatwa.core.ui.component.formatClock
import id.siagasatwa.core.ui.component.formatCoord
import id.siagasatwa.core.ui.component.formatDateTime
import id.siagasatwa.core.ui.component.formatRelative
import id.siagasatwa.core.ui.component.riskColor
import id.siagasatwa.core.ui.component.toAnimal
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.Divider
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SiagaTheme
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintLime
import id.siagasatwa.core.ui.theme.TintPink
import id.siagasatwa.feature.map.ReportCloseUpMap
import java.io.File
import kotlin.math.roundToInt

/** 14 — Detail laporan untuk petugas: peta dekat, bukti, spesies final, data sensor, level triase, keputusan. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OfficerDetailScreen(
    onBack: () -> Unit,
    onOpenMap: (String) -> Unit,
    onAssign: (String) -> Unit,
    viewModel: OfficerDetailViewModel = hiltViewModel(),
) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    val chosen by viewModel.species.collectAsStateWithLifecycle()
    val address by viewModel.address.collectAsStateWithLifecycle()
    val undo by viewModel.undo.collectAsStateWithLifecycle()
    var rejecting by remember { mutableStateOf(false) }
    var zoomPhoto by remember { mutableStateOf<Any?>(null) }
    val r = report ?: return
    val context = LocalContext.current
    val decidable = r.status == ReportStatus.SUBMITTED || r.status == ReportStatus.RECEIVED
    val selectedSpecies = chosen ?: r.speciesName

    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)),
                    ) {
                        ReportCloseUpMap(
                            reporterLat = r.reporterLat, reporterLng = r.reporterLng,
                            animalLat = r.animalLat, animalLng = r.animalLng,
                            uncertaintyM = r.uncertaintyM, gpsAccuracyM = r.gpsAccuracyM,
                            bearingDeg = r.azimuthTrueDeg, level = r.riskLevel,
                            cardinal = r.azimuthTrueDeg?.let { GeoMath.cardinalShort(it) },
                            modifier = Modifier.fillMaxSize(),
                        )
                        Text(
                            "Koordinat presisi · khusus petugas", style = MaterialTheme.typography.labelSmall, color = Ink,
                            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp).background(Color(0xEBFFFFFF), CircleShape).padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        RiskBadge(r.riskLevel)
                        Text("${formatDateTime(r.occurredAtMillis)} · ${r.displayCode}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                    Text(r.title, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TagChip(r.eventType.label, SurfaceMuted)
                        TagChip(statusText(r), TintPink, PinkDeep)
                    }
                    SectionTitle("Bukti & identifikasi")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val animal = r.animalGroup.toAnimal()
                        val photo: Any? = r.mediaPaths.firstOrNull()?.let { path ->
                            if (path.startsWith("http")) path else File(path).takeIf { it.exists() }
                        }
                        Box(
                            Modifier
                                .size(104.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(animal.tint)
                                .then(if (photo != null) Modifier.clickable(role = Role.Button) { zoomPhoto = photo } else Modifier),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            if (photo != null) {
                                AsyncImage(model = photo, contentDescription = "Foto bukti dari pelapor (ketuk untuk perbesar)", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                AnimalIllustration(animal, Modifier.size(104.dp, 87.dp))
                            }
                        }
                        Column(Modifier.weight(1f).selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val options = r.speciesAi.map { it.species to if (it.isManual) "Manual" else "${(it.confidence * 100).roundToInt()}%" }
                                .ifEmpty { listOfNotNull(r.animalGroup?.let { it.label to "" }) } + listOf(OfficerDetailViewModel.UNIDENTIFIED to "")
                            options.forEach { (name, pct) ->
                                val on = name == selectedSpecies || (selectedSpecies == null && name == OfficerDetailViewModel.UNIDENTIFIED)
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 34.dp).clip(CircleShape)
                                        .background(if (on) TintLime else Color.White)
                                        .border(if (on) 2.dp else 1.dp, if (on) SiagaTheme.status.observasi else Divider, CircleShape)
                                        .selectable(selected = on, enabled = decidable, role = Role.RadioButton) { viewModel.chooseSpecies(name) }
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal), modifier = Modifier.weight(1f))
                                    Text(pct, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                    Text(
                        if (decidable) "Pilih spesies final sebelum verifikasi." else "Spesies final: ${r.speciesVerified ?: r.speciesName ?: "tidak teridentifikasi"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal), color = InkMuted,
                    )
                    SectionTitle("Lokasi & alamat")
                    AddressCard(
                        address = address ?: r.locationLabel.takeIf { it.isNotBlank() && it != "Indonesia" } ?: "Memuat alamat dari koordinat…",
                        onNavigate = {
                            val uri = Uri.parse("geo:${r.bestLat},${r.bestLng}?q=${r.bestLat},${r.bestLng}(${Uri.encode(r.title)})")
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                        },
                    )
                    SensorGrid(r)
                    SectionTitle("Level triase")
                    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RiskLevel.entries.forEach { level ->
                            val on = r.riskLevel == level
                            Box(
                                Modifier.weight(1f).height(44.dp).clip(CircleShape)
                                    .background(if (on) riskColor(level) else Color.White)
                                    .border(1.dp, if (on) riskColor(level) else Divider, CircleShape)
                                    .selectable(selected = on, enabled = r.isOpen, role = Role.RadioButton) { viewModel.setLevel(level) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    level.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (on) (if (level == RiskLevel.WASPADA) Ink else Color.White) else Ink,
                                )
                            }
                        }
                    }
                    Text(
                        "Triase ${if (r.riskReason.startsWith("Level diubah")) "petugas" else "otomatis"}: ${r.riskReason}",
                        style = MaterialTheme.typography.bodySmall, color = SiagaTheme.status.daruratText,
                        modifier = Modifier.fillMaxWidth().background(SiagaTheme.status.daruratTint, RoundedCornerShape(16.dp)).padding(12.dp),
                    )
                    r.rejectReason?.takeIf { r.status == ReportStatus.REJECTED }?.let {
                        Text("Ditolak: $it", style = MaterialTheme.typography.bodySmall, color = InkMuted,
                            modifier = Modifier.fillMaxWidth().background(SurfaceMuted, RoundedCornerShape(16.dp)).padding(12.dp))
                    }
                    r.assignment?.let { a ->
                        SectionTitle("Penugasan")
                        Column(
                            Modifier.fillMaxWidth().background(Color(0xFFE3EEDB), RoundedCornerShape(16.dp)).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("${a.team.label} · ±${a.team.etaMinutes} mnt", style = MaterialTheme.typography.labelMedium, color = ForestGreen)
                            if (a.instructions.isNotEmpty()) Text(a.instructions.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                            if (a.note.isNotBlank()) Text("Catatan: ${a.note}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                            Text(
                                "Ditugaskan ${formatRelative(a.assignedAtMillis)}${a.assignedBy?.let { " oleh $it" } ?: ""}" +
                                    if (a.alertResidents) " · peringatan warga terkirim" else "",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal), color = InkMuted,
                            )
                            val progressLine = listOfNotNull(
                                r.enRouteAtMillis?.let { "Berangkat ${formatClock(it)}" },
                                r.arrivedAtMillis?.let { "Tiba ${formatClock(it)}" },
                                r.resolvedAtMillis?.let { "Selesai ${formatClock(it)}" },
                            ).joinToString(" · ")
                            if (progressLine.isNotBlank()) {
                                Text(progressLine, style = MaterialTheme.typography.labelSmall, color = ForestGreen)
                            }
                        }
                    }
                    if (!r.resolutionOutcome.isNullOrBlank() || !r.resolutionNote.isNullOrBlank() || !r.resolutionPhotoPath.isNullOrBlank()) {
                        SectionTitle("Hasil penanganan Tim Lapangan")
                        ResolutionSummaryCard(r, onZoomPhoto = { zoomPhoto = it })
                    }
                    SectionTitle("Catatan pelapor")
                    Text(r.description.ifBlank { "Pelapor tidak menulis catatan." }, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF4D4D48))
                    Text(
                        listOfNotNull(
                            when (r.descriptionSource) {
                                DescriptionSource.AI_DRAFT -> "Draf AI"
                                DescriptionSource.AI_DRAFT_EDITED -> "Draf AI, disunting pelapor"
                                DescriptionSource.MANUAL -> "Ditulis pelapor"
                            },
                            r.reporterName ?: "Pelapor anonim",
                            r.confirmationsCount.takeIf { it > 0 }?.let { "$it relawan desa mengonfirmasi" },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal), color = InkMuted,
                    )
                    r.reporterPhone?.let { phone ->
                        Row(
                            Modifier.clip(CircleShape).background(SurfaceMuted)
                                .clickable(role = Role.Button) { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.filter { it.isDigit() || it == '+' }}"))) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, tint = Ink, modifier = Modifier.size(18.dp))
                            Text("Hubungi pelapor · $phone", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                }
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp).size(48.dp).shadow(4.dp, CircleShape).background(Color.White, CircleShape),
                ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali ke inbox", tint = Ink) }
                Text(
                    "Buka di peta", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp), color = Color.White,
                    modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp).shadow(4.dp, CircleShape)
                        .clip(CircleShape).background(ForestGreen).clickable(role = Role.Button) { onOpenMap(r.id) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
            HorizontalDivider(color = Divider)
            Row(
                Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (r.status) {
                    ReportStatus.SUBMITTED, ReportStatus.RECEIVED -> {
                        OutlineAction("Tolak", { rejecting = true }, Modifier.weight(0.8f))
                        ActionButton("Verifikasi", ActionPink, Color.White, viewModel::verifyCurrent, Modifier.weight(1f))
                        ActionButton("Tugaskan", Ink, Color.White, { onAssign(r.id) }, Modifier.weight(1f))
                    }
                    ReportStatus.VERIFIED -> {
                        OutlineAction("Tolak", { rejecting = true }, Modifier.weight(0.8f))
                        ActionButton("Tugaskan tim", ActionPink, Color.White, { onAssign(r.id) }, Modifier.weight(1.6f))
                    }
                    ReportStatus.HANDLED, ReportStatus.EN_ROUTE, ReportStatus.ON_SITE -> {
                        OutlineAction("Ubah tim", { onAssign(r.id) }, Modifier.weight(1f))
                        ActionButton("Tandai selesai", ForestGreen, Color.White, { viewModel.close(r) }, Modifier.weight(1.4f))
                    }
                    ReportStatus.CLOSED, ReportStatus.REJECTED -> {
                        ActionButton("Buka lagi", Ink, Color.White, { viewModel.reopen(r) }, Modifier.weight(1f))
                    }
                }
            }
        }
        UndoBar(undo, viewModel::undo, viewModel::dismissUndo, Modifier.align(Alignment.BottomCenter).padding(bottom = 76.dp))
    }
    if (rejecting) {
        RejectDialog(r, onDismiss = { rejecting = false }, onReject = { reason -> viewModel.reject(r, reason); rejecting = false })
    }
    zoomPhoto?.let { model ->
        Dialog(onDismissRequest = { zoomPhoto = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(Color(0xE6000000)).clickable { zoomPhoto = null }) {
                AsyncImage(
                    model = model,
                    contentDescription = "Foto bukti ukuran penuh",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                )
                IconButton(
                    onClick = { zoomPhoto = null },
                    modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp).size(48.dp).background(Color(0x99000000), CircleShape),
                ) { Icon(Icons.Rounded.Close, contentDescription = "Tutup foto", tint = Color.White) }
            }
        }
    }
}

@Composable
private fun AddressCard(address: String, onNavigate: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(SurfaceMuted, RoundedCornerShape(18.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Place, contentDescription = null, tint = ForestGreen, modifier = Modifier.size(20.dp).padding(top = 2.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Alamat perkiraan lokasi", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                Text(address, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = Ink)
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(ForestGreen)
                .clickable(role = Role.Button, onClick = onNavigate)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Navigation, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Text("  Arahkan ke lokasi (Rute)", style = MaterialTheme.typography.labelMedium, color = Color.White)
        }
    }
}

private fun statusText(r: Report) = when (r.status) {
    ReportStatus.SUBMITTED, ReportStatus.RECEIVED -> "Menunggu verifikasi"
    ReportStatus.VERIFIED -> "Terverifikasi"
    ReportStatus.HANDLED -> "Tim ditugaskan"
    ReportStatus.EN_ROUTE -> "Tim menuju lokasi"
    ReportStatus.ON_SITE -> "Tim tiba di lokasi"
    ReportStatus.CLOSED -> "Selesai"
    ReportStatus.REJECTED -> "Tidak valid"
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun SensorGrid(r: Report) {
    val hasAim = r.animalLat != null && r.animalLng != null
    val cells = listOf(
        "${formatCoord(r.bestLat)}, ${formatCoord(r.bestLng)}" to
            (if (hasAim) "Posisi satwa ±${(r.uncertaintyM ?: 10.0).roundToInt()} m" else "Posisi pelapor ±${(r.gpsAccuracyM ?: 10f).roundToInt()} m"),
        (r.azimuthTrueDeg?.let { "${it.roundToInt()}° ${GeoMath.cardinal(it)}" } ?: "—") to "Arah dari pelapor",
        (r.estimatedDistanceM?.let { "± ${it.roundToInt()} m" } ?: "—") to when (r.distanceMethod) {
            DistanceMethod.PITCH -> "Jarak · sudut tunduk"
            DistanceMethod.MANUAL_BUCKET -> "Jarak · perkiraan pelapor"
            DistanceMethod.NONE -> "Jarak tidak diukur"
        },
        (when (r.headingAccuracy) {
            HeadingAccuracy.HIGH -> "Tinggi"
            HeadingAccuracy.MEDIUM -> "Sedang"
            HeadingAccuracy.LOW -> "Rendah"
            HeadingAccuracy.UNRELIABLE -> "Tidak andal"
            null -> "—"
        }) to "Akurasi kompas · GPS ±${(r.gpsAccuracyM ?: 0f).roundToInt()} m",
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        cells.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (value, label) ->
                    Column(Modifier.weight(1f).heightIn(min = 64.dp).background(SurfaceMuted, RoundedCornerShape(16.dp)).padding(12.dp)) {
                        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Ink)
                        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal), color = InkMuted)
                    }
                }
            }
        }
    }
}
