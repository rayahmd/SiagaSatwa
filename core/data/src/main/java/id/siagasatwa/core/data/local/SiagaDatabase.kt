package id.siagasatwa.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Antrean laporan offline (F9), akun, dan SOS. Catatan: enkripsi SQLCipher (PRD Bagian 10/12) belum
 * dipasang — lihat README bagian "Belum dikerjakan".
 */
@Database(entities = [ReportEntity::class, SosEventEntity::class, UserEntity::class], version = 3, exportSchema = true)
@TypeConverters(Converters::class)
abstract class SiagaDatabase : RoomDatabase() {
    abstract fun reportDao(): ReportDao
    abstract fun sosDao(): SosDao
    abstract fun userDao(): UserDao

    companion object {
        /** v1 (MVP) → v2: akun, identitas pelapor, keputusan & penugasan petugas, status SOS. Data lama tetap ada. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf(
                    "reporterName TEXT", "reporterPhone TEXT", "rejectReason TEXT", "assignedTeam TEXT",
                    "assignInstructions TEXT", "assignNote TEXT", "alertResidents INTEGER NOT NULL DEFAULT 0",
                    "assignedAt INTEGER", "assignedBy TEXT",
                ).forEach { db.execSQL("ALTER TABLE reports ADD COLUMN $it") }
                listOf("userId TEXT", "userName TEXT", "userPhone TEXT", "resolved INTEGER NOT NULL DEFAULT 0")
                    .forEach { db.execSQL("ALTER TABLE sos_events ADD COLUMN $it") }
                db.execSQL(CREATE_USERS)
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_email` ON `users` (`email`)")
            }
        }

        /** v2 → v3: akun Tim Lapangan (teamId) dan progres penanganan lapangan di tabel reports. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN teamId TEXT")
                listOf(
                    "enRouteAt INTEGER",
                    "arrivedAt INTEGER",
                    "resolvedAt INTEGER",
                    "resolutionOutcome TEXT",
                    "resolutionNote TEXT",
                    "resolutionPhotoPath TEXT",
                ).forEach { db.execSQL("ALTER TABLE reports ADD COLUMN $it") }
            }
        }

        private const val CREATE_USERS = "CREATE TABLE IF NOT EXISTS `users` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
            "`email` TEXT NOT NULL, `phone` TEXT NOT NULL, `domicile` TEXT NOT NULL, `passwordHash` TEXT, `salt` TEXT, " +
            "`role` TEXT NOT NULL, `provider` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
    }
}
