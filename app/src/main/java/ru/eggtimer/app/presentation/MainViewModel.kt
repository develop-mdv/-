package ru.eggtimer.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ru.eggtimer.app.domain.models.BoilPreset
import ru.eggtimer.app.domain.models.EggSize
import ru.eggtimer.app.domain.models.EggTemperature
import ru.eggtimer.app.domain.models.HistoryItem
import ru.eggtimer.app.domain.models.TimerState
import ru.eggtimer.app.domain.repositories.SettingsRepository
import ru.eggtimer.app.domain.repositories.TimerManager
import ru.eggtimer.app.domain.usecases.CalculateBoilTimeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val timerManager: TimerManager,
    private val calculateBoilTimeUseCase: CalculateBoilTimeUseCase
) : ViewModel() {

    val selectedSize = settingsRepository.selectedSize.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EggSize.C1)
    val selectedTemperature = settingsRepository.selectedTemperature.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EggTemperature.FRIDGE)
    val isSoundEnabled = settingsRepository.isSoundEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val selectedPreset = settingsRepository.selectedPreset.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BoilPreset.MEDIUM_SOFT)
    
    val timerState: StateFlow<TimerState> = timerManager.timerState
    val currentPreset: StateFlow<BoilPreset?> = timerManager.currentPreset

    fun startTimer(preset: BoilPreset) {
        val size = selectedSize.value
        val temp = selectedTemperature.value
        val timeSeconds = calculateBoilTimeUseCase(preset, size, temp)
        
        timerManager.startTimer(preset, size, temp, timeSeconds)
        
        // Save to history
        viewModelScope.launch {
            settingsRepository.addHistoryItem(
                HistoryItem(
                    id = System.currentTimeMillis(),
                    presetNameRes = preset.titleResId,
                    size = size,
                    temperature = temp,
                    finalTimeSeconds = timeSeconds
                )
            )
        }
    }

    fun pauseTimer() = timerManager.pauseTimer()
    fun resumeTimer() = timerManager.resumeTimer()
    fun resetTimer() = timerManager.resetTimer()
    fun add30Seconds() = timerManager.addTime(30)
    fun minus30Seconds() = timerManager.addTime(-30)
    
    fun setSize(size: EggSize) {
        viewModelScope.launch { settingsRepository.setSize(size) }
    }
    
    fun setTemperature(temp: EggTemperature) {
        viewModelScope.launch { settingsRepository.setTemperature(temp) }
    }

    fun setPreset(preset: BoilPreset) {
        viewModelScope.launch { settingsRepository.setPreset(preset) }
    }

    fun toggleSound(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSoundEnabled(enabled) }
    }

    fun calculateTime(preset: BoilPreset, size: EggSize, temp: EggTemperature): Int {
        return calculateBoilTimeUseCase(preset, size, temp)
    }
}
