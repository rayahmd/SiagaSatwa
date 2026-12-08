package id.siagasatwa.feature.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.core.ui.component.riskColor
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.core.ui.theme.Ink
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Peta dekat (layar 14): posisi pelapor, arah & jarak hasil Bidik Satwa, lingkar ketidakpastian.
 * Memakai MapLibre + OpenFreeMap Bright di perangkat sungguhan; fallback skematis di Robolectric/Preview.
 */
@Composable
fun ReportCloseUpMap(
    reporterLat: Double,
    reporterLng: Double,
    animalLat: Double?,
    animalLng: Double?,
    uncertaintyM: Double?,
    gpsAccuracyM: Float?,
    bearingDeg: Double?,
    level: RiskLevel,
    cardinal: String?,
    modifier: Modifier = Modifier,
) {
    if (useRealMapLibre(mapsEnabled = true)) {
        MapLibreCloseUpMap(reporterLat, reporterLng, animalLat, animalLng, uncertaintyM, gpsAccuracyM, bearingDeg, level, cardinal, modifier)
    } else {
        SchematicCloseUpMap(reporterLat, reporterLng, animalLat, animalLng, uncertaintyM, gpsAccuracyM, bearingDeg, level, cardinal, modifier)
    }
}

private const val CU_SRC_GPS = "cu-gps"
private const val CU_SRC_UNC = "cu-unc"
private const val CU_SRC_LINE = "cu-line"
private const val CU_SRC_PINS = "cu-pins"

