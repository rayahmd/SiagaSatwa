package id.siagasatwa.core.data.repository

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.qualifiers.ApplicationContext
import id.siagasatwa.core.location.GeoMath
import id.siagasatwa.core.model.GeoPoint
import id.siagasatwa.core.model.OfficerContact
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/** Hasil pencarian petugas terdekat yang bisa ditelepon dari layar SOS. */
data class NearestOfficer(
    val officer: OfficerContact,
    val distanceM: Double?,
)

/**
 * Mengelola lokasi GPS petugas di koleksi Firestore `officers/{uid}`
 * dan mencari petugas terdekat untuk tombol Panggil Darurat di halaman SOS.
 */
@Singleton
class OfficerRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val _myLocationLabel = MutableStateFlow<String?>(null)
    val myLocationLabel: StateFlow<String?> = _myLocationLabel.asStateFlow()

    private val _myLocationUpdatedAt = MutableStateFlow<Long?>(null)
    val myLocationUpdatedAt: StateFlow<Long?> = _myLocationUpdatedAt.asStateFlow()

    private fun firestoreOrNull(): FirebaseFirestore? =
        if (FirebaseApp.getApps(context).isNotEmpty()) runCatching { FirebaseFirestore.getInstance() }.getOrNull() else null

    private fun currentUidOrNull(): String? =
        if (FirebaseApp.getApps(context).isNotEmpty()) runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() else null

    /** Muat lokasi terakhir milik petugas yang sedang login dari `officers/{uid}`. */
    suspend fun loadMyLocation() {
        val db = firestoreOrNull() ?: return
        val uid = currentUidOrNull() ?: return
        val doc = runCatching { db.collection("officers").document(uid).get().await() }.getOrNull() ?: return
        val label = doc.getString("locationLabel")?.takeIf { it.isNotBlank() }
        val updatedAt = doc.getLong("locationUpdatedAt")
        if (label != null) _myLocationLabel.value = label
        if (updatedAt != null) _myLocationUpdatedAt.value = updatedAt
    }

    /** Perbarui posisi GPS saat ini milik petugas yang login ke `officers/{uid}`. */
    suspend fun updateMyLocation(lat: Double, lng: Double, locationLabel: String?) {
        val now = System.currentTimeMillis()
        val cleanLabel = locationLabel?.trim()?.takeIf { it.isNotBlank() }
            ?: "${"%.4f".format(java.util.Locale.US, lat)}, ${"%.4f".format(java.util.Locale.US, lng)}"
        _myLocationLabel.value = cleanLabel
        _myLocationUpdatedAt.value = now

        val db = firestoreOrNull() ?: return
        val uid = currentUidOrNull() ?: return
        runCatching {
            db.collection("officers").document(uid).update(
                mapOf(
                    "lat" to lat,
                    "lng" to lng,
                    "locationLabel" to cleanLabel,
                    "locationUpdatedAt" to now,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }.onFailure {
            Log.w("SiagaSatwa", "Gagal memperbarui lokasi petugas di Firestore: ${it.message}")
        }
    }

    /** Ambil semua petugas dari Firestore dan pilih petugas terdekat yang memiliki nomor telepon. */
    suspend fun findNearestCallableOfficer(from: GeoPoint?): NearestOfficer? {
        val db = firestoreOrNull() ?: return null
        val officers = runCatching {
            db.collection("officers").get().await().documents.mapNotNull { it.toOfficerContact() }
        }.onFailure {
            Log.w("SiagaSatwa", "Gagal membaca daftar petugas untuk SOS: ${it.message}")
        }.getOrDefault(emptyList())

        val callable = officers.filter { it.callablePhone != null }
        if (callable.isEmpty()) return null

        if (from != null && !from.isDemo) {
            val withLoc = callable.filter { it.hasLocation }
            if (withLoc.isNotEmpty()) {
                val nearest = withLoc.minBy { GeoMath.haversineM(from.lat, from.lng, it.lat!!, it.lng!!) }
                val dist = GeoMath.haversineM(from.lat, from.lng, nearest.lat!!, nearest.lng!!)
                return NearestOfficer(nearest, dist)
            }
        }
        return NearestOfficer(callable.first(), distanceM = null)
    }

    private fun DocumentSnapshot.toOfficerContact(): OfficerContact? {
        val name = getString("name")?.takeIf { it.isNotBlank() }
            ?: getString("email")?.substringBefore('@')?.takeIf { it.isNotBlank() }
            ?: "Petugas BKSDA"
        return OfficerContact(
            id = id,
            name = name,
            phone = getString("phone")?.takeIf { it.isNotBlank() },
            lat = getDouble("lat"),
            lng = getDouble("lng"),
            locationLabel = getString("locationLabel")?.takeIf { it.isNotBlank() },
            locationUpdatedAtMillis = getLong("locationUpdatedAt"),
        )
    }
}
