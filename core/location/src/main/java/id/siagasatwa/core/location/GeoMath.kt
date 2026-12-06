package id.siagasatwa.core.location

import java.util.Locale
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Rumus PRD Bagian 8: estimasi jarak (S2) dan proyeksi koordinat satwa (S3). */
object GeoMath {
    const val EARTH_RADIUS_M = 6_371_000.0
    const val DEFAULT_EYE_HEIGHT_M = 1.5

    /**
     * d = h / tan(α). Hanya andal di tanah datar dan < 50 m.
     * Mengembalikan null bila sudut terlalu landai (satwa terlalu jauh) atau tidak masuk akal.
     */
    fun distanceFromDepression(eyeHeightM: Double, depressionDeg: Double): Double? {
        if (depressionDeg < 1.0 || depressionDeg > 80.0) return null
        return eyeHeightM / tan(Math.toRadians(depressionDeg))
    }

    /** Ketidakpastian jarak akibat galat sudut: Δd ≈ h / sin²(α) · Δα. */
    fun distanceUncertainty(eyeHeightM: Double, depressionDeg: Double, angleErrorDeg: Double = 1.0): Double {
        val a = Math.toRadians(depressionDeg)
        val s = sin(a)
        return eyeHeightM / (s * s) * Math.toRadians(angleErrorDeg)
    }

    /** φ₂ = asin(sin φ₁ cos δ + cos φ₁ sin δ cos β); λ₂ = λ₁ + atan2(sin β sin δ cos φ₁, cos δ − sin φ₁ sin φ₂). */
    fun project(lat: Double, lng: Double, bearingDeg: Double, distanceM: Double): Pair<Double, Double> {
        val phi1 = Math.toRadians(lat)
        val lambda1 = Math.toRadians(lng)
        val beta = Math.toRadians(bearingDeg)
        val delta = distanceM / EARTH_RADIUS_M
        val phi2 = asin(sin(phi1) * cos(delta) + cos(phi1) * sin(delta) * cos(beta))
        val lambda2 = lambda1 + atan2(sin(beta) * sin(delta) * cos(phi1), cos(delta) - sin(phi1) * sin(phi2))
        return Math.toDegrees(phi2) to ((Math.toDegrees(lambda2) + 540.0) % 360.0 - 180.0)
    }

    fun haversineM(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2) * sin(dLng / 2)
        return 2 * EARTH_RADIUS_M * atan2(sqrt(a), sqrt(1 - a))
    }

    /**
     * Estimasi waktu tiba (ETA) dalam menit dari jarak garis lurus [distanceM].
     * Memakai faktor jalur darat 1,3x, kecepatan rata-rata 30 km/jam, dan waktu persiapan 3 menit.
     */
    fun estimateEtaMinutes(
        distanceM: Double,
        speedKmh: Double = 30.0,
        roadFactor: Double = 1.3,
        prepMinutes: Int = 3,
    ): Int {
        val roadKm = (distanceM.coerceAtLeast(0.0) / 1000.0) * roadFactor
        val travelMinutes = (roadKm / speedKmh) * 60.0
        return (travelMinutes + prepMinutes).roundToInt().coerceIn(2, 240)
    }

    /** Format jarak ringkas untuk tampilan (mis. "450 m" atau "3,4 km"). */
    fun formatDistance(distanceM: Double): String =
        if (distanceM >= 1000.0) "${"%.1f".format(Locale("id", "ID"), distanceM / 1000.0)} km"
        else "${distanceM.roundToInt()} m"

    private val cardinals = listOf("Utara", "Timur Laut", "Timur", "Tenggara", "Selatan", "Barat Daya", "Barat", "Barat Laut")
    private val cardinalsShort = listOf("U", "TL", "T", "TG", "S", "BD", "B", "BL")

    private fun sector(bearingDeg: Double): Int = ((((bearingDeg % 360) + 360) % 360 + 22.5) / 45.0).toInt() % 8

    fun cardinal(bearingDeg: Double): String = cardinals[sector(bearingDeg)]
    fun cardinalShort(bearingDeg: Double): String = cardinalsShort[sector(bearingDeg)]
}
