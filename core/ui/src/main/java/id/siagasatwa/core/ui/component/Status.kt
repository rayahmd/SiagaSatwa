package id.siagasatwa.core.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.core.ui.theme.SiagaTheme

@Composable
fun riskColor(level: RiskLevel): Color = when (level) {
    RiskLevel.DARURAT -> SiagaTheme.status.darurat
    RiskLevel.WASPADA -> SiagaTheme.status.waspada
    RiskLevel.OBSERVASI -> SiagaTheme.status.observasi
}

@Composable
fun riskTextColor(level: RiskLevel): Color = when (level) {
    RiskLevel.DARURAT -> SiagaTheme.status.daruratText
    RiskLevel.WASPADA -> SiagaTheme.status.waspadaText
    RiskLevel.OBSERVASI -> SiagaTheme.status.observasiText
}

/** Badge pil berisi level, teks kontras (WASPADA memakai teks gelap). */
@Composable
fun RiskBadge(level: RiskLevel, modifier: Modifier = Modifier) {
    val bg by animateColorAsState(riskColor(level), tween(SiagaMotion.MEDIUM), label = "riskBadgeBg")
    val fg by animateColorAsState(if (level == RiskLevel.WASPADA) Color(0xFF1B1B1B) else Color.White, tween(SiagaMotion.MEDIUM), label = "riskBadgeFg")
    Text(
        text = level.label.uppercase(),
        color = fg,
        style = MaterialTheme.typography.labelSmall,
        modifier = modifier
            .background(bg, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** Titik status + label kecil, dipakai di kartu dan daftar. */
@Composable
fun RiskDotLabel(level: RiskLevel, trailing: String? = null, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(7.dp).background(riskColor(level), CircleShape))
        Text(
            text = level.label.uppercase() + (trailing?.let { " · $it" } ?: ""),
            color = riskTextColor(level),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
fun TagChip(text: String, background: Color, contentColor: Color = Color(0xFF1B1B1B), modifier: Modifier = Modifier) {
    val bg by animateColorAsState(background, tween(SiagaMotion.MEDIUM), label = "tagChipBg")
    val fg by animateColorAsState(contentColor, tween(SiagaMotion.MEDIUM), label = "tagChipFg")
    Text(
        text = text,
        color = fg,
        style = MaterialTheme.typography.labelSmall,
        modifier = modifier.background(bg, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
