package id.siagasatwa.feature.safety

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.siagasatwa.core.data.domain.Regions
import id.siagasatwa.core.data.repository.SosRepository
import id.siagasatwa.core.location.LocationProvider
import id.siagasatwa.core.model.GeoPoint
import id.siagasatwa.core.ui.component.StatusArt
import id.siagasatwa.core.ui.component.StatusIllustration
import id.siagasatwa.core.ui.component.formatCoord
import id.siagasatwa.core.ui.theme.Divider
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.SiagaTheme
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintPink
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SosPhase {
    data object Idle : SosPhase
    data class Countdown(val secondsLeft: Int) : SosPhase
    data object Sending : SosPhase
    data class Sent(val point: GeoPoint, val delivered: Boolean) : SosPhase
}

/** F10: tahan 3 detik → hitung mundur 10 detik dengan tombol Batal → lokasi terkirim. */
@HiltViewModel
class SosViewModel @Inject constructor(
    private val sos: SosRepository,
    private val location: LocationProvider,
) : ViewModel() {
    private val _phase = MutableStateFlow<SosPhase>(SosPhase.Idle)
    val phase = _phase.asStateFlow()
    private var job: Job? = null

    fun startCountdown() {
        if (_phase.value != SosPhase.Idle) return
        job = viewModelScope.launch {
            for (s in 10 downTo 1) {
                _phase.value = SosPhase.Countdown(s)
                delay(1_000)
            }
            _phase.value = SosPhase.Sending
            val point = location.current()
            val delivered = sos.send(point)
            _phase.value = SosPhase.Sent(point, delivered)
        }
    }

    fun cancel() {
        job?.cancel()
        _phase.value = SosPhase.Idle
    }
}

@Composable
fun SosScreen(viewModel: SosViewModel = hiltViewModel()) {
    val phase by viewModel.phase.collectAsStateWithLifecycle()
    val context = LocalContext.current
    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp)) {
                Text("Kontak Darurat", style = MaterialTheme.typography.headlineMedium)
                Text("Terancam satwa? Tahan tombol SOS untuk mengirim lokasimu.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
            }
            HorizontalDivider(color = Divider)
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                HoldToSosButton(onTriggered = viewModel::startCountdown, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text(
                    "Lokasi terkirim ke petugas dan kontak daruratmu.\nAda 10 detik untuk membatalkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Regions.DEMO.contacts.forEach { c ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 60.dp).clip(RoundedCornerShape(20.dp)).background(SurfaceMuted)
                            .clickable(enabled = c.phone != null, role = Role.Button) {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${c.phone}")))
                            }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.titleSmall)
                            Text(c.phone ?: "Nomor belum diatur", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                        Box(Modifier.size(40.dp).background(Color(0xFF1B1B1B), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Call, contentDescription = "Telepon ${c.name}", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                OutlinedButton(
                    onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = CircleShape,
                    border = BorderStroke(2.dp, SiagaTheme.status.darurat),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SiagaTheme.status.daruratText),
                ) { Text("PANGGIL DARURAT 112", style = MaterialTheme.typography.labelLarge) }
            }
        }

        when (val p = phase) {
            is SosPhase.Countdown -> CountdownOverlay(p.secondsLeft, onCancel = viewModel::cancel)
            SosPhase.Sending -> CountdownOverlay(0, onCancel = {})
            is SosPhase.Sent -> SentOverlay(p, onClose = viewModel::cancel)
            SosPhase.Idle -> Unit
        }
    }
}

@Composable
private fun HoldToSosButton(onTriggered: () -> Unit, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val red = SiagaTheme.status.darurat
    Box(
        modifier
            .size(210.dp)
            .semantics {
                contentDescription = "SOS. Tahan 3 detik untuk mengirim lokasi."
                onLongClick(label = "Kirim SOS") { onTriggered(); true }
            }
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    val anim = scope.launch {
                        progress.snapTo(0f)
                        progress.animateTo(1f, tween(3_000, easing = LinearEasing))
                        onTriggered()
                    }
                    tryAwaitRelease()
                    if (progress.value < 1f) anim.cancel()
                    scope.launch { progress.snapTo(0f) }
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 8.dp.toPx()
            drawCircle(TintPink, radius = size.minDimension / 2 - stroke / 2, style = Stroke(stroke))
            drawArc(
                color = red, startAngle = -90f, sweepAngle = 360f * progress.value, useCenter = false,
                topLeft = Offset(stroke / 2, stroke / 2), size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Box(Modifier.size(166.dp).background(red, CircleShape), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SOS", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.displaySmall)
                Text(if (progress.value > 0f) "Terus tahan…" else "Tahan 3 detik", color = Color.White, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun CountdownOverlay(seconds: Int, onCancel: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(SiagaTheme.status.darurat).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("SOS AKAN TERKIRIM", color = Color.White, style = MaterialTheme.typography.labelLarge)
        Text(if (seconds > 0) seconds.toString() else "…", color = Color.White, fontSize = 120.sp, fontWeight = FontWeight.ExtraBold)
        Text("Lokasimu akan dikirim ke petugas dan kontak darurat.", color = Color.White, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        Button(
            onClick = onCancel,
            enabled = seconds > 0,
            modifier = Modifier.padding(top = 32.dp).fillMaxWidth().height(72.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = SiagaTheme.status.daruratText),
        ) { Text("BATAL", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold) }
    }
}

@Composable
private fun SentOverlay(p: SosPhase.Sent, onClose: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Color.White).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        StatusIllustration(StatusArt.SOS, Modifier.size(200.dp, 167.dp))
        Text(if (p.delivered) "SOS terkirim" else "SOS tersimpan", style = MaterialTheme.typography.headlineMedium)
        Text(
            (if (p.delivered) "Petugas dan kontak darurat menerima lokasimu: " else "Belum ada sinyal, SOS dikirim ulang otomatis. Lokasimu: ") +
                "${formatCoord(p.point.lat)}, ${formatCoord(p.point.lng)}. Tetap tenang dan jauhi satwa.",
            style = MaterialTheme.typography.bodyMedium,
            color = InkMuted,
            textAlign = TextAlign.Center,
        )
        OutlinedButton(onClick = onClose, shape = CircleShape, modifier = Modifier.height(54.dp)) { Text("Tutup") }
    }
}
