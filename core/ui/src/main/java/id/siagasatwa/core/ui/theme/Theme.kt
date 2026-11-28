package id.siagasatwa.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SiagaColors = lightColorScheme(
    primary = ActionPink,
    onPrimary = Color.White,
    primaryContainer = TintPink,
    onPrimaryContainer = Ink,
    secondary = ForestGreen,
    onSecondary = Color.White,
    secondaryContainer = TintLime,
    onSecondaryContainer = Ink,
    background = Surface,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = InkMuted,
    outline = Outline,
    outlineVariant = Divider,
    error = Color(0xFFC83E2B),
)

private val SiagaShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

@Composable
fun SiagaSatwaTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalStatusColors provides StatusColors()) {
        MaterialTheme(
            colorScheme = SiagaColors,
            typography = SiagaTypography,
            shapes = SiagaShapes,
            content = content,
        )
    }
}

object SiagaTheme {
    val status: StatusColors
        @Composable get() = LocalStatusColors.current
}
