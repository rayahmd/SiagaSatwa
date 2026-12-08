package id.siagasatwa.core.data.auth

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.qualifiers.ApplicationContext
import id.siagasatwa.core.data.BuildConfig
import id.siagasatwa.core.data.local.UserDao
import id.siagasatwa.core.data.local.UserEntity
import id.siagasatwa.core.data.local.UserPreferences
import id.siagasatwa.core.data.local.toModel
import id.siagasatwa.core.data.repository.TeamRepository
import id.siagasatwa.core.model.AuthProvider
import id.siagasatwa.core.model.UserAccount
import id.siagasatwa.core.model.UserRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AuthResult {
    data class Success(val user: UserAccount) : AuthResult
    data class Error(val message: String) : AuthResult
}

interface AuthRepository {
    /** true = Firebase Auth aktif (google-services.json terpasang); false = akun disimpan di ponsel. */
    val isFirebase: Boolean
    val currentUser: Flow<UserAccount?>
    suspend fun currentUserOrNull(): UserAccount?
    suspend fun register(name: String, email: String, password: String): AuthResult
    suspend fun login(email: String, password: String): AuthResult
    suspend fun loginWithGoogle(idToken: String): AuthResult
    suspend fun updateProfile(name: String, email: String, phone: String, domicile: String): AuthResult
    /** Mengaktifkan peran Petugas dengan kode akses dari BKSDA. */
    suspend fun claimOfficer(code: String): AuthResult
    /** Sinkronkan ulang role (Petugas / Tim Lapangan / Warga) dari Firestore saat aplikasi dibuka. */
    suspend fun refreshCurrentUserRole()
    suspend fun logout()
}

