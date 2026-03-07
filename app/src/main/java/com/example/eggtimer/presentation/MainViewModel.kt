package com.example.eggtimer.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eggtimer.domain.models.BoilPreset
import com.example.eggtimer.domain.models.EggSize
import com.example.eggtimer.domain.models.EggTemperature
import com.example.eggtimer.domain.models.HistoryItem
import com.example.eggtimer.domain.models.TimerState
import com.example.eggtimer.domain.repositories.SettingsRepository
import com.example.eggtimer.domain.repositories.TimerManager
import com.example.eggtimer.domain.usecases.CalculateBoilTimeUseCase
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

    fun toggleSound(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSoundEnabled(enabled) }
    }

    fun calculateTime(preset: BoilPreset, size: EggSize, temp: EggTemperature): Int {
        return calculateBoilTimeUseCase(preset, size, temp)
    }
}
