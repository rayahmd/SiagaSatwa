package id.siagasatwa.feature.report.lapor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import id.siagasatwa.core.location.GeoMath
import id.siagasatwa.core.model.AnimalGroup
import id.siagasatwa.core.model.DescriptionSource
import id.siagasatwa.core.model.EventType
import id.siagasatwa.core.model.GeoPoint
import id.siagasatwa.core.model.ReportDraft
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.core.ui.component.BackButton
import id.siagasatwa.core.ui.component.PillButton
import id.siagasatwa.core.ui.component.TagChip
import id.siagasatwa.core.ui.component.formatCoord
import id.siagasatwa.core.ui.component.riskColor
import id.siagasatwa.core.ui.component.tint
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.InkSubtle
import id.siagasatwa.core.ui.theme.Outline
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SiagaTheme
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintLime
import id.siagasatwa.core.ui.theme.TintPink
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun LaporScreen(
    onBack: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenBidik: () -> Unit,
    onOpenAiResult: () -> Unit,
    onSubmitted: (String) -> Unit,
    viewModel: LaporViewModel = hiltViewModel(),
) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val location by viewModel.location.collectAsStateWithLifecycle()
    val aiNotice by viewModel.aiNotice.collectAsStateWithLifecycle()
    val submitting by viewModel.submitting.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(error) {
        error?.let { snackbar.showSnackbar(it); viewModel.clearError() }
    }
    fun notYet(feature: String) = scope.launch { snackbar.showSnackbar("$feature belum tersedia di MVP ini") }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = Color.White,
        bottomBar = {
            Column(
                Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PillButton(
                    text = if (submitting) "Menyimpan…" else "Kirim laporan",
                    onClick = { viewModel.submit(onSubmitted) },
                    enabled = draft.eventType != null && !submitting,
                )
                Text(
                    if (draft.eventType == null) "Pilih jenis kejadian dulu" else "Tanpa sinyal? Laporan disimpan dan terkirim otomatis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                )
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Header(onBack, location)
            EventSection(draft.eventType, viewModel::setEvent)
            EvidenceSection(draft, aiNotice, onOpenCamera, viewModel::removePhoto, onOpenAiResult, onVideo = { notYet("Video") }, onAudio = { notYet("Rekaman suara") })
            GroupSection(draft.animalGroup, viewModel::setGroup)
            if (draft.photoPath == null) {
                ManualSpeciesSection(draft.manualSpecies?.species.orEmpty(), viewModel::setManualSpecies)
            }
            UrgencySection(draft, viewModel::setUrgency)
            CountSection(draft.count, viewModel::changeCount)
            LocationSection(location, draft, onOpenBidik)
            NoteSection(draft, viewModel::setDescription)
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Header(onBack: () -> Unit, location: GeoPoint?) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack, Modifier.padding(start = 0.dp))
            val (label, ok) = when {
                location == null -> "Mencari GPS…" to false
                location.isDemo -> "Lokasi demo" to false
                else -> "GPS terkunci · ±${location.accuracyM?.roundToInt() ?: "?"} m" to true
            }
            Row(
                Modifier.background(TintLime, CircleShape).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.size(7.dp).background(if (ok) SiagaTheme.status.observasi else SiagaTheme.status.waspada, CircleShape))
                Text(label, style = MaterialTheme.typography.labelMedium, color = SiagaTheme.status.observasiText)
            }
        }
        Text("Lapor Cepat", style = MaterialTheme.typography.displaySmall)
        Text("Hanya jenis kejadian yang wajib. Ambil foto dari jarak aman.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
    }
}

@Composable
private fun SectionTitle(text: String, trailing: String? = null, trailingColor: Color = InkMuted) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text, style = MaterialTheme.typography.titleSmall)
        trailing?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = trailingColor) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventSection(selected: EventType?, onSelect: (EventType) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Apa yang terjadi?", "wajib", ActionPink)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EventType.entries.forEach { e ->
                val on = e == selected
                Text(
                    e.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (on) Color.White else Ink,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (on) ActionPink else SurfaceMuted)
                        .clickable(role = Role.RadioButton) { onSelect(e) }
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                )
            }
        }
    }
}

