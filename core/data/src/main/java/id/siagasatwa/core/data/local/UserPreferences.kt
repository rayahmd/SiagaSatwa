package id.siagasatwa.core.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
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
