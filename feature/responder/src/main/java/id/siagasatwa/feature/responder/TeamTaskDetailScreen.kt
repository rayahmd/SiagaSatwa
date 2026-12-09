package id.siagasatwa.feature.responder

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import id.siagasatwa.core.location.GeoMath
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.model.ResolutionOutcomes
import id.siagasatwa.core.ui.component.AnimalIllustration
import id.siagasatwa.core.ui.component.RiskBadge
import id.siagasatwa.core.ui.component.TagChip
import id.siagasatwa.core.ui.component.formatClock
import id.siagasatwa.core.ui.component.formatCoord
import id.siagasatwa.core.ui.component.formatDateTime
import id.siagasatwa.core.ui.component.formatRelative
import id.siagasatwa.core.ui.component.toAnimal
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.Divider
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.Outline
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintLime
import id.siagasatwa.core.ui.theme.TintPink
import id.siagasatwa.feature.map.ReportCloseUpMap
import java.io.File
import kotlin.math.roundToInt

/** Detail tugas untuk Tim Lapangan: peta dekat, instruksi petugas, foto, rute, & tombol progres bertahap. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamTaskDetailScreen(
    onBack: () -> Unit,
    onOpenMap: (String) -> Unit,
    viewModel: TeamTaskDetailViewModel = hiltViewModel(),
) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    val address by viewModel.address.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    var showCompleteDialog by remember { mutableStateOf(false) }
    var zoomPhoto by remember { mutableStateOf<Any?>(null) }
    val r = report ?: return
    val context = LocalContext.current

    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(250.dp)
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
                    }

                Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        RiskBadge(r.riskLevel)
                        Text(formatDateTime(r.occurredAtMillis), style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                    Text(r.title, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TagChip(r.eventType.label, SurfaceMuted)
                        TagChip(r.status.label, TintPink, PinkDeep)
                    }

                    // Progres Lapangan
                    TeamSectionTitle("Progres penanganan")
                    FieldProgressCard(r)

                    // Instruksi dari Petugas Posko
                    r.assignment?.let { a ->
                        TeamSectionTitle("Instruksi Petugas Posko")
                        Column(
                            Modifier.fillMaxWidth().background(Color(0xFFE3EEDB), RoundedCornerShape(18.dp)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (a.instructions.isNotEmpty()) {
                                Text(a.instructions.joinToString(" · "), style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                            }
                            if (a.note.isNotBlank()) {
                                Text("Catatan petugas: ${a.note}", style = MaterialTheme.typography.bodySmall, color = Ink)
                            }
                            Text(
                                "Ditugaskan ${formatRelative(a.assignedAtMillis)}${a.assignedBy?.let { " oleh $it" } ?: ""}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                                color = InkMuted,
                            )
                        }
                    }

                    // Foto bukti & spesies
                    TeamSectionTitle("Bukti & spesies")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        val animal = r.animalGroup.toAnimal()
                        val photo: Any? = r.mediaPaths.firstOrNull()?.let { path ->
                            if (path.startsWith("http")) path else File(path).takeIf { it.exists() }
                        }
                        Box(
                            Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(animal.tint)
                                .then(if (photo != null) Modifier.clickable(role = Role.Button) { zoomPhoto = photo } else Modifier),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            if (photo != null) {
                                AsyncImage(model = photo, contentDescription = "Foto bukti pelapor (ketuk untuk perbesar)", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                AnimalIllustration(animal, Modifier.size(96.dp, 80.dp))
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(r.speciesName ?: r.animalGroup?.label ?: "Satwa liar", style = MaterialTheme.typography.titleMedium, color = Ink)
                            Text("Jumlah perkiraan: ${r.count ?: 1} ekor", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                            r.estimatedDistanceM?.let { d ->
                                val dir = r.azimuthTrueDeg?.let { " · arah ${it.roundToInt()}° ${GeoMath.cardinalShort(it)}" }.orEmpty()
                                Text("Jarak dari pelapor: ±${d.roundToInt()} m$dir", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                            }
                            if (photo != null) {
                                Text("Ketuk foto untuk memperbesar", style = MaterialTheme.typography.labelSmall, color = PinkDeep)
                            }
                        }
                    }

                    // Lokasi & tombol rute
                    TeamSectionTitle("Lokasi & rute ke TKP")
                    Column(
                        Modifier.fillMaxWidth().background(SurfaceMuted, RoundedCornerShape(18.dp)).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Place, contentDescription = null, tint = ForestGreen, modifier = Modifier.size(20.dp).padding(top = 2.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Alamat perkiraan TKP", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                Text(
                                    address ?: r.locationLabel.takeIf { it.isNotBlank() && it != "Indonesia" } ?: "Memuat alamat dari koordinat…",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Ink,
                                )
                                Text(
                                    "${formatCoord(r.bestLat)}, ${formatCoord(r.bestLng)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                                    color = InkMuted,
                                )
                            }
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .background(ForestGreen)
                                .clickable(role = Role.Button) {
                                    val uri = Uri.parse("geo:${r.bestLat},${r.bestLng}?q=${r.bestLat},${r.bestLng}(${Uri.encode(r.title)})")
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Navigation, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text("  Arahkan ke lokasi (Rute)", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }

                    // Catatan pelapor & telepon
                    TeamSectionTitle("Catatan & kontak pelapor")
                    Text(r.description.ifBlank { "Pelapor tidak menulis catatan." }, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF4D4D48))
                    Text("Pelapor: ${r.reporterName ?: "Pelapor anonim"}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal), color = InkMuted)
                    r.reporterPhone?.let { phone ->
                        Row(
                            Modifier.clip(CircleShape).background(SurfaceMuted)
                                .clickable(role = Role.Button) {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.filter { it.isDigit() || it == '+' }}"))) }
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, tint = Ink, modifier = Modifier.size(18.dp))
                            Text("Hubungi pelapor · $phone", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // Ringkasan hasil penanganan (jika sudah selesai)
                    if (r.status == ReportStatus.CLOSED && (!r.resolutionOutcome.isNullOrBlank() || !r.resolutionNote.isNullOrBlank() || !r.resolutionPhotoPath.isNullOrBlank())) {
                        TeamSectionTitle("Laporan hasil penanganan")
                        ResolutionSummaryCard(r, onZoomPhoto = { zoomPhoto = it })
                    }
                }
                }
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp).size(48.dp).shadow(4.dp, CircleShape).background(Color.White, CircleShape),
                ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali ke daftar tugas", tint = Ink) }
                Text(
                    "Buka di peta",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(ForestGreen)
                        .clickable(role = Role.Button) { onOpenMap(r.id) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }

            HorizontalDivider(color = Divider)
            Box(Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
                when (r.status) {
                    ReportStatus.HANDLED -> ActionButton(
                        text = "Berangkat ke lokasi",
                        bg = ActionPink,
                        fg = Color.White,
                        onClick = viewModel::markEnRoute,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ReportStatus.EN_ROUTE -> ActionButton(
                        text = "Tiba di lokasi",
                        bg = ForestGreen,
                        fg = Color.White,
                        onClick = viewModel::markOnSite,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ReportStatus.ON_SITE -> ActionButton(
                        text = "Selesai ditangani",
                        bg = ForestGreen,
                        fg = Color.White,
                        onClick = { showCompleteDialog = true },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ReportStatus.CLOSED -> Box(
                        Modifier.fillMaxWidth().height(48.dp).background(TintLime, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Tugas selesai ditangani", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ForestGreen)
                    }
                    else -> Unit
                }
            }
        }
    }

    if (showCompleteDialog) {
        CompleteTaskDialog(
            reportCode = r.displayCode,
            onSaveBitmap = viewModel::saveResolutionBitmap,
            onCopyUri = viewModel::copyResolutionUri,
            onDismiss = { showCompleteDialog = false },
            onConfirm = { outcome, note, photoPath ->
                showCompleteDialog = false
                viewModel.complete(outcome, note, photoPath)
            },
        )
    }

    zoomPhoto?.let { model ->
        Dialog(onDismissRequest = { zoomPhoto = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(Color(0xE6000000)).clickable { zoomPhoto = null }) {
                AsyncImage(
                    model = model,
                    contentDescription = "Foto ukuran penuh",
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
private fun FieldProgressCard(r: Report) {
    val steps = listOf(
        Triple("Ditugaskan", r.assignment?.assignedAtMillis, true),
        Triple("Berangkat", r.enRouteAtMillis, r.status in setOf(ReportStatus.EN_ROUTE, ReportStatus.ON_SITE, ReportStatus.CLOSED)),
        Triple("Tiba di lokasi", r.arrivedAtMillis, r.status in setOf(ReportStatus.ON_SITE, ReportStatus.CLOSED)),
        Triple("Selesai", r.resolvedAtMillis, r.status == ReportStatus.CLOSED),
    )
    Column(
        Modifier.fillMaxWidth().background(SurfaceMuted, RoundedCornerShape(18.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        steps.forEach { (label, time, done) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .size(24.dp)
                        .background(if (done) ForestGreen else Color.White, CircleShape)
                        .border(2.dp, if (done) ForestGreen else Outline, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (done) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                }
                Text(label, style = MaterialTheme.typography.labelMedium, color = if (done) Ink else InkMuted, modifier = Modifier.weight(1f))
                Text(time?.let { formatClock(it) } ?: "—", style = MaterialTheme.typography.labelSmall, color = InkMuted)
            }
        }
    }
}

@Composable
internal fun ResolutionSummaryCard(r: Report, onZoomPhoto: (Any) -> Unit) {
    val photoFile = r.resolutionPhotoPath?.let { File(it).takeIf { f -> f.exists() } }
    Column(
        Modifier.fillMaxWidth().background(TintLime, RoundedCornerShape(18.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        r.resolutionOutcome?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
        }
        r.resolutionNote?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = Ink)
        }
        r.resolvedAtMillis?.let {
            Text("Selesai pukul ${formatClock(it)}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal), color = InkMuted)
        }
        if (photoFile != null) {
            AsyncImage(
                model = photoFile,
                contentDescription = "Foto bukti penanganan (ketuk untuk perbesar)",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button) { onZoomPhoto(photoFile) },
            )
        }
    }
}

@Composable
private fun CompleteTaskDialog(
    reportCode: String,
    onSaveBitmap: (android.graphics.Bitmap) -> String?,
    onCopyUri: (Uri) -> String?,
    onDismiss: () -> Unit,
    onConfirm: (outcome: String, note: String, photoPath: String?) -> Unit,
) {
    var choice by remember { mutableStateOf(ResolutionOutcomes.first()) }
    var otherOutcome by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) photoPath = onSaveBitmap(bmp)
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) photoPath = onCopyUri(uri)
    }

    val finalOutcome = if (choice == "Lainnya") otherOutcome.trim() else choice

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            tonalElevation = 6.dp,
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Selesaikan tugas", style = MaterialTheme.typography.titleLarge, color = Ink)
                Text("Pilih hasil penanganan di lapangan:", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                Column(Modifier.selectableGroup()) {
                    ResolutionOutcomes.forEach { opt ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 40.dp)
                                .selectable(selected = choice == opt, role = Role.RadioButton) { choice = opt },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = choice == opt, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = ActionPink))
                            Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
                if (choice == "Lainnya") {
                    OutlinedTextField(
                        value = otherOutcome,
                        onValueChange = { otherOutcome = it.take(100) },
                        placeholder = { Text("Tulis hasil penanganan") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ActionPink),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text("Catatan lapangan (opsional)") },
                    placeholder = { Text("Mis. satwa diarahkan menjauh ke area kebun barat, kondisi warga aman.") },
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ActionPink),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Foto bukti penanganan (opsional)", style = MaterialTheme.typography.labelMedium, color = Ink)
                if (photoPath != null) {
                    Box(Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(14.dp))) {
                        AsyncImage(
                            model = File(photoPath!!),
                            contentDescription = "Pratinjau foto bukti",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        IconButton(
                            onClick = { photoPath = null },
                            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(32.dp).background(Color(0xAA000000), CircleShape),
                        ) { Icon(Icons.Rounded.Close, contentDescription = "Hapus foto", tint = Color.White, modifier = Modifier.size(16.dp)) }
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(SurfaceMuted)
                                .clickable(role = Role.Button) { runCatching { cameraLauncher.launch(null) } }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = Ink, modifier = Modifier.size(16.dp))
                            Text(" Kamera", style = MaterialTheme.typography.labelMedium, color = Ink)
                        }
                        Row(
                            Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(SurfaceMuted)
                                .clickable(role = Role.Button) { runCatching { galleryLauncher.launch("image/*") } }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Ink, modifier = Modifier.size(16.dp))
                            Text(" Galeri", style = MaterialTheme.typography.labelMedium, color = Ink)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Batal", color = Ink) }
                    TextButton(
                        enabled = finalOutcome.isNotBlank(),
                        onClick = { onConfirm(finalOutcome, note, photoPath) },
                    ) {
                        Text("Selesaikan", color = if (finalOutcome.isNotBlank()) ForestGreen else InkMuted, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamSectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), modifier = Modifier.padding(top = 6.dp))
}