@Composable
private fun EvidenceSection(
    draft: ReportDraft,
    aiNotice: String?,
    onCamera: () -> Unit,
    onRemove: () -> Unit,
    onOpenAi: () -> Unit,
    onVideo: () -> Unit,
    onAudio: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Bukti", "(opsional)")
        if (draft.photoPath == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MediaTile("Foto", Icons.Rounded.PhotoCamera, highlighted = true, onClick = onCamera, modifier = Modifier.weight(1f))
                MediaTile("Video ≤ 30 dtk", Icons.Rounded.Videocam, onClick = onVideo, modifier = Modifier.weight(1f))
                MediaTile("Suara", Icons.Rounded.Mic, onClick = onAudio, modifier = Modifier.weight(1f))
            }
            Text("Laporan tanpa foto tetap diproses sama pentingnya.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
        } else {
            Row(
                Modifier.fillMaxWidth().background(TintLime, RoundedCornerShape(22.dp)).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    model = java.io.File(draft.photoPath),
                    contentDescription = "Foto bukti",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    when {
                        draft.aiRunning -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = ActionPink)
                                Text("Mengidentifikasi satwa…", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        draft.manualSpecies != null -> {
                            TagChip("INPUT MANUAL", Color.White, PinkDeep)
                            Text(draft.manualSpecies!!.species, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Ubah spesies",
                                style = MaterialTheme.typography.labelMedium,
                                color = PinkDeep,
                                modifier = Modifier.clickable(role = Role.Button, onClick = onOpenAi).padding(vertical = 4.dp),
                            )
                        }
                        draft.selectedSpecies != null -> {
                            TagChip("SARAN AI", Color.White, SiagaTheme.status.observasiText)
                            val s = draft.selectedSpecies!!
                            Text("${s.species} · ${(s.confidence * 100).roundToInt()}%", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Lihat ${draft.aiCandidates.size} kandidat / ganti",
                                style = MaterialTheme.typography.labelMedium,
                                color = PinkDeep,
                                modifier = Modifier.clickable(role = Role.Button, onClick = onOpenAi).padding(vertical = 4.dp),
                            )
                        }
                        else -> {
                            Text("Foto tersimpan", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Isi nama satwa manual",
                                style = MaterialTheme.typography.labelMedium,
                                color = PinkDeep,
                                modifier = Modifier.clickable(role = Role.Button, onClick = onOpenAi).padding(vertical = 4.dp),
                            )
                        }
                    }
                    aiNotice?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = InkSubtle) }
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Hapus foto", tint = InkSubtle)
                }
            }
        }
    }
}

