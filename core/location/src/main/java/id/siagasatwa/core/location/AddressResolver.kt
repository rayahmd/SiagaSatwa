package id.siagasatwa.core.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Reverse-geocoding gratis memakai Geocoder bawaan Android (tanpa API key).
 * Mengubah koordinat GPS menjadi alamat jalan/desa/kecamatan/kota; mengembalikan null bila offline.
 */
@Singleton
class AddressResolver @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val cache = ConcurrentHashMap<String, String>()

    suspend fun resolve(lat: Double, lng: Double): String? {
        val key = "${"%.4f".format(Locale.US, lat)},${"%.4f".format(Locale.US, lng)}"
        cache[key]?.let { return it }
        if (!Geocoder.isPresent()) return null
        val address = withTimeoutOrNull(3_500L) {
            withContext(Dispatchers.IO) {
                runCatching { fetchAddress(lat, lng) }.getOrNull()
            }
        } ?: return null
        val formatted = formatAddress(address) ?: return null
        cache[key] = formatted
        return formatted
    }

    private suspend fun fetchAddress(lat: Double, lng: Double): Address? {
        val geocoder = Geocoder(context, Locale("id", "ID"))
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(lat, lng, 1) { list ->
                    if (cont.isActive) cont.resume(list.firstOrNull())
                }
            }
        } else {
            @Suppress("DEPRECATION")
            geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
        }
    }

    private fun formatAddress(a: Address): String? {
        val street = listOfNotNull(
            a.thoroughfare?.takeIf { it.isNotBlank() },
            a.subThoroughfare?.takeIf { it.isNotBlank() && !it.equals(a.thoroughfare, ignoreCase = true) },
        ).joinToString(" ").takeIf { it.isNotBlank() }

        val parts = linkedSetOf<String>()
        street?.let { parts.add(it) }
        a.subLocality?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        a.locality?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        a.subAdminArea?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        a.adminArea?.takeIf { it.isNotBlank() }?.let { parts.add(it) }

        if (parts.isNotEmpty()) return parts.joinToString(", ")
        return a.getAddressLine(0)?.takeIf { it.isNotBlank() }
    }
}
