package id.siagasatwa.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = Color(0xFF1B1B1B)) {
    IconButton(onClick = onClick, modifier = modifier.size(48.dp)) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = tint)
    }
}

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier, color: Color = Color(0xFF1B1B1B)) {
    Text(text, style = MaterialTheme.typography.displaySmall, color = color, modifier = modifier)
}

@Composable
fun NotificationDot(modifier: Modifier = Modifier) {
    Box(modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape), contentAlignment = Alignment.Center) {}
}

private val indo = Locale("id", "ID")

fun formatRelative(millis: Long, now: Long = System.currentTimeMillis()): String {
    val diffMin = (now - millis) / 60_000
    return when {
        diffMin < 1 -> "Baru saja"
        diffMin < 60 -> "$diffMin mnt lalu"
        diffMin < 24 * 60 -> "${diffMin / 60} jam lalu"
        diffMin < 48 * 60 -> "Kemarin"
        else -> SimpleDateFormat("d MMM", indo).format(Date(millis))
    }
}

fun formatClock(millis: Long): String = SimpleDateFormat("HH.mm", indo).format(Date(millis)) + " WIB"

fun formatDateTime(millis: Long): String = SimpleDateFormat("d MMM, HH.mm", indo).format(Date(millis)) + " WIB"

fun formatCoord(value: Double): String = String.format(Locale.US, "%.4f", value)
