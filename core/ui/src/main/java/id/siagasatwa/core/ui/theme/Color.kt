package id.siagasatwa.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Token desain dari PRD Bagian 6
val ForestGreen = Color(0xFF1E5631)
val ActionPink = Color(0xFFCC3A6B)
val PinkDeep = Color(0xFFA82D58)
val PinkSoft = Color(0xFFF28DB0)
val Ink = Color(0xFF1B1B1B)
val InkMuted = Color(0xFF6B6B66)
val InkSubtle = Color(0xFF4D4D48)
val Surface = Color(0xFFFFFFFF)
val SurfaceMuted = Color(0xFFF4F5F0)
val Outline = Color(0xFFD9D9D3)
val Divider = Color(0xFFEFEFEA)

val TintLime = Color(0xFFEEF3CF)
val TintPink = Color(0xFFFBE1EA)
val TintPeach = Color(0xFFF7E6CF)
val TintSage = Color(0xFFE3EEDB)

@Immutable
data class StatusColors(
    val darurat: Color = Color(0xFFC83E2B),
    val waspada: Color = Color(0xFFD98A2B),
    val observasi: Color = Color(0xFF3F6A2E),
    val daruratText: Color = Color(0xFFA3301F),
    val waspadaText: Color = Color(0xFF6B3F08),
    val observasiText: Color = Color(0xFF2F5520),
    val daruratTint: Color = Color(0xFFFDF0EE),
)

val LocalStatusColors = staticCompositionLocalOf { StatusColors() }
