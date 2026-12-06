package id.siagasatwa.core.data.di

import android.content.Context
import androidx.room.Room
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import id.siagasatwa.core.data.local.ReportDao
import id.siagasatwa.core.data.local.SiagaDatabase
import id.siagasatwa.core.data.local.SosDao
import id.siagasatwa.core.data.local.UserDao
import id.siagasatwa.core.data.remote.DemoReportRemote
import id.siagasatwa.core.data.remote.FirestoreReportRemote
import id.siagasatwa.core.data.remote.ReportRemoteDataSource
import id.siagasatwa.core.data.repository.DefaultReportRepository
import id.siagasatwa.core.data.repository.ReportRepository
import id.siagasatwa.core.data.auth.AuthRepository
import id.siagasatwa.core.data.auth.DefaultAuthRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataProvidesModule {

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): SiagaDatabase =
        Room.databaseBuilder(context, SiagaDatabase::class.java, "siagasatwa.db")
            .addMigrations(SiagaDatabase.MIGRATION_1_2, SiagaDatabase.MIGRATION_2_3)
            .build()

    @Provides
    fun reportDao(db: SiagaDatabase): ReportDao = db.reportDao()

    @Provides
    fun sosDao(db: SiagaDatabase): SosDao = db.sosDao()

    @Provides
    fun userDao(db: SiagaDatabase): UserDao = db.userDao()

    /** Firebase dipakai bila google-services.json terpasang (FirebaseApp terinisialisasi); selain itu mode demo. */
    @Provides
    @Singleton
    fun remote(@ApplicationContext context: Context): ReportRemoteDataSource =
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            // Storage butuh paket Blaze; di paket gratis (Spark) bucket tidak ada dan foto tetap di HP.
            FirestoreReportRemote(
                FirebaseFirestore.getInstance(),
                runCatching { FirebaseStorage.getInstance() }.getOrNull(),
                FirebaseAuth.getInstance(),
                context.cacheDir,
            )
        } else {
            DemoReportRemote()
        }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataBindsModule {
    @Binds
    abstract fun reportRepository(impl: DefaultReportRepository): ReportRepository

    @Binds
    abstract fun authRepository(impl: DefaultAuthRepository): AuthRepository
}
