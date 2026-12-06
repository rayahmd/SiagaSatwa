package id.siagasatwa.core.ui.component

import androidx.compose.animation.core.Animatable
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
    const val MEDIUM = 300
    /** Jeda antar-item saat daftar muncul berurutan. */
    const val STAGGER = 45
    /** Item ke-n setelah ini muncul bersamaan agar daftar panjang tidak terasa lambat. */
    const val MAX_STAGGERED = 8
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
 * Elemen muncul dengan memudar sambil naik sedikit. [index] memberi jeda berurutan untuk item daftar.
 * Animasi hanya berjalan sekali per komposisi item.
 */
fun Modifier.appearIn(index: Int = 0, offsetDp: Int = 16): Modifier = composed {
    val progress = remember { Animatable(0f) }
    val offsetPx = with(LocalDensity.current) { offsetDp.dp.toPx() }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = SiagaMotion.MEDIUM,
                delayMillis = index.coerceIn(0, SiagaMotion.MAX_STAGGERED) * SiagaMotion.STAGGER,
                easing = FastOutSlowInEasing,
            ),
        )
    }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * offsetPx
    }
}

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
