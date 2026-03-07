package com.example.eggtimer.di

import android.content.Context
import com.example.eggtimer.data.repositories.SettingsRepositoryImpl
import com.example.eggtimer.data.repositories.TimerManagerImpl
import com.example.eggtimer.domain.repositories.SettingsRepository
import com.example.eggtimer.domain.repositories.TimerManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideSettingsRepository(
        @ApplicationContext context: Context
    ): SettingsRepository {
        return SettingsRepositoryImpl(context)
    }

    @Provides
    @Singleton
    fun provideTimerManager(): TimerManager {
        return TimerManagerImpl()
    }
}
