package id.siagasatwa.feature.report.ai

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import dagger.hilt.android.lifecycle.HiltViewModel
import id.siagasatwa.core.ai.RegionSpecies
import id.siagasatwa.core.ui.component.BackButton
import id.siagasatwa.core.ui.component.PillButton
import id.siagasatwa.core.ui.component.TagChip
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.Divider
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.InkSubtle
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SiagaTheme
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintLime
import id.siagasatwa.core.ui.theme.TintPink
import id.siagasatwa.feature.report.flow.ReportFlow
import java.io.File
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class AiResultViewModel @Inject constructor(private val flow: ReportFlow) : ViewModel() {
    val draft = flow.draft
    val notice = flow.aiNotice
    fun select(i: Int) = flow.selectCandidate(i)
    fun saveManual(name: String) = flow.setManualSpecies(name, updateDraftFromTemplate = true)
    fun skipSpecies() = flow.clearSpeciesSelection()
}

/**
 * AI-1 + AI-8: tampil langsung setelah foto diambil.
 * Menampilkan hingga 3 kandidat satwa se-Indonesia dari Gemini; jika tidak ada yang cocok
 * (atau offline/gagal), pelapor bisa langsung memasukkan nama satwa secara manual.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiResultScreen(onBack: () -> Unit, onOpenGuide: () -> Unit, viewModel: AiResultViewModel = hiltViewModel()) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()

    var manualMode by remember { mutableStateOf(draft.manualSpecies != null) }
    var manualText by remember { mutableStateOf(draft.manualSpecies?.species.orEmpty()) }

    // Jika AI selesai tanpa kandidat (offline/kuota habis/tidak terdeteksi), otomatis buka input manual.
    LaunchedEffect(draft.aiRunning, draft.aiCandidates.size) {
        if (!draft.aiRunning && draft.aiCandidates.isEmpty()) {
            manualMode = true
        }
    }

    val showingManual = !draft.aiRunning && (manualMode || draft.aiCandidates.isEmpty())
    val badgeText = when {
        draft.aiRunning -> "MENGANALISIS FOTO…"
        showingManual -> "INPUT MANUAL"
        notice != null -> "SARAN AI · ${notice!!.uppercase()}"
        else -> "SARAN AI"
    }

    Column(Modifier.fillMaxSize().background(Color.White).imePadding()) {
        Box(Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)).background(TintLime)) {
            draft.photoPath?.let {
                AsyncImage(model = File(it), contentDescription = "Foto laporan", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            BackButton(onBack, Modifier.statusBarsPadding().padding(8.dp).background(Color.White, CircleShape))
            TagChip(
                badgeText,
                Color.White,
                if (showingManual) PinkDeep else SiagaTheme.status.observasiText,
                Modifier.align(Alignment.BottomStart).padding(20.dp),
            )
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when {
                draft.aiRunning -> {
                    Text("Mengidentifikasi satwa…", style = MaterialTheme.typography.headlineMedium)
                    Text("Gemini sedang menganalisis foto beserta lokasi GPS kamu.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    LinearProgressIndicator(Modifier.fillMaxWidth(), color = ActionPink)
                }

                showingManual -> {
                    Text("Masukkan nama satwa", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        notice ?: "Ketik nama satwa yang kamu lihat, atau pilih cepat dari daftar satwa Indonesia di bawah.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                    )
                    OutlinedTextField(
                        value = manualText,
                        onValueChange = { manualText = it },
                        placeholder = { Text("Contoh: Biawak, Macan tutul, Ular kobra") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = SurfaceMuted,
                            focusedContainerColor = SurfaceMuted,
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = ActionPink,
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("manual_species_input"),
                    )
                    val query = manualText.trim().lowercase()
                    val suggestions = remember(query) {
                        val all = RegionSpecies.INDONESIA
                        if (query.isEmpty()) all.take(10)
                        else all.filter { it.species.lowercase().contains(query) || it.scientificName.lowercase().contains(query) }.take(10)
                    }
                    if (suggestions.isNotEmpty()) {
                        Text("Pilihan cepat satwa Indonesia", style = MaterialTheme.typography.labelMedium, color = InkSubtle)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            suggestions.forEach { s ->
                                val selected = manualText.trim().equals(s.species, ignoreCase = true)
                                Text(
                                    s.species,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else Ink,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) ActionPink else SurfaceMuted)
                                        .clickable(role = Role.Button) { manualText = s.species }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }

                else -> {
                    Text("Satwa apa ini?", style = MaterialTheme.typography.headlineMedium)
                    Text("Saran AI berdasarkan foto & lokasi wilayah Indonesia. Pilih yang paling sesuai.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    draft.aiCandidates.forEachIndexed { i, c ->
                        val on = draft.manualSpecies == null && i == draft.selectedCandidate
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .border(2.dp, if (on) ActionPink else Divider, RoundedCornerShape(20.dp))
                                .clickable(role = Role.RadioButton) { viewModel.select(i) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(c.species, style = MaterialTheme.typography.titleSmall)
                                Text("${(c.confidence * 100).roundToInt()}%", style = MaterialTheme.typography.titleSmall)
                            }
                            LinearProgressIndicator(
                                progress = { c.confidence.coerceAtLeast(0.03f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                color = if (on) ActionPink else Color(0xFFB9B9B2),
                                trackColor = Color(0xFFEFEFEA),
                            )
                            Row {
                                if (c.scientificName.isNotBlank()) {
                                    Text(c.scientificName, style = MaterialTheme.typography.labelSmall, fontStyle = FontStyle.Italic, color = InkSubtle)
                                    Text(" · ", style = MaterialTheme.typography.labelSmall, color = InkSubtle)
                                }
                                Text(if (c.isProtected) "Dilindungi" else "Tidak dilindungi", style = MaterialTheme.typography.labelSmall, color = InkSubtle)
                            }
                        }
                    }
                    if (draft.description.isNotBlank()) {
                        Column(Modifier.fillMaxWidth().background(SurfaceMuted, RoundedCornerShape(20.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("DRAF CATATAN AI", style = MaterialTheme.typography.labelSmall, color = InkSubtle)
                            Text(draft.description, style = MaterialTheme.typography.bodyMedium)
                            Text("Jarak dan arah dihitung dari sensor ponsel, bukan ditebak AI.", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(TintPink).clickable(role = Role.Button, onClick = onOpenGuide).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = PinkDeep)
                        Text("Panduan aman: ${draft.selectedSpecies?.species?.lowercase() ?: "satwa liar"}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when {
                draft.aiRunning -> {
                    PillButton("Menunggu hasil AI…", onClick = {}, enabled = false)
                    Text(
                        "Lewati & isi manual",
                        style = MaterialTheme.typography.labelMedium,
                        color = PinkDeep,
                        modifier = Modifier.clickable(role = Role.Button) {
                            viewModel.skipSpecies()
                            manualMode = true
                        }.padding(12.dp),
                    )
                }

                showingManual -> {
                    PillButton(
                        text = "Simpan spesies",
                        enabled = manualText.isNotBlank(),
                        onClick = {
                            viewModel.saveManual(manualText)
                            onBack()
                        },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (draft.aiCandidates.isNotEmpty()) {
                            Text(
                                "Lihat saran AI lagi",
                                style = MaterialTheme.typography.labelMedium,
                                color = InkSubtle,
                                modifier = Modifier.clickable(role = Role.Button) { manualMode = false }.padding(12.dp),
                            )
                        }
                        Text(
                            "Lanjut tanpa nama satwa",
                            style = MaterialTheme.typography.labelMedium,
                            color = PinkDeep,
                            modifier = Modifier.clickable(role = Role.Button) {
                                viewModel.skipSpecies()
                                onBack()
                            }.padding(12.dp),
                        )
                    }
                }

                else -> {
                    PillButton("Pakai hasil ini", onClick = onBack)
                    Text(
                        "Tidak ada yang cocok? Isi manual",
                        style = MaterialTheme.typography.labelMedium,
                        color = PinkDeep,
                        modifier = Modifier.clickable(role = Role.Button) { manualMode = true }.padding(14.dp),
                    )
                }
            }
        }
    }
}
