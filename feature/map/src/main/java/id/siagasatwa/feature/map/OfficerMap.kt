package id.siagasatwa.feature.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import id.siagasatwa.core.model.GeoPoint
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.core.ui.component.riskColor
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.core.ui.theme.Ink
import kotlin.math.max
import kotlin.math.roundToInt

private val MapBg = Color(0xFFF1EEDC)
private val Forest = Color(0xFFA7D49B)
private val Tree = Color(0xFF8CC084)
private val Buffer = Color(0xFFEEF3CF)
private val RiverOuter = Color(0xFF9FC6CF)
private val RiverInner = Color(0xFFB8D8E0)
private val RoadEdge = Color(0xFFE4DFC8)

/**
 * Peta petugas (layar 12, 13). Dengan MAPS_API_KEY memakai Google Maps; tanpa itu memakai peta
 * skematis yang tetap memproyeksikan koordinat asli (jarak & arah antar titik benar).
 */
@Composable
fun OfficerMap(
    pins: List<MapPin>,
    me: GeoPoint?,
    fallbackCenter: GeoPoint,
    mapsEnabled: Boolean,
    modifier: Modifier = Modifier,
    selectedId: String? = null,
    hotspots: List<GeoPoint> = emptyList(),
    showHotspots: Boolean = false,
    interactive: Boolean = true,
    onSelect: (MapPin) -> Unit = {},
) {
    Box(modifier) {
        if (mapsEnabled) {
            GoogleOfficerMap(pins, me, fallbackCenter, selectedId, hotspots, showHotspots, interactive, onSelect)
        } else {
            SchematicOfficerMap(pins, me, fallbackCenter, selectedId, hotspots, showHotspots, interactive, onSelect)
        }
    }
}

@Composable
private fun GoogleOfficerMap(
    pins: List<MapPin>, me: GeoPoint?, fallbackCenter: GeoPoint, selectedId: String?,
    hotspots: List<GeoPoint>, showHotspots: Boolean, interactive: Boolean, onSelect: (MapPin) -> Unit,
) {
    val center = me ?: fallbackCenter
    val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(LatLng(center.lat, center.lng), 14f) }
    LaunchedEffect(pins.map { it.id }) {
        val points = pins.map { LatLng(it.lat, it.lng) } + listOfNotNull(me?.let { LatLng(it.lat, it.lng) })
        if (points.size >= 2) {
            val bounds = LatLngBounds.builder().apply { points.forEach { include(it) } }.build()
            runCatching { camera.move(CameraUpdateFactory.newLatLngBounds(bounds, 120)) }
        }
    }
    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = camera,
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false, mapToolbarEnabled = false,
            scrollGesturesEnabled = interactive, zoomGesturesEnabled = interactive,
            rotationGesturesEnabled = interactive, tiltGesturesEnabled = false,
        ),
    ) {
        me?.let {
            Marker(
                state = rememberMarkerState(key = "me", position = LatLng(it.lat, it.lng)),
                title = "Anda",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
            )
            Circle(center = LatLng(it.lat, it.lng), radius = 5_000.0, strokeColor = Color(0x551E5631), fillColor = Color(0x0A1E5631), strokeWidth = 3f)
        }
        if (showHotspots) {
            hotspots.forEach { h -> Circle(center = LatLng(h.lat, h.lng), radius = 220.0, strokeColor = Color.Transparent, fillColor = Color(0x33C83E2B)) }
        }
        pins.forEach { p ->
            val pos = LatLng(p.lat, p.lng)
            Marker(
                state = rememberMarkerState(key = p.id, position = pos),
                title = p.label,
                snippet = p.level?.label,
                icon = BitmapDescriptorFactory.defaultMarker(
                    when {
                        p.kind == PinKind.SOS -> BitmapDescriptorFactory.HUE_VIOLET
                        p.level == RiskLevel.DARURAT -> BitmapDescriptorFactory.HUE_RED
                        p.level == RiskLevel.WASPADA -> BitmapDescriptorFactory.HUE_ORANGE
                        else -> BitmapDescriptorFactory.HUE_GREEN
                    },
                ),
                onClick = { onSelect(p); false },
            )
            p.uncertaintyM?.let { Circle(center = pos, radius = it, strokeColor = Color(0x80C83E2B), fillColor = Color(0x24C83E2B), strokeWidth = 2f) }
            if (p.reporterLat != null && p.reporterLng != null && (selectedId == null || selectedId == p.id)) {
                Polyline(points = listOf(LatLng(p.reporterLat, p.reporterLng), pos), color = Ink, width = 4f)
            }
        }
    }
}

