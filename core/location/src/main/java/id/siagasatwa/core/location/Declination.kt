package id.siagasatwa.core.location

import android.hardware.GeomagneticField

/** Koreksi deklinasi magnetik: azimut sejati = azimut magnetik + deklinasi. */
object Declination {
    fun declinationDeg(lat: Double, lng: Double, altitudeM: Double = 0.0, timeMillis: Long = System.currentTimeMillis()): Double =
        GeomagneticField(lat.toFloat(), lng.toFloat(), altitudeM.toFloat(), timeMillis).declination.toDouble()

    fun trueAzimuth(magneticDeg: Double, lat: Double, lng: Double): Double =
        ((magneticDeg + declinationDeg(lat, lng)) % 360.0 + 360.0) % 360.0
}
