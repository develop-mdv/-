package com.example.eggtimer.domain.repositories

import com.example.eggtimer.domain.models.EggSize
import com.example.eggtimer.domain.models.EggTemperature
import com.example.eggtimer.domain.models.HistoryItem
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val selectedSize: Flow<EggSize>
    val selectedTemperature: Flow<EggTemperature>
    val selectedTheme: Flow<String> // "system", "light", "dark"
    val isSoundEnabled: Flow<Boolean>
    val history: Flow<List<HistoryItem>>

    suspend fun setSize(size: EggSize)
    suspend fun setTemperature(temperature: EggTemperature)
    suspend fun setTheme(theme: String)
    suspend fun setSoundEnabled(enabled: Boolean)
    suspend fun addHistoryItem(item: HistoryItem)
    suspend fun clearHistory()
}