@Composable
private fun MapLibreCloseUpMap(
    reporterLat: Double,
    reporterLng: Double,
    animalLat: Double?,
    animalLng: Double?,
    uncertaintyM: Double?,
    gpsAccuracyM: Float?,
    bearingDeg: Double?,
    level: RiskLevel,
    cardinal: String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current.density
    val hasAnimal = animalLat != null && animalLng != null
    val aLat = animalLat ?: reporterLat
    val aLng = animalLng ?: reporterLng
    val span = LocalProjection.distanceM(reporterLat, reporterLng, aLat, aLng)

    val sosColor = Color(0xFFC83E2B).toArgb()
    val daruratColor = riskColor(RiskLevel.DARURAT).toArgb()
    val waspadaColor = riskColor(RiskLevel.WASPADA).toArgb()
    val observasiColor = riskColor(RiskLevel.OBSERVASI).toArgb()
    val inkArgb = Ink.toArgb()
    val forestArgb = ForestGreen.toArgb()

    remember { ensureMapLibreInitialized(context); true }
    val mapView = remember {
        SiagaMapLibreView(context, interactive = false).apply { onCreate(null) }
    }
    var mapRef by remember(mapView) { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember(mapView) { mutableStateOf<Style?>(null) }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onStart()
        mapView.onResume()
        mapView.getMapAsync { map ->
            mapRef = map
            map.uiSettings.apply {
                isLogoEnabled = false
                isAttributionEnabled = false
                isCompassEnabled = false
                setAllGesturesEnabled(false)
            }
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng((reporterLat + aLat) / 2, (reporterLng + aLng) / 2), 16.0))
            map.setStyle(Style.Builder().fromUri(OPEN_FREE_MAP_BRIGHT)) { style ->
                registerMapIcons(style, context, sosColor, daruratColor, waspadaColor, observasiColor, inkArgb, forestArgb)
                style.addSource(GeoJsonSource(CU_SRC_GPS))
                style.addSource(GeoJsonSource(CU_SRC_UNC))
                style.addSource(GeoJsonSource(CU_SRC_LINE))
                style.addSource(GeoJsonSource(CU_SRC_PINS))

                style.addLayer(
                    FillLayer("cu-gps-fill", CU_SRC_GPS).withProperties(
                        PropertyFactory.fillColor("#1B1B1B"),
                        PropertyFactory.fillOpacity(0.10f),
                    ),
                )
                style.addLayer(
                    FillLayer("cu-unc-fill", CU_SRC_UNC).withProperties(
                        PropertyFactory.fillColor("#C83E2B"),
                        PropertyFactory.fillOpacity(0.16f),
                    ),
                )
                style.addLayer(
                    LineLayer("cu-unc-line", CU_SRC_UNC).withProperties(
                        PropertyFactory.lineColor("#C83E2B"),
                        PropertyFactory.lineOpacity(0.55f),
                        PropertyFactory.lineWidth(1.5f),
                    ),
                )
                style.addLayer(
                    LineLayer("cu-line-layer", CU_SRC_LINE).withProperties(
                        PropertyFactory.lineColor("#1B1B1B"),
                        PropertyFactory.lineWidth(2.4f),
                        PropertyFactory.lineDasharray(arrayOf(2.5f, 2f)),
                    ),
                )
                style.addLayer(
                    SymbolLayer("cu-pins-layer", CU_SRC_PINS).withProperties(
                        PropertyFactory.iconImage(Expression.get("icon")),
                        PropertyFactory.iconAllowOverlap(true),
                        PropertyFactory.iconIgnorePlacement(true),
                    ),
                )
                styleReady = style
            }
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    LaunchedEffect(styleReady, reporterLat, reporterLng, aLat, aLng, uncertaintyM, gpsAccuracyM, level) {
        val style = styleReady ?: return@LaunchedEffect
        val gpsFeatures = gpsAccuracyM?.let { listOf(circleFeature(reporterLat, reporterLng, it.toDouble())) } ?: emptyList()
        val uncFeatures = if (hasAnimal) listOf(circleFeature(aLat, aLng, uncertaintyM ?: 10.0)) else emptyList()
        val lineFeatures = if (hasAnimal) {
            listOf(Feature.fromGeometry(LineString.fromLngLats(listOf(Point.fromLngLat(reporterLng, reporterLat), Point.fromLngLat(aLng, aLat)))))
        } else emptyList()
        val pinKey = when (level) {
            RiskLevel.DARURAT -> "pin-darurat-sel"
            RiskLevel.WASPADA -> "pin-waspada-sel"
            RiskLevel.OBSERVASI -> "pin-observasi-sel"
        }
        val pinFeatures = buildList {
            if (hasAnimal) {
                add(Feature.fromGeometry(Point.fromLngLat(reporterLng, reporterLat)).apply { addStringProperty("icon", "dot-reporter") })
            }
            add(Feature.fromGeometry(Point.fromLngLat(aLng, aLat)).apply { addStringProperty("icon", pinKey) })
        }
        style.getSourceAs<GeoJsonSource>(CU_SRC_GPS)?.setGeoJson(FeatureCollection.fromFeatures(gpsFeatures))
        style.getSourceAs<GeoJsonSource>(CU_SRC_UNC)?.setGeoJson(FeatureCollection.fromFeatures(uncFeatures))
        style.getSourceAs<GeoJsonSource>(CU_SRC_LINE)?.setGeoJson(FeatureCollection.fromFeatures(lineFeatures))
        style.getSourceAs<GeoJsonSource>(CU_SRC_PINS)?.setGeoJson(FeatureCollection.fromFeatures(pinFeatures))
    }

    LaunchedEffect(mapRef, reporterLat, reporterLng, aLat, aLng) {
        val map = mapRef ?: return@LaunchedEffect
        if (hasAnimal && span > 15.0) {
            val bounds = LatLngBounds.Builder()
                .include(LatLng(reporterLat, reporterLng))
                .include(LatLng(aLat, aLng))
                .build()
            runCatching { map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, (56 * density).roundToInt())) }
        } else {
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(aLat, aLng), 16.5))
        }
    }

    Box(modifier.clipToBounds().background(Color(0xFFF3F1EA))) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        if (hasAnimal) {
            val label = "${bearingDeg?.roundToInt() ?: LocalProjection.bearingDeg(reporterLat, reporterLng, aLat, aLng).roundToInt()}° ${cardinal ?: ""} · ${span.roundToInt()} m".replace("  ", " ")
            Text(
                label,
                color = Color.White,
                fontSize = 11.sp,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .background(Ink, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Text(
            "© OpenFreeMap · OSM",
            fontSize = 9.sp,
            style = MaterialTheme.typography.labelSmall,
            color = Ink,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .background(Color(0xCCFFFFFF), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun SchematicCloseUpMap(
    reporterLat: Double,
    reporterLng: Double,
    animalLat: Double?,
    animalLng: Double?,
    uncertaintyM: Double?,
    gpsAccuracyM: Float?,
    bearingDeg: Double?,
    level: RiskLevel,
    cardinal: String?,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.background(Color(0xFFF1EEDC))) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val hasAnimal = animalLat != null && animalLng != null
        val aLat = animalLat ?: reporterLat
        val aLng = animalLng ?: reporterLng
        val cLat = (reporterLat + aLat) / 2
        val cLng = (reporterLng + aLng) / 2
        val span = LocalProjection.distanceM(reporterLat, reporterLng, aLat, aLng)
        val radiusM = max(max(span * 0.85, (uncertaintyM ?: 0.0) * 1.6), max((gpsAccuracyM ?: 5f).toDouble() * 3, 30.0))
        val ppm = (minOf(wPx, hPx) / 2f - with(density) { 28.dp.toPx() }) / radiusM.toFloat()
        // Pusat sedikit ke kiri agar panah utara & skala di kanan tidak tertutup.
        val cx = wPx * 0.45f
        val cy = hPx * 0.52f
        fun project(lat: Double, lng: Double) = Offset(
            cx + (LocalProjection.eastM(lng, cLat, cLng) * ppm).toFloat(),
            cy - (LocalProjection.northM(lat, cLat) * ppm).toFloat(),
        )
        val rep = project(reporterLat, reporterLng)
        val ani = project(aLat, aLng)
        val scaleM = LocalProjection.niceScale(radiusM * 0.5)
        val color = riskColor(level)

        Canvas(Modifier.fillMaxSize()) {
            // Latar: tepi hutan di atas, kebun (garis-garis) di kiri, jalan di kanan.
            drawRect(Color(0xFFA7D49B), size = size.copy(height = size.height * 0.18f))
            drawRect(Color(0xFFF7E6CF), topLeft = Offset(size.width * 0.04f, size.height * 0.25f), size = size.copy(width = size.width * 0.46f, height = size.height * 0.6f))
            var y = size.height * 0.28f
            while (y < size.height * 0.84f) {
                drawLine(Color(0xFFE8D2AE), Offset(size.width * 0.06f, y), Offset(size.width * 0.48f, y), strokeWidth = 3f)
                y += 14.dp.toPx()
            }
            val road = Path().apply { moveTo(size.width * 0.54f, size.height); lineTo(size.width * 0.6f, size.height * 0.48f); lineTo(size.width, size.height * 0.39f) }
            drawPath(road, Color(0xFFE4DFC8), style = Stroke(15.dp.toPx(), cap = StrokeCap.Round))
            drawPath(road, Color.White, style = Stroke(11.dp.toPx(), cap = StrokeCap.Round))
            // Akurasi GPS pelapor.
            gpsAccuracyM?.let { drawCircle(Color(0x221B1B1B), radius = max(it * ppm, 6.dp.toPx()), center = rep) }
            if (hasAnimal) {
                val r = max((uncertaintyM ?: 10.0).toFloat() * ppm, 16.dp.toPx())
                drawCircle(color.copy(alpha = 0.14f), radius = r, center = ani)
                drawCircle(color.copy(alpha = 0.55f), radius = r, center = ani, style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))))
                drawLine(Ink, rep, ani, strokeWidth = 2.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f)))
            }
            drawCircle(Color.White, radius = 9.dp.toPx(), center = rep)
            drawCircle(Ink, radius = 6.dp.toPx(), center = rep)
            // Batang skala.
            val barW = scaleM * ppm
            val by = size.height - 16.dp.toPx()
            val bx = size.width - 16.dp.toPx() - barW
            drawLine(Ink, Offset(bx, by), Offset(bx + barW, by), strokeWidth = 3f)
            drawLine(Ink, Offset(bx, by - 8f), Offset(bx, by + 8f), strokeWidth = 2f)
            drawLine(Ink, Offset(bx + barW, by - 8f), Offset(bx + barW, by + 8f), strokeWidth = 2f)
            // Panah utara.
            val n = Offset(size.width - 38.dp.toPx(), size.height - 58.dp.toPx())
            drawCircle(Color.White, radius = 15.dp.toPx(), center = n)
            rotate(0f, n) {
                val p = Path().apply {
                    moveTo(n.x, n.y - 10.dp.toPx()); lineTo(n.x + 5.dp.toPx(), n.y + 4.dp.toPx())
                    lineTo(n.x, n.y + 1.dp.toPx()); lineTo(n.x - 5.dp.toPx(), n.y + 4.dp.toPx()); close()
                }
                drawPath(p, ActionPink)
            }
        }
        val pin = 38.dp
        val half = with(density) { (pin / 2).roundToPx() }
        run {
            Box(
                Modifier.offset { IntOffset(ani.x.roundToInt() - half, ani.y.roundToInt() - half) }.size(pin)
                    .background(color, CircleShape).border(3.dp, Color.White, CircleShape)
                    .semantics { contentDescription = if (hasAnimal) "Posisi satwa" else "Posisi pelapor" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Pets, contentDescription = null, tint = if (level == RiskLevel.WASPADA) Ink else Color.White, modifier = Modifier.size(20.dp))
            }
        }
        if (hasAnimal) {
            val mid = Offset((rep.x + ani.x) / 2, (rep.y + ani.y) / 2)
            val label = "${bearingDeg?.roundToInt() ?: LocalProjection.bearingDeg(reporterLat, reporterLng, aLat, aLng).roundToInt()}° ${cardinal ?: ""} · ${span.roundToInt()} m".replace("  ", " ")
            Text(
                label, color = Color.White, fontSize = 10.sp, style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.offset { IntOffset(mid.x.roundToInt() - with(density) { 37.dp.roundToPx() }, mid.y.roundToInt() - with(density) { 10.dp.roundToPx() }) }
                    .background(Ink, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
            )
            Text(
                "Pelapor", color = Ink, fontSize = 10.sp, style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.offset { IntOffset(rep.x.roundToInt() + with(density) { 12.dp.roundToPx() }, rep.y.roundToInt() + with(density) { 6.dp.roundToPx() }) },
            )
        }
        Text("U", fontSize = 9.sp, style = MaterialTheme.typography.labelSmall, color = Ink,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 35.dp, bottom = 76.dp))
        Text(if (scaleM >= 1000) "${scaleM / 1000} km" else "$scaleM m", fontSize = 9.sp, style = MaterialTheme.typography.labelSmall, color = Ink,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 22.dp))
    }
}

