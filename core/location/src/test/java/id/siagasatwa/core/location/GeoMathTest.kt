package id.siagasatwa.core.location

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GeoMathTest {

    @Test
    fun distanceFromDepressionMatchesFormula() {
        // h = 1,5 m, α ≈ 2,26° → ±38 m
        val d = GeoMath.distanceFromDepression(1.5, 2.26)!!
        assertEquals(38.0, d, 0.5)
    }

    @Test
    fun tooFlatAngleReturnsNull() {
        assertNull(GeoMath.distanceFromDepression(1.5, 0.3))
    }

    @Test
    fun projectionRoundTripsWithHaversine() {
        val (lat, lng) = GeoMath.project(-5.0284, 105.7741, 47.0, 38.0)
        assertEquals(38.0, GeoMath.haversineM(-5.0284, 105.7741, lat, lng), 0.1)
        assertEquals(-5.02817, lat, 0.00002)
    }

    @Test
    fun cardinalNamesInIndonesian() {
        assertEquals("Timur Laut", GeoMath.cardinal(47.0))
        assertEquals("Utara", GeoMath.cardinal(355.0))
        assertEquals("BD", GeoMath.cardinalShort(225.0))
    }
}
