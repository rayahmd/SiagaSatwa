package id.siagasatwa.core.sensor

import org.junit.Assert.assertEquals
import org.junit.Test

class OrientationMathTest {

    // Ponsel tegak (portrait), layar menghadap pengguna, kamera menghadap utara:
    // sumbu Y perangkat = atas dunia, sumbu Z perangkat = selatan.
    private val uprightFacingNorth = floatArrayOf(
        1f, 0f, 0f,
        0f, 0f, -1f,
        0f, 1f, 0f,
    )

    @Test
    fun cameraFacingNorthIsZeroDegrees() {
        val dir = OrientationMath.cameraDirection(uprightFacingNorth)
        assertEquals(0.0, dir.azimuthDeg, 0.01)
        assertEquals(0.0, dir.elevationDeg, 0.01)
    }

    @Test
    fun phoneFlatScreenUpPointsCameraDown() {
        val flat = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        assertEquals(-90.0, OrientationMath.cameraDirection(flat).elevationDeg, 0.01)
    }

    @Test
    fun normalizeWrapsNegativeAngles() {
        assertEquals(350.0, OrientationMath.normalizeDeg(-10.0), 1e-9)
        assertEquals(10.0, OrientationMath.normalizeDeg(370.0), 1e-9)
    }
}
