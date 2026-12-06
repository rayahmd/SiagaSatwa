package id.siagasatwa.feature.report.bidik

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagasatwa.core.location.GeoMath
import id.siagasatwa.core.model.DistanceBucket
import id.siagasatwa.core.model.DistanceMethod
import id.siagasatwa.core.model.HeadingAccuracy
import id.siagasatwa.core.ui.component.OutlinePillButton
import id.siagasatwa.core.ui.component.PillButton
import id.siagasatwa.core.ui.component.formatCoord
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.InkSubtle
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SiagaTheme
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintLime
import id.siagasatwa.core.ui.theme.TintPink
import id.siagasatwa.feature.report.camera.CameraPermissionGate
import id.siagasatwa.feature.report.camera.CameraPreview
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun BidikScreen(onClose: () -> Unit, onDone: () -> Unit, viewModel: BidikViewModel = hiltViewModel()) {
    val reading by viewModel.reading.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val canAim = viewModel.availability.canAim
    var closing by remember { mutableStateOf(false) }

    CameraPermissionGate {
        Box(Modifier.fillMaxSize().background(Color(0xFF10301C))) {
            CameraPreview(imageCapture = null, modifier = Modifier.fillMaxSize())

            // Garis bidik di tengah layar
            Canvas(Modifier.align(Alignment.Center).padding(bottom = 220.dp).size(72.dp)) {
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(Color.White, radius = size.minDimension * 0.34f, center = c, style = Stroke(width = 3.dp.toPx()))
                val l = size.minDimension / 2
                drawLine(Color.White, Offset(c.x, 0f), Offset(c.x, c.y - l * 0.5f), 3.dp.toPx())
                drawLine(Color.White, Offset(c.x, c.y + l * 0.5f), Offset(c.x, size.height), 3.dp.toPx())
                drawLine(Color.White, Offset(0f, c.y), Offset(c.x - l * 0.5f, c.y), 3.dp.toPx())
                drawLine(Color.White, Offset(c.x + l * 0.5f, c.y), Offset(size.width, c.y), 3.dp.toPx())
                drawCircle(Color(0xFFF28DB0), radius = 4.dp.toPx(), center = c)
            }

            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (!closing) { closing = true; onClose() } },
                        modifier = Modifier.size(48.dp).background(Color(0x8C1B1B1B), CircleShape),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup Bidik Satwa", tint = Color.White)
                    }
                    val acc = reading?.accuracy
                    val low = acc == HeadingAccuracy.LOW || acc == HeadingAccuracy.UNRELIABLE || reading?.magneticInterference == true
                    Text(
                        when {
                            !canAim -> "Kompas tidak tersedia"
                            reading == null -> "Menyiapkan sensor…"
                            low -> "Akurasi kompas rendah"
                            else -> "Akurasi kompas ${if (acc == HeadingAccuracy.HIGH) "tinggi" else "sedang"}"
                        },
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .background(if (low || !canAim) SiagaTheme.status.darurat else Color(0x8C1B1B1B), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
                if (canAim) {
                    val az = reading?.let { viewModel.trueAzimuth(it) }
                    Text(
                        az?.let { "${it.roundToInt()}° · ${GeoMath.cardinal(it)}" } ?: "—",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .background(Color(0x991B1B1B), RoundedCornerShape(16.dp))
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                    )
                }
                if (reading?.isShaky == true) {
                    Text(
                        "Tahan ponsel agar stabil",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.align(Alignment.CenterHorizontally).background(Color(0x991B1B1B), CircleShape).padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            BottomPanel(
                state = state,
                canAim = canAim,
                depression = reading?.depressionDeg,
                onLockDirection = viewModel::lockDirection,
                onManualDirection = viewModel::lockManualDirection,
                onLockDistance = viewModel::lockDistance,
                onBucket = viewModel::chooseBucket,
                onReset = viewModel::reset,
                onConfirm = {
                    if (!closing) {
                        closing = true
                        viewModel.confirm()
                        onDone()
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            if (viewModel.needsCalibration(reading)) {
                CalibrationOverlay(onDismiss = viewModel::dismissCalibration)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BottomPanel(
    state: BidikState,
    canAim: Boolean,
    depression: Double?,
    onLockDirection: () -> Unit,
    onManualDirection: (Double) -> Unit,
    onLockDistance: () -> Unit,
    onBucket: (DistanceBucket) -> Unit,
    onReset: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .navigationBarsPadding()
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BidikStep.entries.forEach { s ->
                Box(
                    Modifier.weight(1f).height(5.dp).clip(CircleShape)
                        .background(if (s.ordinal <= state.step.ordinal) MaterialTheme.colorScheme.primary else Color(0xFFEFEFEA)),
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().background(SurfaceMuted, RoundedCornerShape(14.dp)).padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = PinkDeep, modifier = Modifier.size(16.dp))
            Text("Ambil dari jarak aman, keselamatan Anda lebih penting dari foto.", style = MaterialTheme.typography.bodySmall)
        }

        when (state.step) {
            BidikStep.DIRECTION -> {
                Text("LANGKAH 1 · ARAH", style = MaterialTheme.typography.labelSmall, color = PinkDeep)
                if (canAim) {
                    Text("Arahkan tanda + ke badan satwa", style = MaterialTheme.typography.titleLarge)
                    Text("Tahan ponsel tegak, kamera menghadap satwa.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    PillButton("Kunci arah", onClick = onLockDirection)
                } else {
                    Text("Ke arah mana satwa terlihat?", style = MaterialTheme.typography.titleLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        (0 until 8).forEach { i ->
                            val bearing = i * 45.0
                            Chip(GeoMath.cardinal(bearing)) { onManualDirection(bearing) }
                        }
                    }
                }
            }
            BidikStep.DISTANCE -> {
                Text("LANGKAH 2 · JARAK", style = MaterialTheme.typography.labelSmall, color = PinkDeep)
                Text("Turunkan tanda + ke kaki satwa", style = MaterialTheme.typography.titleLarge)
                Text(
                    depression?.let { "Sudut tunduk ${String.format(Locale("id"), "%.1f", it)}°" } ?: "Menunggu sensor…",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                )
                state.message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = SiagaTheme.status.daruratText) }
                Text("Atau pilih rentang jarak:", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DistanceBucket.entries.forEach { b -> Chip(b.label) { onBucket(b) } }
                }
                PillButton("Kunci jarak", onClick = onLockDistance)
            }
            BidikStep.RESULT -> {
                val az = state.lockedAzimuthTrue ?: 0.0
                Text("POSISI SATWA TERHITUNG", style = MaterialTheme.typography.labelSmall, color = SiagaTheme.status.observasiText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Stat("${az.roundToInt()}° ${GeoMath.cardinalShort(az)}", "Arah dari kamu", TintLime, Modifier.weight(1f))
                    Stat(
                        "± ${state.distanceM?.roundToInt() ?: 0} m",
                        if (state.distanceMethod == DistanceMethod.PITCH) "Dari sudut tunduk" else "Rentang manual",
                        TintPink,
                        Modifier.weight(1f),
                    )
                }
                state.animal?.let { (lat, lng) ->
                    Text(
                        "Satwa di ${formatCoord(lat)}, ${formatCoord(lng)} (ketidakpastian ±${state.uncertaintyM?.roundToInt() ?: 0} m)",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinePillButton("Ulangi", onClick = onReset)
                    PillButton("Pakai di laporan", onClick = onConfirm, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Chip(label: String, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier
            .clip(CircleShape)
            .background(SurfaceMuted)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    )
}

@Composable
private fun Stat(value: String, label: String, bg: Color, modifier: Modifier = Modifier) {
    Column(modifier.background(bg, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.labelSmall, color = InkSubtle)
    }
}

/** S10: kalibrasi kompas — gerakkan ponsel membentuk angka 8. */
@Composable
private fun CalibrationOverlay(onDismiss: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xE010301C)).padding(36.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Canvas(Modifier.size(width = 140.dp, height = 70.dp)) {
                val w = size.width
                val h = size.height
                drawCircle(Color(0xFFF7B5CB), radius = h / 2.4f, center = Offset(w * 0.3f, h / 2), style = Stroke(3.dp.toPx()))
                drawCircle(Color(0xFFF7B5CB), radius = h / 2.4f, center = Offset(w * 0.7f, h / 2), style = Stroke(3.dp.toPx()))
            }
            Text("Kalibrasi kompas", style = MaterialTheme.typography.titleLarge, color = Color.White)
            Text(
                "Gerakkan ponsel membentuk angka 8 beberapa kali. Jauhi motor atau pagar besi.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Sudah, lanjutkan",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0x33FFFFFF))
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .padding(horizontal = 22.dp, vertical = 14.dp),
            )
        }
    }
}
