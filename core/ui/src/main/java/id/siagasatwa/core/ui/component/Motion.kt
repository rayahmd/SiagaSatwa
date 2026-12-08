package id.siagasatwa.core.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Konstanta gerak SiagaSatwa. Semua animasi sengaja singkat dan berhingga: animasi tanpa henti
 * membuat uji Compose tidak pernah idle (lihat CLAUDE.md), jadi hanya layar SOS yang boleh punya.
 */
object SiagaMotion {
    const val SHORT = 180
    const val MEDIUM = 280
    /** Kurva deselerasi halus ala Material 3 Emphasized agar gerakan berhenti mulus tanpa patah. */
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    /** Jeda antar-item saat daftar muncul berurutan. */
    const val STAGGER = 30
    /** Item ke-n setelah ini muncul bersamaan agar daftar panjang tidak terasa lambat. */
    const val MAX_STAGGERED = 6
}

/** Mengecilkan elemen sedikit saat ditekan lalu memantul kembali, memberi kesan tombol "hidup". */
fun Modifier.pressScale(interactionSource: InteractionSource, pressedScale: Float = 0.96f): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Dipertahankan sebagai no-op agar daftar langsung tampil mulus tanpa animasi geser ke atas (swipe-up)
 * yang terasa patah saat cold-start.
 */
fun Modifier.appearIn(index: Int = 0, offsetDp: Int = 10): Modifier = this

/** Warna item navigasi bawah yang berpindah halus antara aktif (pink) dan tidak aktif. */
@androidx.compose.runtime.Composable
fun animatedTabColor(active: Boolean): androidx.compose.ui.graphics.Color {
    val color by androidx.compose.animation.animateColorAsState(
        targetValue = if (active) id.siagasatwa.core.ui.theme.ActionPink else androidx.compose.ui.graphics.Color(0xFF8A8A85),
        animationSpec = tween(SiagaMotion.MEDIUM),
        label = "tabColor",
    )
    return color
}

/** Ikon tab aktif sedikit membesar dengan pantulan pegas. */
fun Modifier.tabBounce(active: Boolean): Modifier = composed {
    val scale by animateFloatAsState(
        targetValue = if (active) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "tabBounce",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
