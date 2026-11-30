package com.example.di

import android.content.Context
import com.example.data.BacktestRepository
import com.example.data.backup.BackupManager
import com.example.data.local.BacktestDatabase
import com.example.data.local.UserPreferencesStore
import com.example.media.MediaStoreHelper
import com.example.media.VoiceAudioManager
import com.example.security.BiometricLockManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class LiveDb

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    @LiveDb
    fun provideLiveDatabase(@ApplicationContext context: Context): BacktestDatabase =
        BacktestDatabase.getLiveInstance(context)

    @Provides
    @Singleton
    fun provideUserPreferencesStore(@ApplicationContext context: Context): UserPreferencesStore =
        UserPreferencesStore(context)

    @Provides
    @Singleton
    fun provideMediaStoreHelper(@ApplicationContext context: Context): MediaStoreHelper =
        MediaStoreHelper(context)

    @Provides
    @Singleton
    fun provideVoiceAudioManager(
        @ApplicationContext context: Context,
        mediaStoreHelper: MediaStoreHelper
    ): VoiceAudioManager = VoiceAudioManager(context, mediaStoreHelper)

    @Provides
    @Singleton
    fun provideBiometricLockManager(@ApplicationContext context: Context): BiometricLockManager =
        BiometricLockManager(context)

    @Provides
    @Singleton
    fun provideBackupManager(
        @ApplicationContext context: Context,
        @LiveDb liveDb: BacktestDatabase,
        mediaStoreHelper: MediaStoreHelper,
        userPreferencesStore: UserPreferencesStore
    ): BackupManager = BackupManager(context, liveDb, mediaStoreHelper, userPreferencesStore)

    @Provides
    @Singleton
    fun provideBacktestRepository(
        @LiveDb liveDb: BacktestDatabase,
        mediaStoreHelper: MediaStoreHelper,
        prefs: UserPreferencesStore
    ): BacktestRepository = BacktestRepository(liveDb, mediaStoreHelper, prefs)
}
