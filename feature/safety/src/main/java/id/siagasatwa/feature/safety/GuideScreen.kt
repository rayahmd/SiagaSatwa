package id.siagasatwa.feature.safety

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import id.siagasatwa.core.ui.component.AnimalIllustration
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

@Composable
fun GuideScreen(onOpenSos: () -> Unit, initialTab: Int = 0) {
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }
    val g = SafetyGuides.all[tab]
    Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding()) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Panduan Mitigasi", style = MaterialTheme.typography.headlineMedium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SafetyGuides.all.forEachIndexed { i, guide ->
                    val on = i == tab
                    Text(
                        guide.tab,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (on) Color.White else Ink,
                        modifier = Modifier.clip(CircleShape).background(if (on) ActionPink else SurfaceMuted)
                            .clickable(role = Role.Tab) { tab = i }.heightIn(min = 40.dp).padding(horizontal = 18.dp, vertical = 11.dp),
                    )
                }
            }
        }
        HorizontalDivider(color = Divider)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth().heightIn(min = 140.dp).background(g.animal.tint, RoundedCornerShape(28.dp))) {
                Column(Modifier.weight(1f).padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("SAAT BERPAPASAN", style = MaterialTheme.typography.labelSmall, color = InkSubtle)
                    Text(g.heading, style = MaterialTheme.typography.titleLarge)
                }
                AnimalIllustration(g.animal, Modifier.align(Alignment.Bottom).size(130.dp, 106.dp))
            }
            GuideList("Lakukan", g.dos, TintLime, SiagaTheme.status.observasiText, isDo = true)
            GuideList("Hindari", g.donts, TintPink, PinkDeep, isDo = false)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(TintPink).clickable(role = Role.Button, onClick = onOpenSos).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(48.dp).background(ActionPink, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Call, contentDescription = null, tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text("Kontak darurat & SOS", style = MaterialTheme.typography.titleSmall)
                    Text("Tim Respon Desa, Balai KSDA, 112", style = MaterialTheme.typography.bodySmall, color = InkSubtle)
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
            }
            Text(
                "Panduan ini tersedia offline. Sumber: SOP mitigasi konflik yang direview mitra konservasi.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
            )
        }
    }
}

@Composable
private fun GuideList(title: String, items: List<GuideItem>, bubble: Color, iconColor: Color, isDo: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        items.forEach { item ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(28.dp).background(bubble, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(if (isDo) Icons.Rounded.Check else Icons.Rounded.Close, contentDescription = null, tint = iconColor, modifier = Modifier.size(16.dp))
                }
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(item.title) }
                        withStyle(SpanStyle(color = InkMuted)) { append(" " + item.body) }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
