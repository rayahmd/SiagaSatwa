package id.siagasatwa.core.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import id.siagasatwa.core.model.AuthProvider
import id.siagasatwa.core.model.UserAccount
import id.siagasatwa.core.model.UserRole
import kotlinx.coroutines.flow.Flow

/**
 * Akun di ponsel. Mode lokal: kata sandi disimpan sebagai hash PBKDF2 + salt (bukan teks asli).
 * Mode Firebase: hanya salinan profil; kata sandi dikelola Firebase Auth (passwordHash kosong).
 */
@Entity(tableName = "users", indices = [Index(value = ["email"], unique = true)])
data class UserEntity(
    @PrimaryKey val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val domicile: String,
    val passwordHash: String?,
    val salt: String?,
    val role: UserRole,
    val provider: AuthProvider,
    val createdAt: Long,
    val teamId: String? = null,
)

fun UserEntity.toModel() = UserAccount(id, name, email, phone, domicile, role, provider, createdAt, teamId)

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: UserEntity)

    @Query("SELECT * FROM users WHERE email = :email COLLATE NOCASE LIMIT 1")
    suspend fun findByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun get(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id")
    fun observe(id: String): Flow<UserEntity?>
}
