package id.siagasatwa.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.model.SyncState
import kotlinx.coroutines.flow.Flow

@Dao
interface ReportDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(report: ReportEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(reports: List<ReportEntity>)

    @Query("SELECT * FROM reports WHERE reporterId = :userId ORDER BY occurredAt DESC")
    fun observeMine(userId: String): Flow<List<ReportEntity>>

    @Query("SELECT COUNT(*) FROM reports WHERE reporterId = :userId")
    suspend fun countMine(userId: String): Int

    /** Inbox petugas: diurutkan menurut level triase lalu waktu (F12). */
    @Query(
        "SELECT * FROM reports ORDER BY CASE riskLevel WHEN 'DARURAT' THEN 0 WHEN 'WASPADA' THEN 1 ELSE 2 END, occurredAt DESC",
    )
    fun observeInbox(): Flow<List<ReportEntity>>

    @Query("SELECT * FROM reports WHERE id = :id")
    fun observe(id: String): Flow<ReportEntity?>

    @Query("SELECT * FROM reports WHERE id = :id")
    suspend fun get(id: String): ReportEntity?

    @Query("SELECT * FROM reports WHERE syncState IN ('PENDING','FAILED')")
    suspend fun pendingSync(): List<ReportEntity>

    @Query("UPDATE reports SET syncState = :state, updatedAt = :now WHERE id = :id")
    suspend fun setSyncState(id: String, state: SyncState, now: Long = System.currentTimeMillis())

    @Query("UPDATE reports SET status = :status, updatedAt = :now WHERE id = :id")
    suspend fun setStatus(id: String, status: ReportStatus, now: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM reports WHERE occurredAt >= :startOfDay")
    suspend fun countSince(startOfDay: Long): Int

    @Query("SELECT COUNT(*) FROM reports")
    suspend fun count(): Int

    @Query("SELECT id FROM reports WHERE syncState = 'SYNCED'")
    suspend fun syncedIds(): List<String>

    @Query("SELECT id FROM reports WHERE syncState = 'SYNCED' AND reporterId = :userId")
    suspend fun syncedIdsForUser(userId: String): List<String>

    @Query("DELETE FROM reports WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM reports WHERE id LIKE 'demo-%' OR id LIKE 'hist-%' OR displayCode LIKE 'SS-DEMO-%' OR reporterId LIKE 'demo-%'")
    suspend fun deleteDemoReports()
}
