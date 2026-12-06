package id.siagasatwa.feature.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalInspectionMode
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.geojson.Feature
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Style vector OpenFreeMap Bright: bersih & modern mirip Google Maps, 100% gratis tanpa API key. */
internal const val OPEN_FREE_MAP_BRIGHT = "https://tiles.openfreemap.org/styles/bright"

/** MapLibre aktif di HP & emulator sungguhan; fallback skematis di Robolectric & Compose Preview. */
@Composable
internal fun useRealMapLibre(mapsEnabled: Boolean): Boolean {
    if (!mapsEnabled || LocalInspectionMode.current) return false
    return !Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
}

internal fun ensureMapLibreInitialized(context: Context) {
    MapLibre.getInstance(context.applicationContext)
}

/** MapView MapLibre berbasis TextureView agar terpotong rapi di sudut melengkung & LazyColumn. */
internal class SiagaMapLibreView(
    context: Context,
    private val interactive: Boolean,
) : MapView(
    context,
    MapLibreMapOptions.createFromAttributes(context, null).apply {
        textureMode(true)
    },
) {
    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean =
        if (interactive) super.dispatchTouchEvent(ev) else false
}

internal fun createPinBitmap(
    context: Context,
    fillColor: Int,
    text: String,
    textColor: Int,
    selected: Boolean,
): Bitmap {
    val d = context.resources.displayMetrics.density
    val outerDp = if (selected) 46f else 34f
    val circleDp = 32f
    val sizePx = (outerDp * d).roundToInt()
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)

    if (selected) {
        p.color = (fillColor and 0x00FFFFFF) or 0x44000000
        p.style = Paint.Style.FILL
        c.drawCircle(cx, cy, (outerDp / 2f) * d, p)
    }

    val radius = (circleDp / 2f) * d
    p.color = fillColor
    p.style = Paint.Style.FILL
    c.drawCircle(cx, cy, radius, p)

    p.color = android.graphics.Color.WHITE
    p.style = Paint.Style.STROKE
    p.strokeWidth = 2.8f * d
    c.drawCircle(cx, cy, radius - 1.4f * d, p)

    p.style = Paint.Style.FILL
    p.color = textColor
    p.textAlign = Paint.Align.CENTER
    p.typeface = Typeface.DEFAULT_BOLD
    p.textSize = (if (text.length > 2) 9.5f else 12f) * d
    val fm = p.fontMetrics
    c.drawText(text, cx, cy - (fm.ascent + fm.descent) / 2f, p)

    return bmp
}

internal fun createDotBitmap(
    context: Context,
    fillColor: Int,
    diameterDp: Float = 18f,
): Bitmap {
    val d = context.resources.displayMetrics.density
    val sizePx = (diameterDp * d).roundToInt()
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.color = fillColor
    p.style = Paint.Style.FILL
    c.drawCircle(cx, cy, cx - d, p)
    p.color = android.graphics.Color.WHITE
    p.style = Paint.Style.STROKE
    p.strokeWidth = 2.5f * d
    c.drawCircle(cx, cy, cx - 1.5f * d, p)
    return bmp
}

/** Buat poligon GeoJSON berbentuk lingkaran dengan radius dalam meter. */
internal fun circleFeature(lat: Double, lng: Double, radiusM: Double, steps: Int = 36): Feature {
    val r = radiusM.coerceAtLeast(4.0)
    val latRad = Math.toRadians(lat)
    val dLat = r / 110_540.0
    val dLng = r / (111_320.0 * cos(latRad).coerceAtLeast(0.01))
    val ring = ArrayList<Point>(steps + 1)
    for (i in 0..steps) {
        val angle = 2.0 * Math.PI * i / steps
        ring.add(Point.fromLngLat(lng + dLng * cos(angle), lat + dLat * sin(angle)))
    }
    return Feature.fromGeometry(Polygon.fromLngLats(listOf(ring)))
}

internal fun registerMapIcons(
    style: Style,
    context: Context,
    sosColor: Int,
    daruratColor: Int,
    waspadaColor: Int,
    observasiColor: Int,
    inkColor: Int,
    forestColor: Int,
) {
    style.addImage("pin-sos", createPinBitmap(context, sosColor, "SOS", android.graphics.Color.WHITE, false))
    style.addImage("pin-sos-sel", createPinBitmap(context, sosColor, "SOS", android.graphics.Color.WHITE, true))
    style.addImage("pin-darurat", createPinBitmap(context, daruratColor, "!", android.graphics.Color.WHITE, false))
    style.addImage("pin-darurat-sel", createPinBitmap(context, daruratColor, "!", android.graphics.Color.WHITE, true))
    style.addImage("pin-waspada", createPinBitmap(context, waspadaColor, "W", inkColor, false))
    style.addImage("pin-waspada-sel", createPinBitmap(context, waspadaColor, "W", inkColor, true))
    style.addImage("pin-observasi", createPinBitmap(context, observasiColor, "O", android.graphics.Color.WHITE, false))
    style.addImage("pin-observasi-sel", createPinBitmap(context, observasiColor, "O", android.graphics.Color.WHITE, true))
    style.addImage("dot-me", createDotBitmap(context, forestColor, 18f))
    style.addImage("dot-reporter", createDotBitmap(context, inkColor, 14f))
}
