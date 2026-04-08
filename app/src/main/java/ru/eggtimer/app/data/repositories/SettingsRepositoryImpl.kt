package ru.eggtimer.app.data.repositories

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import ru.eggtimer.app.domain.models.BoilPreset
import ru.eggtimer.app.domain.models.EggSize
import ru.eggtimer.app.domain.models.EggTemperature
import ru.eggtimer.app.domain.models.HistoryItem
import ru.eggtimer.app.domain.repositories.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepositoryImpl @Inject constructor(
    private val context: Context
) : SettingsRepository {

    companion object {
        val SIZE_KEY = stringPreferencesKey("size")
        val TEMP_KEY = stringPreferencesKey("temperature")
        val THEME_KEY = stringPreferencesKey("theme")
        val SOUND_KEY = stringPreferencesKey("sound_enabled")
        val HISTORY_KEY = stringPreferencesKey("history")
        val PRESET_KEY = stringPreferencesKey("preset")
    }

    override val selectedSize: Flow<EggSize> = context.dataStore.data.map {
        val name = it[SIZE_KEY] ?: EggSize.C1.name
        try { EggSize.valueOf(name) } catch (e: Exception) { EggSize.C1 }
    }

    override val selectedTemperature: Flow<EggTemperature> = context.dataStore.data.map {
        val name = it[TEMP_KEY] ?: EggTemperature.FRIDGE.name
        try { EggTemperature.valueOf(name) } catch (e: Exception) { EggTemperature.FRIDGE }
    }

    override val selectedTheme: Flow<String> = context.dataStore.data.map {
        it[THEME_KEY] ?: "system"
    }

    override val isSoundEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[SOUND_KEY]?.toBoolean() ?: true
    }

    override val history: Flow<List<HistoryItem>> = context.dataStore.data.map {
        val json = it[HISTORY_KEY] ?: "[]"
        try {
            Json.decodeFromString<List<HistoryItem>>(json)
        } catch (e: Exception) {
            emptyList()
        }
    }

    override val selectedPreset: Flow<BoilPreset> = context.dataStore.data.map {
        val name = it[PRESET_KEY] ?: BoilPreset.MEDIUM_SOFT.name
        try { BoilPreset.valueOf(name) } catch (e: Exception) { BoilPreset.MEDIUM_SOFT }
    }

    override suspend fun setSize(size: EggSize) {
        context.dataStore.edit { it[SIZE_KEY] = size.name }
    }

    override suspend fun setTemperature(temperature: EggTemperature) {
        context.dataStore.edit { it[TEMP_KEY] = temperature.name }
    }

    override suspend fun setTheme(theme: String) {
        context.dataStore.edit { it[THEME_KEY] = theme }
    }

    override suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[SOUND_KEY] = enabled.toString() }
    }

    override suspend fun setPreset(preset: BoilPreset) {
        context.dataStore.edit { it[PRESET_KEY] = preset.name }
    }

    override suspend fun addHistoryItem(item: HistoryItem) {
        context.dataStore.edit { prefs ->
            val json = prefs[HISTORY_KEY] ?: "[]"
            val currentList = try {
                Json.decodeFromString<List<HistoryItem>>(json)
            } catch (e: Exception) { emptyList() }
            val newList = (listOf(item) + currentList).take(10)
            prefs[HISTORY_KEY] = Json.encodeToString(newList)
        }
    }

    override suspend fun clearHistory() {
        context.dataStore.edit { it.remove(HISTORY_KEY) }
    }
}
