package id.siagasatwa.core.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import id.siagasatwa.core.location.GeoMath
import id.siagasatwa.core.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "siaga_prefs")

data class UserSettings(
    val onboardingDone: Boolean,
    val consentGiven: Boolean,
    val anonymous: Boolean,
    val role: UserRole,
    val eyeHeightM: Double,
    val notifyStatusChanges: Boolean,
)

/** Profil, tinggi mata, dan pengaturan (DataStore). */
@Singleton
class UserPreferences @Inject constructor(@ApplicationContext private val context: Context) {
    private object Keys {
        val onboarding = booleanPreferencesKey("onboarding_done")
        val consent = booleanPreferencesKey("consent_pdp")
        val anonymous = booleanPreferencesKey("anonymous")
        val role = stringPreferencesKey("role")
        val eyeHeight = doublePreferencesKey("eye_height_m")
        val notify = booleanPreferencesKey("notify_status")
        val deviceId = stringPreferencesKey("device_id")
        val seeded = booleanPreferencesKey("demo_seeded")
        val currentUser = stringPreferencesKey("current_user_id")
        val lastSeenStatus = longPreferencesKey("last_seen_status_at")
        val lastAlertAt = longPreferencesKey("last_alert_at")
        val customTeams = stringPreferencesKey("custom_teams_json")
    }

    /** ID akun yang sedang masuk (null = belum login). */
    val currentUserId: Flow<String?> = context.dataStore.data.map { it[Keys.currentUser] }

    suspend fun setCurrentUser(id: String?) = context.dataStore.edit {
        if (id == null) it.remove(Keys.currentUser) else it[Keys.currentUser] = id
    }

    /** Untuk titik merah di lonceng Beranda: perubahan status setelah waktu ini dianggap baru. */
    val lastSeenStatusAt: Flow<Long> = context.dataStore.data.map { it[Keys.lastSeenStatus] ?: 0L }

    suspend fun markStatusSeen(now: Long = System.currentTimeMillis()) {
        context.dataStore.edit { it[Keys.lastSeenStatus] = now }
    }

    /** Waktu peringatan terakhir yang sudah dimunculkan (null = belum pernah cek). */
    val lastAlertAt: Flow<Long?> = context.dataStore.data.map { it[Keys.lastAlertAt] }

    suspend fun setLastAlertAt(millis: Long) = context.dataStore.edit { it[Keys.lastAlertAt] = millis }

    val customTeamsJson: Flow<String?> = context.dataStore.data.map { it[Keys.customTeams] }

    suspend fun setCustomTeamsJson(json: String) = context.dataStore.edit { it[Keys.customTeams] = json }

    suspend fun setAnonymous(enabled: Boolean) = context.dataStore.edit { it[Keys.anonymous] = enabled }

    suspend fun setConsent(onboardingDone: Boolean, consent: Boolean, anonymous: Boolean) = context.dataStore.edit {
        it[Keys.onboarding] = onboardingDone
        it[Keys.consent] = consent
        it[Keys.anonymous] = anonymous
    }

    /** Riwayat contoh per akun (mode demo), supaya akun baru tidak kosong melompong. */
    suspend fun markSeededFor(userId: String): Boolean {
        val key = booleanPreferencesKey("demo_seeded_$userId")
        var already = false
        context.dataStore.edit {
            already = it[key] ?: false
            it[key] = true
        }
        return already
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { p ->
        UserSettings(
            onboardingDone = p[Keys.onboarding] ?: false,
            consentGiven = p[Keys.consent] ?: false,
            anonymous = p[Keys.anonymous] ?: false,
            role = p[Keys.role]?.let { runCatching { UserRole.valueOf(it) }.getOrNull() } ?: UserRole.WARGA,
            eyeHeightM = p[Keys.eyeHeight] ?: GeoMath.DEFAULT_EYE_HEIGHT_M,
            notifyStatusChanges = p[Keys.notify] ?: true,
        )
    }

    suspend fun completeOnboarding(consent: Boolean, anonymous: Boolean, role: UserRole) {
        context.dataStore.edit {
            it[Keys.onboarding] = true
            it[Keys.consent] = consent
            it[Keys.anonymous] = anonymous
            it[Keys.role] = role.name
        }
    }

    suspend fun setRole(role: UserRole) = context.dataStore.edit { it[Keys.role] = role.name }
    suspend fun setNotify(enabled: Boolean) = context.dataStore.edit { it[Keys.notify] = enabled }
    suspend fun setEyeHeight(m: Double) = context.dataStore.edit { it[Keys.eyeHeight] = m.coerceIn(1.0, 2.2) }

    /** ID perangkat untuk laporan anonim (dibuat sekali, disimpan lokal). */
    suspend fun deviceId(): String {
        val existing = context.dataStore.data.first()[Keys.deviceId]
        if (existing != null) return existing
        val id = UUID.randomUUID().toString()
        context.dataStore.edit { it[Keys.deviceId] = id }
        return id
    }

    suspend fun markSeeded(): Boolean {
        var already = false
        context.dataStore.edit {
            already = it[Keys.seeded] ?: false
            it[Keys.seeded] = true
        }
        return already
    }
}
