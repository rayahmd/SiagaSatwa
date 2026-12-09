package id.siagasatwa.core.data.repository

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import id.siagasatwa.core.data.local.UserPreferences
import id.siagasatwa.core.model.ResponseTeam
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * CRUD penuh tim respons petugas (Create, Read, Update, Delete).
 * Tanpa tim simulasi/bawaan: semua tim dibuat & dikelola langsung oleh Petugas di tab Akun Petugas,
 * disimpan lokal (DataStore) dan disinkronkan ke koleksi Firestore `teams` bila Firebase aktif.
 */
@Singleton
class TeamRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: UserPreferences,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val legacySimulatedIds = setOf(
        ResponseTeam.VILLAGE.id,
        ResponseTeam.ELEPHANT_UNIT.id,
        ResponseTeam.BKSDA.id,
    )

    private fun firestoreOrNull(): FirebaseFirestore? =
        if (FirebaseApp.getApps(context).isNotEmpty()) runCatching { FirebaseFirestore.getInstance() }.getOrNull() else null

    private fun decode(raw: String?): List<ResponseTeam> =
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<ResponseTeam>>(raw) }.getOrDefault(emptyList())

    private fun normalizeEmail(email: String?): String? = email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }

    private fun cleanTeams(stored: List<ResponseTeam>): List<ResponseTeam> =
        stored
            .filter { !it.deleted && it.id !in legacySimulatedIds }
            .map { it.copy(isCustom = true, accountEmail = normalizeEmail(it.accountEmail)) }

    /** Semua tim aktif yang dikelola Petugas (kosong jika belum ada tim yang dibuat). */
    val teams: Flow<List<ResponseTeam>> = prefs.customTeamsJson.map { raw ->
        cleanTeams(decode(raw))
    }

    suspend fun getTeam(id: String?): ResponseTeam? {
        if (id.isNullOrBlank()) return null
        return teams.first().firstOrNull { it.id == id }
    }

    /**
     * Cari tim aktif berdasarkan email akun Tim Lapangan (case-insensitive).
     * Bila Firebase aktif, cek Firestore `teams` dulu agar perangkat tim langsung mengenali rolenya.
     */
    suspend fun findTeamByEmail(email: String): ResponseTeam? {
        val normalized = normalizeEmail(email) ?: return null
        val db = firestoreOrNull()
        if (db != null) {
            val remoteMatch = runCatching {
                db.collection("teams")
                    .whereEqualTo("accountEmail", normalized)
                    .limit(1)
                    .get().await()
                    .documents.firstOrNull()?.toTeam()?.takeIf { !it.deleted && it.id !in legacySimulatedIds }
            }.onFailure {
                Log.w("SiagaSatwa", "Gagal membaca koleksi teams (cek Firestore Rules): ${it.message}")
            }.getOrNull()
            if (remoteMatch != null) {
                upsertLocal(remoteMatch)
                return remoteMatch
            }
        }
        return teams.first().firstOrNull { normalizeEmail(it.accountEmail) == normalized }
    }

    /** CREATE: Tambah tim respons baru. */
    suspend fun addTeam(
        label: String,
        detail: String,
        accountEmail: String? = null,
        lat: Double? = null,
        lng: Double? = null,
        locationLabel: String? = null,
    ): ResponseTeam {
        val cleanLabel = label.trim()
        require(cleanLabel.isNotBlank()) { "Nama tim wajib diisi." }
        val autoCode = ResponseTeam.generateCode(cleanLabel)
        val cleanDetail = detail.trim().ifBlank { "Tim respons lokal" }
        val cleanEmail = normalizeEmail(accountEmail)
        val now = if (lat != null && lng != null) System.currentTimeMillis() else null
        val team = ResponseTeam(
            id = "team_${UUID.randomUUID().toString().take(8)}",
            label = cleanLabel,
            code = autoCode,
            detail = cleanDetail,
            etaMinutes = 15,
            isCustom = true,
            accountEmail = cleanEmail,
            lat = lat,
            lng = lng,
            locationLabel = locationLabel?.trim()?.takeIf { it.isNotBlank() },
            locationUpdatedAtMillis = now,
        )
        upsertLocal(team)
        pushToFirestore(team)
        return team
    }

    /** UPDATE: Ubah nama, keterangan, email akun tim, dan/atau lokasi posko. */
    suspend fun updateTeam(
        teamId: String,
        label: String,
        detail: String,
        accountEmail: String?,
        lat: Double? = null,
        lng: Double? = null,
        locationLabel: String? = null,
        updateLocation: Boolean = false,
    ): ResponseTeam? {
        val current = getTeam(teamId) ?: return null
        val cleanLabel = label.trim().ifBlank { current.label }
        val cleanDetail = detail.trim().ifBlank { "Tim respons lokal" }
        val cleanEmail = normalizeEmail(accountEmail)
        val autoCode = if (cleanLabel != current.label) ResponseTeam.generateCode(cleanLabel) else current.code
        val updated = current.copy(
            label = cleanLabel,
            code = autoCode,
            detail = cleanDetail,
            accountEmail = cleanEmail,
            lat = if (updateLocation) lat else current.lat,
            lng = if (updateLocation) lng else current.lng,
            locationLabel = if (updateLocation) locationLabel?.trim()?.takeIf { it.isNotBlank() } else current.locationLabel,
            locationUpdatedAtMillis = if (updateLocation) {
                if (lat != null && lng != null) System.currentTimeMillis() else null
            } else current.locationUpdatedAtMillis,
            deleted = false,
        )
        upsertLocal(updated)
        pushToFirestore(updated)
        return updated
    }

    /** Tim Lapangan mengubah identitas miliknya sendiri (nama, kode, telepon, wilayah). */
    suspend fun updateTeamIdentity(
        teamId: String,
        label: String,
        code: String,
        phone: String? = null,
        domicile: String? = null,
    ): ResponseTeam? {
        val current = getTeam(teamId) ?: return null
        val cleanLabel = label.trim().ifBlank { current.label }
        val cleanCode = code.trim().uppercase().take(4).ifBlank { ResponseTeam.generateCode(cleanLabel) }
        val cleanPhone = phone?.trim()?.takeIf { it.isNotBlank() }
        val cleanDomicile = domicile?.trim()?.takeIf { it.isNotBlank() }
        val updated = current.copy(
            label = cleanLabel,
            code = cleanCode,
            phone = cleanPhone,
            domicile = cleanDomicile,
        )
        upsertLocal(updated)
        runCatching {
            firestoreOrNull()?.collection("teams")?.document(updated.id)?.update(
                mapOf(
                    "label" to cleanLabel,
                    "code" to cleanCode,
                    "phone" to cleanPhone,
                    "domicile" to cleanDomicile,
                ),
            )?.await()
        }
        return updated
    }

    /** Perbarui posisi GPS tim (dipanggil otomatis oleh HP Tim Lapangan atau saat Petugas set lokasi posko). */
    suspend fun updateTeamLocation(
        teamId: String,
        lat: Double,
        lng: Double,
        locationLabel: String? = null,
    ): ResponseTeam? {
        val current = getTeam(teamId) ?: return null
        val now = System.currentTimeMillis()
        val cleanLabel = locationLabel?.trim()?.takeIf { it.isNotBlank() } ?: current.locationLabel
        val updated = current.copy(
            lat = lat,
            lng = lng,
            locationLabel = cleanLabel,
            locationUpdatedAtMillis = now,
        )
        upsertLocal(updated)
        runCatching {
            firestoreOrNull()?.collection("teams")?.document(updated.id)?.update(
                mapOf(
                    "lat" to lat,
                    "lng" to lng,
                    "locationLabel" to cleanLabel,
                    "locationUpdatedAt" to now,
                ),
            )?.await()
        }
        return updated
    }

    /** DELETE: Hapus tim dari lokal & Firestore. */
    suspend fun removeTeam(id: String) {
        val updated = cleanTeams(decode(prefs.customTeamsJson.first())).filterNot { it.id == id }
        prefs.setCustomTeamsJson(json.encodeToString(updated))
        runCatching {
            firestoreOrNull()?.collection("teams")?.document(id)?.delete()?.await()
        }
    }

    /** Tarik daftar tim terbaru dari Firestore. */
    suspend fun refresh() {
        val db = firestoreOrNull() ?: return
        val docs = runCatching { db.collection("teams").get().await().documents }.getOrNull() ?: return
        docs.filter { it.id in legacySimulatedIds }.forEach { doc ->
            runCatching { db.collection("teams").document(doc.id).delete().await() }
        }
        val remote = docs
            .mapNotNull { it.toTeam() }
            .filter { !it.deleted && it.id !in legacySimulatedIds }
        prefs.setCustomTeamsJson(json.encodeToString(remote))
    }

    private suspend fun pushToFirestore(team: ResponseTeam) {
        runCatching {
            val payload = mutableMapOf<String, Any?>(
                "label" to team.label,
                "code" to team.code,
                "detail" to team.detail.takeIf { it.isNotBlank() && it != "Tim respons lokal" },
                "accountEmail" to team.accountEmail,
                "phone" to team.phone,
                "domicile" to team.domicile,
                "lat" to team.lat,
                "lng" to team.lng,
                "locationLabel" to team.locationLabel,
                "locationUpdatedAt" to team.locationUpdatedAtMillis,
                // Hapus field warisan lama bila masih tersisa di dokumen Firestore.
                "isCustom" to FieldValue.delete(),
                "deleted" to FieldValue.delete(),
                "etaMinutes" to FieldValue.delete(),
            )
            firestoreOrNull()?.collection("teams")?.document(team.id)
                ?.set(payload, SetOptions.merge())?.await()
        }
    }

    private fun DocumentSnapshot.toTeam(): ResponseTeam? {
        if (getBoolean("deleted") == true) return null
        if (id in legacySimulatedIds) return null
        val label = getString("label")?.takeIf { it.isNotBlank() } ?: return null
        val code = getString("code")?.takeIf { it.isNotBlank() } ?: ResponseTeam.generateCode(label)
        val detail = getString("detail").orEmpty().ifBlank { "Tim respons lokal" }
        val eta = getLong("etaMinutes")?.toInt()?.coerceIn(1, 240) ?: 15
        return ResponseTeam(
            id = id,
            label = label,
            code = code,
            detail = detail,
            etaMinutes = eta,
            isCustom = true,
            accountEmail = normalizeEmail(getString("accountEmail")),
            phone = getString("phone")?.takeIf { it.isNotBlank() },
            domicile = getString("domicile")?.takeIf { it.isNotBlank() },
            lat = getDouble("lat"),
            lng = getDouble("lng"),
            locationLabel = getString("locationLabel")?.takeIf { it.isNotBlank() },
            locationUpdatedAtMillis = getLong("locationUpdatedAt"),
            deleted = false,
        )
    }

    private suspend fun upsertLocal(team: ResponseTeam) {
        val existing = cleanTeams(decode(prefs.customTeamsJson.first())).filterNot { it.id == team.id }
        prefs.setCustomTeamsJson(json.encodeToString(existing + team))
    }
}
