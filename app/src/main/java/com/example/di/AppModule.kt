package com.example.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.DroidPulseDatabase
import com.example.data.local.SecurityLogDao
import com.example.data.local.SnapshotHistoryDao
import com.example.data.local.ThreatSignatureDao
import com.example.data.firebase.CloudSyncRepositoryImpl
import com.example.data.firebase.RemoteConfigRepositoryImpl
import com.example.data.repository.HealthRepositoryImpl
import com.example.data.repository.NetworkDiagnosticsRepositoryImpl
import com.example.data.repository.PermissionAuditRepositoryImpl
import com.example.data.repository.PreferencesRepositoryImpl
import com.example.data.repository.ProcessRepositoryImpl
import com.example.data.repository.SecurityRepositoryImpl
import com.example.data.repository.SystemMonitorRepositoryImpl
import com.example.domain.repository.CloudSyncRepository
import com.example.domain.repository.HealthRepository
import com.example.domain.repository.NetworkDiagnosticsRepository
import com.example.domain.repository.PermissionAuditRepository
import com.example.domain.repository.PreferencesRepository
import com.example.domain.repository.ProcessRepository
import com.example.domain.repository.RemoteConfigRepository
import com.example.domain.repository.SecurityRepository
import com.example.domain.repository.SystemMonitorRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

  @Provides
  @Singleton
  fun provideDatabase(
    @ApplicationContext context: Context,
  ): DroidPulseDatabase {
    return Room.databaseBuilder(
      context,
      DroidPulseDatabase::class.java,
      "droidpulse.db",
    )
      .addCallback(
        object : RoomDatabase.Callback() {
          override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
          }
        },
      )
      .fallbackToDestructiveMigration(dropAllTables = true)
      .build()
  }

  @Provides
  fun provideSnapshotHistoryDao(db: DroidPulseDatabase): SnapshotHistoryDao =
    db.snapshotHistoryDao()

  @Provides
  fun provideThreatSignatureDao(db: DroidPulseDatabase): ThreatSignatureDao =
    db.threatSignatureDao()

  @Provides
  fun provideSecurityLogDao(db: DroidPulseDatabase): SecurityLogDao =
    db.securityLogDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

  @Binds
  @Singleton
  abstract fun bindSystemMonitorRepository(
    impl: SystemMonitorRepositoryImpl,
  ): SystemMonitorRepository

  @Binds
  @Singleton
  abstract fun bindSecurityRepository(
    impl: SecurityRepositoryImpl,
  ): SecurityRepository

  @Binds
  @Singleton
  abstract fun bindPermissionAuditRepository(
    impl: PermissionAuditRepositoryImpl,
  ): PermissionAuditRepository

  @Binds
  @Singleton
  abstract fun bindHealthRepository(
    impl: HealthRepositoryImpl,
  ): HealthRepository

  @Binds
  @Singleton
  abstract fun bindPreferencesRepository(
    impl: PreferencesRepositoryImpl,
  ): PreferencesRepository

  @Binds
  @Singleton
  abstract fun bindNetworkDiagnosticsRepository(
    impl: NetworkDiagnosticsRepositoryImpl,
  ): NetworkDiagnosticsRepository

  @Binds
  @Singleton
  abstract fun bindProcessRepository(
    impl: ProcessRepositoryImpl,
  ): ProcessRepository

  @Binds
  @Singleton
  abstract fun bindRemoteConfigRepository(
    impl: RemoteConfigRepositoryImpl,
  ): RemoteConfigRepository

  @Binds
  @Singleton
  abstract fun bindCloudSyncRepository(
    impl: CloudSyncRepositoryImpl,
  ): CloudSyncRepository
}