@Composable
private fun SchematicOfficerMap(
    pins: List<MapPin>, me: GeoPoint?, fallbackCenter: GeoPoint, selectedId: String?,
    hotspots: List<GeoPoint>, showHotspots: Boolean, interactive: Boolean, onSelect: (MapPin) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().clip(RoundedCornerShape(0.dp)).background(MapBg)) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val centerLat: Double
        val centerLng: Double
        val points = pins.map { it.lat to it.lng } + listOfNotNull(me?.let { it.lat to it.lng })
        if (points.isEmpty()) {
            centerLat = fallbackCenter.lat; centerLng = fallbackCenter.lng
        } else {
            centerLat = (points.minOf { it.first } + points.maxOf { it.first }) / 2
            centerLng = (points.minOf { it.second } + points.maxOf { it.second }) / 2
        }
        // Skala: semua titik muat dengan margin; minimal 300 m, maksimal 5 km dari pusat.
        val reach = points.maxOfOrNull { LocalProjection.distanceM(centerLat, centerLng, it.first, it.second) } ?: 0.0
        val radiusM = (reach * 1.35).coerceIn(300.0, 5_000.0)
        val ppm = (minOf(wPx, hPx) / 2f) / radiusM.toFloat()
        val cx = wPx / 2f
        val cy = hPx / 2f
        fun project(lat: Double, lng: Double) = Offset(
            cx + (LocalProjection.eastM(lng, centerLat, centerLng) * ppm).toFloat(),
            cy - (LocalProjection.northM(lat, centerLat) * ppm).toFloat(),
        )
        val ringM = LocalProjection.niceScale(radiusM * 0.7)

        Canvas(Modifier.fillMaxSize()) {
            drawScenery()
            // Lingkar skala di sekitar posisi petugas (atau pusat).
            val ringCenter = me?.let { project(it.lat, it.lng) } ?: Offset(cx, cy)
            drawCircle(ForestGreen.copy(alpha = 0.28f), radius = ringM * ppm, center = ringCenter,
                style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 16f))))
            if (showHotspots) {
                hotspots.forEach { h ->
                    val o = project(h.lat, h.lng)
                    val r = max(220f * ppm, 22.dp.toPx())
                    drawCircle(Brush.radialGradient(listOf(Color(0x66C83E2B), Color(0x00C83E2B)), center = o, radius = r), radius = r, center = o)
                }
            }
            pins.forEach { p ->
                val o = project(p.lat, p.lng)
                p.uncertaintyM?.let { u ->
                    val r = max(u.toFloat() * ppm, 14.dp.toPx())
                    drawCircle(Color(0x24C83E2B), radius = r, center = o)
                    drawCircle(Color(0x80C83E2B), radius = r, center = o, style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))))
                }
                if (p.reporterLat != null && p.reporterLng != null && (selectedId == null || p.id == selectedId)) {
                    val rep = project(p.reporterLat, p.reporterLng)
                    drawLine(Ink, rep, o, strokeWidth = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
                    drawCircle(Color.White, radius = 7.dp.toPx(), center = rep)
                    drawCircle(Ink, radius = 5.dp.toPx(), center = rep)
                }
            }
        }
        Text(
            "${if (ringM >= 1000) "${ringM / 1000} km" else "$ringM m"} dari ${if (me != null) "Anda" else "pusat"}",
            style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = ForestGreen,
            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
        )
        val pinSize = 34.dp
        val half = with(density) { (pinSize / 2).roundToPx() }
        me?.let {
            val o = project(it.lat, it.lng)
            Box(Modifier.offset { IntOffset(o.x.roundToInt() - with(density) { 9.dp.roundToPx() }, o.y.roundToInt() - with(density) { 9.dp.roundToPx() }) }
                .size(18.dp).background(ForestGreen, CircleShape).border(3.dp, Color.White, CircleShape)
                .semantics { contentDescription = "Posisi Anda" })
            Text(
                "Anda", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = Ink,
                modifier = Modifier.offset { IntOffset(o.x.roundToInt() - with(density) { 48.dp.roundToPx() }, o.y.roundToInt() - with(density) { 10.dp.roundToPx() }) }
                    .background(Color.White, RoundedCornerShape(10.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        pins.forEach { p ->
            val o = project(p.lat, p.lng)
            val selected = p.id == selectedId
            val color = if (p.kind == PinKind.SOS) Color(0xFFC83E2B) else riskColor(p.level ?: RiskLevel.OBSERVASI)
            Box(
                Modifier.offset { IntOffset(o.x.roundToInt() - half, o.y.roundToInt() - half) }.size(pinSize),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Box(Modifier.size(48.dp).background(color.copy(alpha = 0.25f), CircleShape))
                Box(
                    Modifier.size(pinSize).background(color, CircleShape).border(3.dp, Color.White, CircleShape)
                        .then(
                            if (interactive) Modifier.clickable(role = Role.Button, onClickLabel = "Lihat ${p.label}") { onSelect(p) } else Modifier,
                        )
                        .semantics { contentDescription = "${if (p.kind == PinKind.SOS) "SOS" else p.level?.label}: ${p.label}" },
                    contentAlignment = Alignment.Center,
                ) {
                    if (p.kind == PinKind.SOS) {
                        Text("SOS", color = Color.White, fontSize = 9.sp, style = MaterialTheme.typography.labelSmall)
                    } else {
                        Icon(Icons.Rounded.Pets, contentDescription = null, tint = if (p.level == RiskLevel.WASPADA) Ink else Color.White, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }
}

/** Latar dekoratif: hutan taman nasional di utara, zona penyangga, sungai, jalan desa. */
private fun DrawScope.drawScenery() {
    val w = size.width
    val h = size.height
    val edge = Path().apply {
        moveTo(0f, h * 0.27f)
        cubicTo(w * 0.25f, h * 0.22f, w * 0.45f, h * 0.30f, w * 0.65f, h * 0.22f)
        cubicTo(w * 0.80f, h * 0.17f, w * 0.90f, h * 0.22f, w, h * 0.19f)
    }
    val forest = Path().apply {
        addPath(edge)
        lineTo(w, 0f); lineTo(0f, 0f); close()
    }
    val buffer = Path().apply {
        addPath(edge)
        lineTo(w, h * 0.26f)
        cubicTo(w * 0.80f, h * 0.29f, w * 0.65f, h * 0.29f, w * 0.65f, h * 0.29f)
        cubicTo(w * 0.45f, h * 0.36f, w * 0.25f, h * 0.29f, 0f, h * 0.33f)
        close()
    }
    drawPath(buffer, Buffer)
    drawPath(forest, Forest)
    listOf(0.08f to 0.05f, 0.2f to 0.12f, 0.36f to 0.07f, 0.52f to 0.13f, 0.67f to 0.07f, 0.83f to 0.14f, 0.93f to 0.05f, 0.44f to 0.18f)
        .forEach { (x, y) -> drawCircle(Tree, radius = w * 0.05f, center = Offset(w * x, h * y)) }
    drawPath(edge, ForestGreen, style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 14f))))
    val river = Path().apply {
        moveTo(0f, h * 0.55f)
        cubicTo(w * 0.2f, h * 0.50f, w * 0.38f, h * 0.60f, w * 0.6f, h * 0.56f)
        cubicTo(w * 0.78f, h * 0.53f, w * 0.88f, h * 0.57f, w, h * 0.55f)
    }
    drawPath(river, RiverOuter, style = Stroke(18.dp.toPx()))
    drawPath(river, RiverInner, style = Stroke(12.dp.toPx()))
    val road = Path().apply {
        moveTo(w * 0.15f, h); lineTo(w * 0.46f, h * 0.61f); lineTo(w, h * 0.72f)
        moveTo(w * 0.46f, h * 0.61f); lineTo(w * 0.54f, h * 0.40f)
    }
    drawPath(road, RoadEdge, style = Stroke(13.dp.toPx(), cap = StrokeCap.Round))
    drawPath(road, Color.White, style = Stroke(9.dp.toPx(), cap = StrokeCap.Round))
}
