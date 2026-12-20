package com.loggym.di

import com.loggym.data.backup.auto.*
import com.loggym.domain.backup.auto.AutoBackupController
import com.loggym.domain.backup.auto.AutoBackupStore
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AutoBackupModule {
    @Binds @Singleton abstract fun bindStore(impl: DataStoreAutoBackupStore): AutoBackupStore
    @Binds @Singleton abstract fun bindDocuments(impl: SafDocumentStore): DocumentStore
    @Binds @Singleton abstract fun bindResolver(impl: SafDestinationResolver): DestinationResolver
    @Binds @Singleton abstract fun bindScheduler(impl: WorkManagerAutoBackupScheduler): AutoBackupScheduler
    @Binds @Singleton abstract fun bindController(impl: AutoBackupManager): AutoBackupController
}
