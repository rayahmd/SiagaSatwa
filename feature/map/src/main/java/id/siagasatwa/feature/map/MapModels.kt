package id.siagasatwa.feature.map

import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ResponseTeam
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.core.model.SosEvent
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sqrt

enum class PinKind { REPORT, SOS, TEAM }

/** Titik di peta petugas: laporan (posisi satwa bila ada), SOS warga, atau posisi Tim Lapangan. */
data class MapPin(
    val id: String,
    val kind: PinKind,
    val lat: Double,
    val lng: Double,
    val level: RiskLevel?,
    val label: String,
    val badge: String? = null,
    val uncertaintyM: Double? = null,
    val reporterLat: Double? = null,
    val reporterLng: Double? = null,
)

fun Report.toPin() = MapPin(
    id = id,
    kind = PinKind.REPORT,
    lat = bestLat,
    lng = bestLng,
    level = riskLevel,
    label = title,
    uncertaintyM = uncertaintyM,
    reporterLat = if (animalLat != null) reporterLat else null,
    reporterLng = if (animalLng != null) reporterLng else null,
)

fun SosEvent.toPin() = MapPin(
    id = id, kind = PinKind.SOS, lat = lat, lng = lng, level = RiskLevel.DARURAT,
    label = "SOS ${userName ?: "warga"}", uncertaintyM = accuracyM?.toDouble(),
)

fun ResponseTeam.toPin(): MapPin? {
    val la = lat ?: return null
    val ln = lng ?: return null
    return MapPin(
        id = "team:$id",
        kind = PinKind.TEAM,
        lat = la,
        lng = ln,
        level = null,
        label = label,
        badge = code,
    )
}

/** Proyeksi ekuirektangular lokal (akurat untuk radius beberapa km). Satuan meter, timur & utara positif. */
object LocalProjection {
    private const val M_PER_DEG_LAT = 110_540.0
    private const val M_PER_DEG_LNG_EQ = 111_320.0

    fun eastM(lng: Double, centerLat: Double, centerLng: Double) = (lng - centerLng) * M_PER_DEG_LNG_EQ * cos(Math.toRadians(centerLat))
    fun northM(lat: Double, centerLat: Double) = (lat - centerLat) * M_PER_DEG_LAT

    fun distanceM(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val e = eastM(lng2, lat1, lng1)
        val n = northM(lat2, lat1)
        return sqrt(e * e + n * n)
    }

    /** Azimut 0–360° (0 = utara) dari titik 1 ke titik 2. */
    fun bearingDeg(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val e = eastM(lng2, lat1, lng1)
        val n = northM(lat2, lat1)
        return (Math.toDegrees(atan2(e, n)) + 360.0) % 360.0
    }

    /** Skala bulat untuk batang skala peta. */
    fun niceScale(maxMeters: Double): Int =
        listOf(5, 10, 20, 50, 100, 200, 250, 500, 1000, 2000, 5000).lastOrNull { it <= maxMeters } ?: 5
}
