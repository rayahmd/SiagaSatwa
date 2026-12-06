package id.siagasatwa.ui.nav

import androidx.compose.foundation.background
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import id.siagasatwa.core.ui.component.SiagaMotion
import id.siagasatwa.core.ui.component.animatedTabColor
import id.siagasatwa.core.ui.component.pressScale
import id.siagasatwa.core.ui.component.tabBounce
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.Divider

/** Navigasi bawah: Beranda, Laporan, Lapor (tombol tengah menonjol), Panduan, Kontak darurat. */
@Composable
fun SiagaBottomBar(
    current: String?,
    onHome: () -> Unit,
    onReports: () -> Unit,
    onLapor: () -> Unit,
    onGuide: () -> Unit,
    onSos: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding()) {
        HorizontalDivider(color = Divider)
        Row(Modifier.fillMaxWidth().height(68.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Item(Icons.Rounded.Home, "Beranda", current == Routes.HOME, onHome, Modifier.weight(1f))
            Item(Icons.AutoMirrored.Rounded.List, "Laporan saya", current == Routes.REPORTS, onReports, Modifier.weight(1f))
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                val laporPress = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onLapor,
                    interactionSource = laporPress,
                    modifier = Modifier.size(52.dp).pressScale(laporPress, pressedScale = 0.9f).background(ActionPink, RoundedCornerShape(16.dp)),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Lapor Cepat", tint = Color.White)
                }
            }
            Item(Icons.AutoMirrored.Rounded.MenuBook, "Panduan", current == Routes.GUIDE, onGuide, Modifier.weight(1f))
            Item(Icons.Rounded.Call, "Kontak darurat dan SOS", current == Routes.SOS, onSos, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Item(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        IconButton(onClick = onClick, modifier = Modifier.size(56.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val tint = animatedTabColor(active)
                // Titik penanda tab aktif tumbuh/menyusut, bukan muncul mendadak.
                val dot by animateDpAsState(if (active) 5.dp else 0.dp, tween(SiagaMotion.MEDIUM), label = "tabDot")
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.tabBounce(active))
                Box(Modifier.size(5.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(dot).background(ActionPink, CircleShape))
                }
            }
        }
    }
}