@Singleton
class DefaultAuthRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val users: UserDao,
    private val prefs: UserPreferences,
    private val teamRepository: TeamRepository,
) : AuthRepository {

    private val firebase: FirebaseAuth? =
        if (FirebaseApp.getApps(context).isNotEmpty()) FirebaseAuth.getInstance() else null

    override val isFirebase: Boolean get() = firebase != null

    @OptIn(ExperimentalCoroutinesApi::class)
    override val currentUser: Flow<UserAccount?> = prefs.currentUserId.flatMapLatest { id ->
        if (id == null) flowOf(null) else users.observe(id).map { it?.toModel() }
    }

    override suspend fun currentUserOrNull(): UserAccount? = currentUser.first()

    override suspend fun register(name: String, email: String, password: String): AuthResult {
        AuthValidation.name(name)?.let { return AuthResult.Error(it) }
        AuthValidation.email(email)?.let { return AuthResult.Error(it) }
        AuthValidation.password(password)?.let { return AuthResult.Error(it) }
        val mail = AuthValidation.normalizeEmail(email)
        val cleanName = name.trim()
        val fb = firebase
        if (fb != null) {
            return firebaseCall {
                val user = fb.createUserWithEmailAndPassword(mail, password).await().user ?: error("Akun tidak dibuat")
                user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(cleanName).build()).await()
                saveFirebaseUser(user, cleanName, phone = "", domicile = "", provider = AuthProvider.EMAIL, writeProfile = true)
            }
        }
        if (users.findByEmail(mail) != null) return AuthResult.Error("Email sudah terdaftar. Silakan login.")
        val matchedTeam = teamRepository.findTeamByEmail(mail)
        val salt = PasswordHasher.newSalt()
        val entity = UserEntity(
            id = UUID.randomUUID().toString(), name = cleanName, email = mail, phone = "", domicile = "",
            passwordHash = PasswordHasher.hash(password, salt), salt = salt,
            role = if (matchedTeam != null) UserRole.TIM else UserRole.WARGA,
            provider = AuthProvider.EMAIL, createdAt = System.currentTimeMillis(),
            teamId = matchedTeam?.id,
        )
        users.insert(entity)
        prefs.setCurrentUser(entity.id)
        return AuthResult.Success(entity.toModel())
    }

    override suspend fun login(email: String, password: String): AuthResult {
        AuthValidation.email(email)?.let { return AuthResult.Error(it) }
        if (password.isEmpty()) return AuthResult.Error("Kata sandi wajib diisi.")
        val mail = AuthValidation.normalizeEmail(email)
        val fb = firebase
        if (fb != null) {
            return firebaseCall {
                val user = fb.signInWithEmailAndPassword(mail, password).await().user ?: error("Login gagal")
                saveFirebaseUser(user, user.displayName ?: mail.substringBefore('@'), null, null, AuthProvider.EMAIL, writeProfile = false)
            }
        }
        val entity = users.findByEmail(mail)
        if (entity?.passwordHash == null || entity.salt == null || !PasswordHasher.verify(password, entity.salt, entity.passwordHash)) {
            return AuthResult.Error("Email atau kata sandi salah.")
        }
        val finalEntity = if (entity.role != UserRole.PETUGAS) {
            val matchedTeam = teamRepository.findTeamByEmail(mail)
            val resolved = if (matchedTeam != null) {
                entity.copy(role = UserRole.TIM, teamId = matchedTeam.id)
            } else if (entity.role == UserRole.TIM) {
                entity.copy(role = UserRole.WARGA, teamId = null)
            } else entity
            if (resolved != entity) users.upsert(resolved)
            resolved
        } else entity
        prefs.setCurrentUser(finalEntity.id)
        return AuthResult.Success(finalEntity.toModel())
    }

    override suspend fun loginWithGoogle(idToken: String): AuthResult {
        val fb = firebase ?: return AuthResult.Error(GOOGLE_NEEDS_FIREBASE)
        return firebaseCall {
            val user = fb.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await().user
                ?: error("Login Google gagal")
            saveFirebaseUser(user, user.displayName ?: "Warga", null, null, AuthProvider.GOOGLE, writeProfile = false)
        }
    }

    override suspend fun updateProfile(name: String, email: String, phone: String, domicile: String): AuthResult {
        val current = currentEntity() ?: return AuthResult.Error("Sesi berakhir. Silakan login lagi.")
        AuthValidation.name(name)?.let { return AuthResult.Error(it) }
        AuthValidation.email(email)?.let { return AuthResult.Error(it) }
        AuthValidation.phone(phone)?.let { return AuthResult.Error(it) }
        if (domicile.length > 80) return AuthResult.Error("Domisili maksimal 80 karakter.")
        val mail = AuthValidation.normalizeEmail(email)
        if (mail != current.email) {
            val other = users.findByEmail(mail)
            if (other != null && other.id != current.id) return AuthResult.Error("Email sudah dipakai akun lain.")
        }
        val updated = current.copy(name = name.trim(), email = mail, phone = phone.trim(), domicile = domicile.trim())
        val fb = firebase
        if (fb != null) {
            val result = firebaseCall {
                val user = fb.currentUser ?: error("Sesi berakhir. Silakan login lagi.")
                user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(updated.name).build()).await()
                // Ganti email butuh konfirmasi lewat tautan; email lama tetap aktif sampai dikonfirmasi.
                if (mail != current.email) user.verifyBeforeUpdateEmail(mail).await()
                FirebaseFirestore.getInstance().collection("users").document(user.uid).set(
                    mapOf("name" to updated.name, "phone" to updated.phone, "domicile" to updated.domicile),
                    SetOptions.merge(),
                ).await()
                val stored = updated.copy(email = current.email)
                users.upsert(stored)
                stored.toModel()
            }
            return if (result is AuthResult.Success && mail != current.email) {
                AuthResult.Error("Profil disimpan. Cek $mail untuk mengonfirmasi email baru.")
            } else result
        }
        users.upsert(updated)
        return AuthResult.Success(updated.toModel())
    }

    override suspend fun claimOfficer(code: String): AuthResult {
        val current = currentEntity() ?: return AuthResult.Error("Login dulu untuk masuk sebagai petugas.")
        if (code.isBlank()) return AuthResult.Error("Kode petugas wajib diisi.")
        val fb = firebase
        if (fb != null) {
            return firebaseCall {
                val user = fb.currentUser ?: error("Sesi berakhir. Silakan login lagi.")
                // Paket gratis (Spark): admin mendaftarkan petugas di Firestore (officers/{uid}) atau lewat
                // skrip set-petugas; cukup cek di sini.
                val alreadyOfficer = isOfficer(user)
                if (!alreadyOfficer) {
                    try {
                        // Paket Blaze: kode dicek di server (Cloud Function claimOfficer), bukan di aplikasi.
                        FirebaseFunctions.getInstance("asia-southeast2").getHttpsCallable("claimOfficer")
                            .call(mapOf("code" to code.trim())).await()
                        user.getIdToken(true).await()
                    } catch (e: FirebaseFunctionsException) {
                        error(
                            when (e.code) {
                                FirebaseFunctionsException.Code.PERMISSION_DENIED ->
                                    e.message ?: "Kode petugas salah. Minta kode ke koordinator BKSDA."
                                FirebaseFunctionsException.Code.UNAVAILABLE,
                                FirebaseFunctionsException.Code.DEADLINE_EXCEEDED ->
                                    "Gagal terhubung. Periksa koneksi lalu coba lagi."
                                else ->
                                    "Akun ${current.email} belum terdaftar sebagai petugas. Minta admin BKSDA " +
                                        "mendaftarkannya di Firebase, lalu coba lagi."
                            },
                        )
                    }
                }
                val updated = current.copy(role = UserRole.PETUGAS)
                users.upsert(updated)
                updated.toModel()
            }
        }
        if (!code.trim().equals(BuildConfig.OFFICER_CODE, ignoreCase = true)) {
            return AuthResult.Error("Kode petugas salah. Minta kode ke koordinator BKSDA.")
        }
        val updated = current.copy(role = UserRole.PETUGAS)
        users.upsert(updated)
        return AuthResult.Success(updated.toModel())
    }

    override suspend fun refreshCurrentUserRole() {
        val fb = firebase ?: return
        val fbUser = fb.currentUser ?: return
        val existing = users.get(fbUser.uid) ?: return
        val officer = isOfficer(fbUser)
        val email = fbUser.email ?: existing.email
        val matchedTeam = if (!officer && email.isNotBlank()) teamRepository.findTeamByEmail(email) else null
        val newRole = when {
            officer -> UserRole.PETUGAS
            matchedTeam != null -> UserRole.TIM
            else -> UserRole.WARGA
        }
        val newTeamId = if (newRole == UserRole.TIM) matchedTeam?.id else null
        if (existing.role != newRole || existing.teamId != newTeamId) {
            users.upsert(existing.copy(role = newRole, teamId = newTeamId))
        }
    }

    override suspend fun logout() {
        firebase?.signOut()
        prefs.setCurrentUser(null)
    }

    /**
     * Petugas = custom claim role "petugas" (skrip set-petugas / Cloud Function) ATAU dokumen
     * officers/{uid} yang dibuat admin lewat Firebase console. Sama dengan isPetugas() di firestore.rules.
     */
    private suspend fun isOfficer(user: FirebaseUser): Boolean {
        val claim = runCatching { user.getIdToken(true).await().claims["role"] as? String }.getOrNull()
        if (claim == "petugas") return true
        return runCatching {
            FirebaseFirestore.getInstance().collection("officers").document(user.uid).get().await().exists()
        }.getOrDefault(false)
    }

    private suspend fun currentEntity(): UserEntity? = prefs.currentUserId.first()?.let { users.get(it) }

    /** Menyalin profil Firebase ke Room agar layar tetap jalan offline. */
    private suspend fun saveFirebaseUser(
        user: FirebaseUser,
        fallbackName: String,
        phone: String?,
        domicile: String?,
        provider: AuthProvider,
        writeProfile: Boolean,
    ): UserAccount {
        val db = FirebaseFirestore.getInstance()
        val doc = runCatching { db.collection("users").document(user.uid).get().await() }.getOrNull()
        val officer = isOfficer(user)
        val email = user.email ?: users.get(user.uid)?.email ?: ""
        val matchedTeam = if (!officer && email.isNotBlank()) teamRepository.findTeamByEmail(email) else null
        val existing = users.get(user.uid)
        val entity = UserEntity(
            id = user.uid,
            name = doc?.getString("name") ?: existing?.name ?: fallbackName,
            email = email,
            phone = phone ?: doc?.getString("phone") ?: existing?.phone ?: "",
            domicile = domicile ?: doc?.getString("domicile") ?: existing?.domicile ?: "",
            passwordHash = null,
            salt = null,
            role = when {
                officer -> UserRole.PETUGAS
                matchedTeam != null -> UserRole.TIM
                else -> UserRole.WARGA
            },
            provider = provider,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            teamId = matchedTeam?.id,
        )
        users.findByEmail(entity.email)?.takeIf { it.id != entity.id }?.let { users.upsert(it.copy(email = "${it.id}@lama.local")) }
        users.upsert(entity)
        if (writeProfile || doc?.exists() != true) {
            runCatching {
                db.collection("users").document(user.uid).set(
                    mapOf("name" to entity.name, "email" to entity.email, "phone" to entity.phone, "domicile" to entity.domicile),
                    SetOptions.merge(),
                ).await()
            }
        }
        // Token FCM untuk notifikasi status laporan & peringatan sekitar.
        runCatching {
            val token = FirebaseMessaging.getInstance().token.await()
            db.collection("users").document(user.uid).set(mapOf("fcmToken" to token), SetOptions.merge()).await()
            FirebaseMessaging.getInstance().subscribeToTopic(ALERT_TOPIC).await()
        }
        prefs.setCurrentUser(entity.id)
        return entity.toModel()
    }

    private inline fun firebaseCall(block: () -> UserAccount): AuthResult = try {
        AuthResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthUserCollisionException) {
        AuthResult.Error("Email sudah terdaftar. Silakan login.")
    } catch (e: FirebaseAuthWeakPasswordException) {
        AuthResult.Error("Kata sandi terlalu lemah.")
    } catch (e: FirebaseAuthInvalidUserException) {
        AuthResult.Error("Akun tidak ditemukan atau dinonaktifkan.")
    } catch (e: FirebaseAuthInvalidCredentialsException) {
        AuthResult.Error("Email atau kata sandi salah.")
    } catch (e: Exception) {
        AuthResult.Error(e.message?.takeIf { it.isNotBlank() } ?: "Gagal terhubung. Periksa koneksi lalu coba lagi.")
    }

    companion object {
        const val ALERT_TOPIC = "alerts-lampung-braja-selebah"
        const val GOOGLE_NEEDS_FIREBASE =
            "Login Google aktif setelah Firebase dipasang (app/google-services.json). Untuk sekarang pakai email."
    }
}
