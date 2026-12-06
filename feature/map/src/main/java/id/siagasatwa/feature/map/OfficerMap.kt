package id.siagasatwa.feature.map

import android.graphics.RectF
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.siagasatwa.core.model.GeoPoint
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.core.ui.component.riskColor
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

private val MapBg = Color(0xFFF1EEDC)
private val Forest = Color(0xFFA7D49B)
private val Tree = Color(0xFF8CC084)
private val Buffer = Color(0xFFEEF3CF)
private val RiverOuter = Color(0xFF9FC6CF)
private val RiverInner = Color(0xFFB8D8E0)
private val RoadEdge = Color(0xFFE4DFC8)

/**
 * Peta petugas (layar 12, 13). Memakai MapLibre + OpenFreeMap Bright (vector tiles, gratis tanpa
 * API key, mirip Google Maps) di perangkat sungguhan; di uji JVM/Preview memakai peta skematis.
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
    val realMap = useRealMapLibre(mapsEnabled)
    Box(modifier) {
        if (realMap) {
            MapLibreOfficerMap(pins, me, fallbackCenter, selectedId, hotspots, showHotspots, interactive, onSelect)
        } else {
            SchematicOfficerMap(pins, me, fallbackCenter, selectedId, hotspots, showHotspots, interactive, onSelect)
        }
    }
}

private const val SRC_HOTSPOTS = "siaga-hotspots"
private const val SRC_ME_RING = "siaga-me-ring"
private const val SRC_UNCERTAINTY = "siaga-uncertainty"
private const val SRC_LINES = "siaga-lines"
private const val SRC_DOTS = "siaga-dots"
private const val SRC_PINS = "siaga-pins"
private const val LAYER_PINS = "siaga-pins-layer"

@Composable
private fun MapLibreOfficerMap(
    pins: List<MapPin>,
    me: GeoPoint?,
    fallbackCenter: GeoPoint,
    selectedId: String?,
    hotspots: List<GeoPoint>,
    showHotspots: Boolean,
    interactive: Boolean,
    onSelect: (MapPin) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current.density
    val currentPins by rememberUpdatedState(pins)
    val currentOnSelect by rememberUpdatedState(onSelect)

    val sosColor = Color(0xFFC83E2B).toArgb()
    val teamColor = Color(0xFF1D63B8).toArgb()
    val daruratColor = riskColor(RiskLevel.DARURAT).toArgb()
    val waspadaColor = riskColor(RiskLevel.WASPADA).toArgb()
    val observasiColor = riskColor(RiskLevel.OBSERVASI).toArgb()
    val inkColor = Ink.toArgb()
    val forestColor = ForestGreen.toArgb()

    remember { ensureMapLibreInitialized(context); true }
    val mapView = remember(interactive) {
        SiagaMapLibreView(context, interactive).apply { onCreate(null) }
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
                isTiltGesturesEnabled = false
                setAllGesturesEnabled(interactive)
            }
            val initCenter = me ?: currentPins.firstOrNull()?.let { GeoPoint(it.lat, it.lng) } ?: fallbackCenter
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(initCenter.lat, initCenter.lng), if (currentPins.isEmpty() && me == null) 5.0 else 13.5))
            if (interactive) {
                map.addOnMapClickListener { latLng ->
                    val screenPt = map.projection.toScreenLocation(latLng)
                    val hit = 20f * density
                    val rect = RectF(screenPt.x - hit, screenPt.y - hit, screenPt.x + hit, screenPt.y + hit)
                    val features = map.queryRenderedFeatures(rect, LAYER_PINS)
                    val hitId = features.firstOrNull()?.getStringProperty("id")
                    val pin = hitId?.let { id -> currentPins.firstOrNull { it.id == id } }
                    if (pin != null) {
                        currentOnSelect(pin)
                        true
                    } else false
                }
            }
            map.setStyle(Style.Builder().fromUri(OPEN_FREE_MAP_BRIGHT)) { style ->
                registerMapIcons(style, context, sosColor, daruratColor, waspadaColor, observasiColor, inkColor, forestColor)
                style.addSource(GeoJsonSource(SRC_HOTSPOTS))
                style.addSource(GeoJsonSource(SRC_ME_RING))
                style.addSource(GeoJsonSource(SRC_UNCERTAINTY))
                style.addSource(GeoJsonSource(SRC_LINES))
                style.addSource(GeoJsonSource(SRC_DOTS))
                style.addSource(GeoJsonSource(SRC_PINS))

                style.addLayer(
                    FillLayer("siaga-hotspots-layer", SRC_HOTSPOTS).withProperties(
                        PropertyFactory.fillColor("#C83E2B"),
                        PropertyFactory.fillOpacity(0.22f),
                    ),
                )
                style.addLayer(
                    FillLayer("siaga-me-ring-fill", SRC_ME_RING).withProperties(
                        PropertyFactory.fillColor("#1E5631"),
                        PropertyFactory.fillOpacity(0.06f),
                    ),
                )
                style.addLayer(
                    LineLayer("siaga-me-ring-line", SRC_ME_RING).withProperties(
                        PropertyFactory.lineColor("#1E5631"),
                        PropertyFactory.lineOpacity(0.35f),
                        PropertyFactory.lineWidth(1.5f),
                    ),
                )
                style.addLayer(
                    FillLayer("siaga-unc-fill", SRC_UNCERTAINTY).withProperties(
                        PropertyFactory.fillColor("#C83E2B"),
                        PropertyFactory.fillOpacity(0.14f),
                    ),
                )
                style.addLayer(
                    LineLayer("siaga-unc-line", SRC_UNCERTAINTY).withProperties(
                        PropertyFactory.lineColor("#C83E2B"),
                        PropertyFactory.lineOpacity(0.55f),
                        PropertyFactory.lineWidth(1.2f),
                    ),
                )
                style.addLayer(
                    LineLayer("siaga-lines-layer", SRC_LINES).withProperties(
                        PropertyFactory.lineColor("#1B1B1B"),
                        PropertyFactory.lineWidth(2.2f),
                        PropertyFactory.lineDasharray(arrayOf(2.5f, 2f)),
                    ),
                )
                style.addLayer(
                    SymbolLayer("siaga-dots-layer", SRC_DOTS).withProperties(
                        PropertyFactory.iconImage(Expression.get("icon")),
                        PropertyFactory.iconAllowOverlap(true),
                        PropertyFactory.iconIgnorePlacement(true),
                    ),
                )
                style.addLayer(
                    SymbolLayer(LAYER_PINS, SRC_PINS).withProperties(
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

    LaunchedEffect(styleReady, pins, me, selectedId, hotspots, showHotspots) {
        val style = styleReady ?: return@LaunchedEffect
        val hotspotFeatures = if (showHotspots) hotspots.map { circleFeature(it.lat, it.lng, 220.0) } else emptyList()
        val meRingFeatures = me?.let { listOf(circleFeature(it.lat, it.lng, 5_000.0)) } ?: emptyList()
        val uncFeatures = pins.mapNotNull { p -> p.uncertaintyM?.let { circleFeature(p.lat, p.lng, it) } }
        val lineFeatures = pins.mapNotNull { p ->
            if (p.reporterLat != null && p.reporterLng != null && (selectedId == null || selectedId == p.id)) {
                Feature.fromGeometry(LineString.fromLngLats(listOf(Point.fromLngLat(p.reporterLng, p.reporterLat), Point.fromLngLat(p.lng, p.lat))))
            } else null
        }
        val dotFeatures = buildList {
            me?.let {
                add(Feature.fromGeometry(Point.fromLngLat(it.lng, it.lat)).apply { addStringProperty("icon", "dot-me") })
            }
            pins.forEach { p ->
                if (p.reporterLat != null && p.reporterLng != null && (selectedId == null || selectedId == p.id)) {
                    add(Feature.fromGeometry(Point.fromLngLat(p.reporterLng, p.reporterLat)).apply { addStringProperty("icon", "dot-reporter") })
                }
            }
        }
        val pinFeatures = pins.map { p ->
            val sel = p.id == selectedId
            val iconKey = when {
                p.kind == PinKind.TEAM -> {
                    val code = p.badge?.take(3)?.uppercase().orEmpty().ifBlank { "TM" }
                    val key = if (sel) "pin-team-$code-sel" else "pin-team-$code"
                    if (style.getImage(key) == null) {
                        style.addImage(key, createPinBitmap(context, teamColor, code, android.graphics.Color.WHITE, sel))
                    }
                    key
                }
                p.kind == PinKind.SOS -> if (sel) "pin-sos-sel" else "pin-sos"
                p.level == RiskLevel.DARURAT -> if (sel) "pin-darurat-sel" else "pin-darurat"
                p.level == RiskLevel.WASPADA -> if (sel) "pin-waspada-sel" else "pin-waspada"
                else -> if (sel) "pin-observasi-sel" else "pin-observasi"
            }
            Feature.fromGeometry(Point.fromLngLat(p.lng, p.lat)).apply {
                addStringProperty("id", p.id)
                addStringProperty("icon", iconKey)
            }
        }
        style.getSourceAs<GeoJsonSource>(SRC_HOTSPOTS)?.setGeoJson(FeatureCollection.fromFeatures(hotspotFeatures))
        style.getSourceAs<GeoJsonSource>(SRC_ME_RING)?.setGeoJson(FeatureCollection.fromFeatures(meRingFeatures))
        style.getSourceAs<GeoJsonSource>(SRC_UNCERTAINTY)?.setGeoJson(FeatureCollection.fromFeatures(uncFeatures))
        style.getSourceAs<GeoJsonSource>(SRC_LINES)?.setGeoJson(FeatureCollection.fromFeatures(lineFeatures))
        style.getSourceAs<GeoJsonSource>(SRC_DOTS)?.setGeoJson(FeatureCollection.fromFeatures(dotFeatures))
        style.getSourceAs<GeoJsonSource>(SRC_PINS)?.setGeoJson(FeatureCollection.fromFeatures(pinFeatures))
    }

    var lastFrameKey by remember { mutableStateOf("") }
    val frameKey = remember(pins.map { it.id }, me?.lat, me?.lng) {
        "${pins.joinToString(",") { it.id }}|${me?.lat}|${me?.lng}"
    }

    LaunchedEffect(mapRef, selectedId, pins.size) {
        val map = mapRef ?: return@LaunchedEffect
        val target = selectedId?.let { id -> pins.firstOrNull { it.id == id } } ?: return@LaunchedEffect
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(target.lat, target.lng), 15.5), 400)
    }

    LaunchedEffect(mapRef, frameKey) {
        val map = mapRef ?: return@LaunchedEffect
        if (selectedId != null || frameKey == lastFrameKey) return@LaunchedEffect
        lastFrameKey = frameKey
        val points = pins.map { LatLng(it.lat, it.lng) } + listOfNotNull(me?.let { LatLng(it.lat, it.lng) })
        when {
            points.size >= 2 -> {
                val distinct = points.distinctBy { "${"%.5f".format(it.latitude)},${"%.5f".format(it.longitude)}" }
                if (distinct.size >= 2) {
                    val bounds = LatLngBounds.Builder().apply { distinct.forEach { include(it) } }.build()
                    val pad = (64 * density).roundToInt()
                    runCatching { map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, pad)) }
                } else {
                    map.moveCamera(CameraUpdateFactory.newLatLngZoom(distinct.first(), 14.5))
                }
            }
            points.size == 1 -> map.moveCamera(CameraUpdateFactory.newLatLngZoom(points.first(), 14.5))
            else -> map.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(fallbackCenter.lat, fallbackCenter.lng), 5.0))
        }
    }

    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(0.dp))) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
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
            val color = when (p.kind) {
                PinKind.SOS -> Color(0xFFC83E2B)
                PinKind.TEAM -> Color(0xFF1D63B8)
                PinKind.REPORT -> riskColor(p.level ?: RiskLevel.OBSERVASI)
            }
            val descPrefix = when (p.kind) {
                PinKind.SOS -> "SOS"
                PinKind.TEAM -> "Tim"
                PinKind.REPORT -> p.level?.label ?: "Laporan"
            }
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
                        .semantics { contentDescription = "$descPrefix: ${p.label}" },
                    contentAlignment = Alignment.Center,
                ) {
                    when (p.kind) {
                        PinKind.SOS -> Text("SOS", color = Color.White, fontSize = 9.sp, style = MaterialTheme.typography.labelSmall)
                        PinKind.TEAM -> Text(p.badge ?: "TM", color = Color.White, fontSize = 10.sp, style = MaterialTheme.typography.labelSmall)
                        PinKind.REPORT -> Icon(Icons.Rounded.Pets, contentDescription = null, tint = if (p.level == RiskLevel.WASPADA) Ink else Color.White, modifier = Modifier.size(17.dp))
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