@Composable
private fun MediaTile(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, highlighted: Boolean = false) {
    Column(
        modifier
            .height(76.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (highlighted) TintPink else SurfaceMuted)
            .then(if (highlighted) Modifier.border(2.dp, Color(0xFFE8A3BC), RoundedCornerShape(20.dp)) else Modifier)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (highlighted) ActionPink else Ink)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun GroupSection(selected: AnimalGroup?, onSelect: (AnimalGroup) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Kelompok satwa")
        AnimalGroup.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { g ->
                    val on = g == selected
                    Column(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 84.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(g.tint())
                            .border(2.dp, if (on) ActionPink else Color.Transparent, RoundedCornerShape(20.dp))
                            .clickable(role = Role.RadioButton) { onSelect(g) }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(g.label, style = MaterialTheme.typography.titleSmall)
                        Text(g.examples, style = MaterialTheme.typography.labelSmall, color = InkSubtle)
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualSpeciesSection(value: String, onChange: (String) -> Unit) {
    var input by remember { mutableStateOf(value) }
    LaunchedEffect(value) {
        if (value.isEmpty() && input.isNotBlank()) input = ""
        else if (value.isNotEmpty() && !input.trim().equals(value, ignoreCase = true)) input = value
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle("Nama satwa", "(opsional)")
        OutlinedTextField(
            value = input,
            onValueChange = {
                input = it
                onChange(it)
            },
            placeholder = { Text("Contoh: Biawak, Ular kobra, Monyet") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = SurfaceMuted,
                focusedContainerColor = SurfaceMuted,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = ActionPink,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun UrgencySection(draft: ReportDraft, onSelect: (RiskLevel) -> Unit) {
    val raised = draft.eventType == EventType.HUMAN_ATTACK
    val level = if (raised) RiskLevel.DARURAT else draft.userUrgency
    val hint = when (level) {
        RiskLevel.OBSERVASI -> "Satwa terlihat di habitatnya, tidak mengancam warga."
        RiskLevel.WASPADA -> "Satwa masuk kebun atau ladang dekat desa."
        RiskLevel.DARURAT -> "Konflik aktif atau ada ancaman ke warga. Petugas langsung dikabari."
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Seberapa mendesak?")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RiskLevel.entries.forEach { r ->
                val on = r == level
                Row(
                    Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(if (on) Ink else SurfaceMuted)
                        .clickable(role = Role.RadioButton) { onSelect(r) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(8.dp).background(if (on) Color.White else riskColor(r), CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Text(r.label, style = MaterialTheme.typography.labelMedium, color = if (on) Color.White else Ink)
                }
            }
        }
        Text(hint, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        if (raised) {
            Text(
                "Dinaikkan otomatis ke Darurat: serangan ke manusia selalu Darurat.",
                style = MaterialTheme.typography.bodySmall,
                color = SiagaTheme.status.daruratText,
                modifier = Modifier.fillMaxWidth().background(SiagaTheme.status.daruratTint, RoundedCornerShape(12.dp)).padding(10.dp),
            )
        }
    }
}

@Composable
private fun CountSection(count: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        SectionTitle("Jumlah individu")
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange(-1) }, modifier = Modifier.size(48.dp).border(BorderStroke(1.5.dp, Outline), CircleShape)) {
                Text("−", style = MaterialTheme.typography.titleLarge)
            }
            Text(count.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(40.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            IconButton(onClick = { onChange(1) }, modifier = Modifier.size(48.dp).background(Ink, CircleShape)) {
                Text("+", style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
        }
    }
}

@Composable
private fun LocationSection(location: GeoPoint?, draft: ReportDraft, onBidik: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Lokasi")
        Column(
            Modifier.fillMaxWidth().background(SurfaceMuted, RoundedCornerShape(22.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.Place, contentDescription = null)
                Column {
                    Text(
                        location?.let { "${formatCoord(it.lat)}, ${formatCoord(it.lng)}" } ?: "Mencari lokasi…",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text("Posisimu" + if (location?.isDemo == true) " (lokasi demo)" else "", style = MaterialTheme.typography.bodySmall, color = InkSubtle)
                }
            }
            draft.aim?.let { aim ->
                Text(
                    "Satwa ±${aim.distanceM.roundToInt()} m arah ${GeoMath.cardinal(aim.azimuthTrueDeg).lowercase()} (${aim.azimuthTrueDeg.roundToInt()}°)",
                    style = MaterialTheme.typography.labelMedium,
                    color = SiagaTheme.status.observasiText,
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(Ink)
                    .clickable(role = Role.Button, onClick = onBidik),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Explore, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (draft.aim == null) "Bidik Satwa: arah & jarak" else "Bidik ulang", color = Color.White, style = MaterialTheme.typography.labelMedium)
            }
            Text(
                "Agar petugas tahu posisi satwa, bukan hanya posisimu",
                style = MaterialTheme.typography.labelSmall,
                color = InkSubtle,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun NoteSection(draft: ReportDraft, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("Catatan")
            if (draft.descriptionSource != DescriptionSource.MANUAL) {
                TagChip(
                    if (draft.descriptionSource == DescriptionSource.AI_DRAFT) "DRAF AI · BISA DISUNTING" else "DRAF AI · DISUNTING",
                    TintLime,
                    SiagaTheme.status.observasiText,
                )
            }
        }
        OutlinedTextField(
            value = draft.description,
            onValueChange = onChange,
            placeholder = { Text("Contoh: satwa menuju arah sungai, warga sudah menjauh.") },
            minLines = 3,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = SurfaceMuted,
                focusedContainerColor = SurfaceMuted,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = ActionPink,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
