package id.siagasatwa.feature.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.core.ui.component.riskColor
import kotlin.math.cos

private const val RADIUS_M = 5_000.0

private fun Report.position() = LatLng(animalLat ?: reporterLat, animalLng ?: reporterLng)

/**
 * Peta laporan sekitar — KHUSUS PETUGAS. Koordinat presisi hanya tampil di sini.
 * Tanpa MAPS_API_KEY di local.properties, ditampilkan peta skematis agar demo tetap jalan.
 */
@Composable
fun NearbyReportsMap(
    reports: List<Report>,
    centerLat: Double,
    centerLng: Double,
    mapsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier.clip(RoundedCornerShape(18.dp))) {
        if (mapsEnabled) {
            val center = LatLng(centerLat, centerLng)
            val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(center, 14f) }
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = camera,
                uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false),
            ) {
                Circle(center = center, radius = RADIUS_M, strokeColor = Color(0x551E5631), fillColor = Color(0x0F1E5631), strokeWidth = 3f)
                reports.forEach { r ->
                    val pos = r.position()
                    Marker(
                        state = rememberMarkerState(key = r.id, position = pos),
                        title = r.title,
                        snippet = "${r.riskLevel.label} · ${r.displayCode}",
                        icon = BitmapDescriptorFactory.defaultMarker(
                            when (r.riskLevel) {
                                RiskLevel.DARURAT -> BitmapDescriptorFactory.HUE_RED
                                RiskLevel.WASPADA -> BitmapDescriptorFactory.HUE_ORANGE
                                RiskLevel.OBSERVASI -> BitmapDescriptorFactory.HUE_GREEN
                            },
                        ),
                    )
                    r.uncertaintyM?.let { Circle(center = pos, radius = it, strokeColor = Color(0x66CC3A6B), fillColor = Color(0x22CC3A6B), strokeWidth = 2f) }
                }
            }
        } else {
            SchematicMap(reports, centerLat, centerLng)
        }
    }
}

@Composable
private fun SchematicMap(reports: List<Report>, centerLat: Double, centerLng: Double) {
    val colors = reports.map { riskColor(it.riskLevel) }
    Box(Modifier.fillMaxSize().background(Color(0xFFF1EEDC))) {
        Canvas(Modifier.matchParentSize()) {
            // Proyeksi ekuirektangular sederhana: 2,5 km = setengah sisi terpendek; lingkaran putus = 1 km.
            val pxPerM = (size.minDimension / 2f) / 2_500f
            val c = Offset(size.width / 2, size.height / 2)
            drawRect(Color(0xFFA7D49B), size = size.copy(height = size.height * 0.35f))
            drawCircle(Color(0x551E5631), radius = 1_000f * pxPerM, center = c,
                style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 14f))))
            drawCircle(Color(0xFF1E5631), radius = 5.dp.toPx(), center = c)
            reports.forEachIndexed { i, r ->
                val p = r.position()
                val dx = ((p.longitude - centerLng) * 111_320.0 * cos(Math.toRadians(centerLat))).toFloat()
                val dy = ((p.latitude - centerLat) * 110_540.0).toFloat()
                val o = Offset(c.x + dx * pxPerM, c.y - dy * pxPerM)
                drawCircle(Color.White, radius = 12.dp.toPx(), center = o)
                drawCircle(colors[i], radius = 9.dp.toPx(), center = o)
            }
        }
        Text(
            "Peta skematis · tambahkan MAPS_API_KEY untuk Google Maps",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF4D4D48),
            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp).background(Color(0xCCFFFFFF), RoundedCornerShape(8.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
