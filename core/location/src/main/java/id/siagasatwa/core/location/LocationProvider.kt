package id.siagasatwa.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import id.siagasatwa.core.model.GeoPoint
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

/** GPS lewat Fused Location Provider. Tanpa izin/sinyal → titik demo (ditandai isDemo). */
@Singleton
class LocationProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val client = LocationServices.getFusedLocationProviderClient(context)

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun current(): GeoPoint {
        if (!hasPermission()) return DEMO_POINT
        return try {
            val fresh = withTimeoutOrNull(8_000) {
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token).await()
            }
            val loc = fresh ?: client.lastLocation.await()
            loc?.let { GeoPoint(it.latitude, it.longitude, it.accuracy) } ?: DEMO_POINT
        } catch (e: Exception) {
            DEMO_POINT
        }
    }

    companion object {
        /** Titik demo: Dusun 2, Kec. Braja Selebah (tepi TN Way Kambas). */
        val DEMO_POINT = GeoPoint(-5.0284, 105.7741, 5f, isDemo = true)
    }
}
