package ru.eggtimer.app.di

import android.content.Context
import ru.eggtimer.app.data.repositories.SettingsRepositoryImpl
import ru.eggtimer.app.data.repositories.TimerManagerImpl
import ru.eggtimer.app.domain.repositories.SettingsRepository
import ru.eggtimer.app.domain.repositories.TimerManager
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
