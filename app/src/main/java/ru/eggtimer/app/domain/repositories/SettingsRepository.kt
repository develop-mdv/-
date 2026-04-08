package ru.eggtimer.app.domain.repositories

import ru.eggtimer.app.domain.models.BoilPreset
import ru.eggtimer.app.domain.models.EggSize
import ru.eggtimer.app.domain.models.EggTemperature
import ru.eggtimer.app.domain.models.HistoryItem
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val selectedSize: Flow<EggSize>
    val selectedTemperature: Flow<EggTemperature>
    val selectedTheme: Flow<String> // "system", "light", "dark"
    val isSoundEnabled: Flow<Boolean>
    val history: Flow<List<HistoryItem>>
    val selectedPreset: Flow<BoilPreset>

    suspend fun setSize(size: EggSize)
    suspend fun setTemperature(temperature: EggTemperature)
    suspend fun setTheme(theme: String)
    suspend fun setSoundEnabled(enabled: Boolean)
    suspend fun setPreset(preset: BoilPreset)
    suspend fun addHistoryItem(item: HistoryItem)
    suspend fun clearHistory()
}
