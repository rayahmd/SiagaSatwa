package id.siagasatwa.core.sensor

import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Matematika orientasi kamera dari rotation matrix (baris-mayor 3x3, perangkat → dunia).
 * Dunia: X = timur, Y = utara, Z = atas. Kamera belakang menghadap sumbu -Z perangkat,
 * jadi arah lensa di koordinat dunia = R · (0, 0, -1) = (-R[2], -R[5], -R[8]).
 * Cara ini setara dengan remapCoordinateSystem(AXIS_X, AXIS_Z) untuk mode portrait,
 * tapi tidak bergantung pada tanda pitch dari getOrientation().
 */
object OrientationMath {

    data class CameraDirection(val azimuthDeg: Double, val elevationDeg: Double)

    fun cameraDirection(r: FloatArray): CameraDirection {
        val east = -r[2].toDouble()
        val north = -r[5].toDouble()
        val up = -r[8].toDouble()
        val norm = sqrt(east * east + north * north + up * up).takeIf { it > 0 } ?: 1.0
        val azimuth = normalizeDeg(Math.toDegrees(atan2(east, north)))
        val elevation = Math.toDegrees(asin((up / norm).coerceIn(-1.0, 1.0)))
        return CameraDirection(azimuth, elevation)
    }

    fun normalizeDeg(deg: Double): Double = ((deg % 360.0) + 360.0) % 360.0

    /** Low-pass filter (α ≈ 0,15) untuk perangkat tanpa sensor rotation vector. */
    fun lowPass(input: FloatArray, previous: FloatArray?, alpha: Float = 0.15f): FloatArray {
        if (previous == null) return input.copyOf()
        return FloatArray(input.size) { i -> previous[i] + alpha * (input[i] - previous[i]) }
    }

    fun magnitude(v: FloatArray): Float = sqrt(v.fold(0f) { acc, x -> acc + x * x })
}
