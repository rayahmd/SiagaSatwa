package id.siagasatwa.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Antrean laporan offline (F9). Catatan: enkripsi SQLCipher (PRD Bagian 10/12) belum dipasang di
 * MVP ini — lihat README bagian "Belum dikerjakan".
 */
@Database(entities = [ReportEntity::class, SosEventEntity::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class SiagaDatabase : RoomDatabase() {
    abstract fun reportDao(): ReportDao
    abstract fun sosDao(): SosDao
}
