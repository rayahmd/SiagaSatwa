package id.siagasatwa.core.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query

@Entity(tableName = "sos_events")
data class SosEventEntity(
    @PrimaryKey val id: String,
    val createdAt: Long,
    val lat: Double,
    val lng: Double,
    val accuracyM: Float?,
    val delivered: Boolean,
)

@Dao
interface SosDao {
    @Insert
    suspend fun insert(event: SosEventEntity)

    @Query("UPDATE sos_events SET delivered = 1 WHERE id = :id")
    suspend fun markDelivered(id: String)

    @Query("SELECT * FROM sos_events WHERE delivered = 0")
    suspend fun undelivered(): List<SosEventEntity>
}
