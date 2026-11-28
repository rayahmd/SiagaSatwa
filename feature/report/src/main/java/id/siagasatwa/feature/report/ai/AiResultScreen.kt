package id.siagasatwa.feature.report.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import dagger.hilt.android.lifecycle.HiltViewModel
import id.siagasatwa.core.ui.component.BackButton
import id.siagasatwa.core.ui.component.PillButton
import id.siagasatwa.core.ui.component.TagChip
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.Divider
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
    fun rejectAll() = flow.update { it.copy(aiCandidates = emptyList(), selectedCandidate = 0) }
}

/** AI-1 + AI-8: tiga kandidat spesies berlabel "Saran AI"; keputusan akhir tetap di petugas. */
@Composable
fun AiResultScreen(onBack: () -> Unit, onOpenGuide: () -> Unit, viewModel: AiResultViewModel = hiltViewModel()) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(Color.White)) {
        Box(Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)).background(TintLime)) {
            draft.photoPath?.let {
                AsyncImage(model = File(it), contentDescription = "Foto laporan", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            BackButton(onBack, Modifier.statusBarsPadding().padding(8.dp).background(Color.White, CircleShape))
            TagChip(
                if (notice != null) "SARAN AI · ${notice!!.uppercase()}" else "SARAN AI",
                Color.White,
                SiagaTheme.status.observasiText,
                Modifier.align(Alignment.BottomStart).padding(20.dp),
            )
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Satwa apa ini?", style = MaterialTheme.typography.headlineMedium)
            Text("Kandidat dibatasi spesies yang ada di wilayahmu. Pilih yang paling sesuai.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
            if (draft.aiRunning) LinearProgressIndicator(Modifier.fillMaxWidth(), color = ActionPink)
            draft.aiCandidates.forEachIndexed { i, c ->
                val on = i == draft.selectedCandidate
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
                        Text(c.scientificName, style = MaterialTheme.typography.labelSmall, fontStyle = FontStyle.Italic, color = InkSubtle)
                        Text(" · " + if (c.isProtected) "Dilindungi" else "Tidak dilindungi", style = MaterialTheme.typography.labelSmall, color = InkSubtle)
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
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PillButton("Pakai hasil ini", onClick = onBack)
            Text(
                "Tidak ada yang cocok",
                style = MaterialTheme.typography.labelMedium,
                color = PinkDeep,
                modifier = Modifier.clickable(role = Role.Button) { viewModel.rejectAll(); onBack() }.padding(14.dp),
            )
        }
    }
}
