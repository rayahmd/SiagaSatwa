package id.siagasatwa.core.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import id.siagasatwa.core.model.SosEvent
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "sos_events")
data class SosEventEntity(
    @PrimaryKey val id: String,
    val createdAt: Long,
    val lat: Double,
    val lng: Double,
    val accuracyM: Float?,
    val delivered: Boolean,
    // Versi 2
    val userId: String? = null,
    val userName: String? = null,
    val userPhone: String? = null,
    @ColumnInfo(defaultValue = "0") val resolved: Boolean = false,
)

fun SosEventEntity.toModel() = SosEvent(id, createdAt, lat, lng, accuracyM, delivered, userName, userPhone, resolved)

@Dao
interface SosDao {
    @Insert
    suspend fun insert(event: SosEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(events: List<SosEventEntity>)

    @Query("UPDATE sos_events SET delivered = 1 WHERE id = :id")
    suspend fun markDelivered(id: String)

    @Query("SELECT * FROM sos_events WHERE delivered = 0")
    suspend fun undelivered(): List<SosEventEntity>

    @Query("UPDATE sos_events SET resolved = 1 WHERE id = :id")
    suspend fun resolve(id: String)

    /** SOS 24 jam terakhir yang belum ditangani (inbox & peta petugas). */
    @Query("SELECT * FROM sos_events WHERE resolved = 0 AND createdAt >= :since ORDER BY createdAt DESC")
    fun observeActive(since: Long): Flow<List<SosEventEntity>>

    @Query("SELECT id FROM sos_events WHERE delivered = 1")
    suspend fun deliveredIds(): List<String>

    @Query("DELETE FROM sos_events WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM sos_events WHERE id LIKE 'demo-%' OR userId LIKE 'demo-%'")
    suspend fun deleteDemoSos()
}
