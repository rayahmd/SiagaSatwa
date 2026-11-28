package id.siagasatwa.feature.report.camera

import androidx.camera.core.ImageCapture
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.siagasatwa.core.sensor.OrientationReading
import id.siagasatwa.core.sensor.OrientationTracker
import id.siagasatwa.feature.report.flow.ReportFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.compose.foundation.clickable

@HiltViewModel
class CaptureViewModel @Inject constructor(
    tracker: OrientationTracker,
    private val flow: ReportFlow,
) : ViewModel() {
    val reading: StateFlow<OrientationReading?> =
        tracker.readings().stateIn(viewModelScope, SharingStarted.WhileSubscribed(1_000), null)

    /** S4: azimut, pitch, dan roll dicatat saat shutter ditekan. */
    fun onCaptured(path: String) {
        val r = reading.value
        flow.onPhotoCaptured(path, r?.let { Triple(it.azimuthMagneticDeg, it.elevationDeg, it.rollDeg) })
    }
}

@Composable
fun CaptureScreen(onClose: () -> Unit, onCaptured: () -> Unit, viewModel: CaptureViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reading by viewModel.reading.collectAsStateWithLifecycle()
    val imageCapture = remember {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
    }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    CameraPermissionGate {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            CameraPreview(imageCapture, Modifier.fillMaxSize())

            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose, modifier = Modifier.size(48.dp).background(Color(0x8C1B1B1B), CircleShape)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup kamera", tint = Color.White)
                }
            }

            Column(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val shaky = reading?.isShaky == true
                Row(
                    Modifier.background(Color(0x991B1B1B), RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color(0xFFF7B5CB), modifier = Modifier.size(16.dp))
                    Text(
                        text = error ?: if (shaky) "Tahan ponsel agar foto tidak buram" else "Ambil dari jarak aman, keselamatan Anda lebih penting dari foto.",
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Box(
                    Modifier
                        .size(76.dp)
                        .border(4.dp, Color.White, CircleShape)
                        .padding(8.dp)
                        .background(if (busy) Color(0xFFCC3A6B) else Color.White, CircleShape)
                        .semantics { contentDescription = "Ambil foto" }
                        .clickable(enabled = !busy) {
                            busy = true
                            scope.launch {
                                try {
                                    val file = imageCapture.captureCompressed(context)
                                    viewModel.onCaptured(file.absolutePath)
                                    onCaptured()
                                } catch (e: Exception) {
                                    error = "Foto gagal diambil, coba lagi."
                                    busy = false
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (busy) CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}
