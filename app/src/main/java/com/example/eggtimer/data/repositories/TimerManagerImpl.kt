package com.example.eggtimer.data.repositories

import com.example.eggtimer.domain.models.BoilPreset
import com.example.eggtimer.domain.models.EggSize
import com.example.eggtimer.domain.models.EggTemperature
import com.example.eggtimer.domain.models.TimerState
import com.example.eggtimer.domain.repositories.TimerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TimerManagerImpl @Inject constructor() : TimerManager {

    private val scope = CoroutineScope(Dispatchers.Main)
    private var timerJob: Job? = null

    private val _timerState = MutableStateFlow<TimerState>(TimerState.Idle)
    override val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private val _currentPreset = MutableStateFlow<BoilPreset?>(null)
    override val currentPreset: StateFlow<BoilPreset?> = _currentPreset.asStateFlow()

    private val _currentSize = MutableStateFlow<EggSize?>(null)
    override val currentSize: StateFlow<EggSize?> = _currentSize.asStateFlow()

    private val _currentTemperature = MutableStateFlow<EggTemperature?>(null)
    override val currentTemperature: StateFlow<EggTemperature?> = _currentTemperature.asStateFlow()

    override fun startTimer(preset: BoilPreset, size: EggSize, temperature: EggTemperature, calculatedTimeSeconds: Int) {
        _currentPreset.value = preset
        _currentSize.value = size
        _currentTemperature.value = temperature
        
        _timerState.value = TimerState.Running(
            timeRemainingSeconds = calculatedTimeSeconds,
            totalTimeSeconds = calculatedTimeSeconds
        )
        startCoroutineTimer()
    }

    override fun pauseTimer() {
        timerJob?.cancel()
        val state = _timerState.value
        if (state is TimerState.Running) {
            _timerState.value = TimerState.Paused(state.timeRemainingSeconds, state.totalTimeSeconds)
        }
    }

    override fun resumeTimer() {
        val state = _timerState.value
        if (state is TimerState.Paused) {
            _timerState.value = TimerState.Running(state.timeRemainingSeconds, state.totalTimeSeconds)
            startCoroutineTimer()
        }
    }

    override fun resetTimer() {
        timerJob?.cancel()
        _timerState.value = TimerState.Idle
        _currentPreset.value = null
        _currentSize.value = null
        _currentTemperature.value = null
    }

    override fun addTime(seconds: Int) {
        val state = _timerState.value
        if (state is TimerState.Running) {
            val newTotal = state.totalTimeSeconds + seconds
            var newRemaining = state.timeRemainingSeconds + seconds
            if (newRemaining < 0) newRemaining = 0
            
            _timerState.value = TimerState.Running(newRemaining, newTotal)
        } else if (state is TimerState.Paused) {
            val newTotal = state.totalTimeSeconds + seconds
            var newRemaining = state.timeRemainingSeconds + seconds
            if (newRemaining < 0) newRemaining = 0
            
            _timerState.value = TimerState.Paused(newRemaining, newTotal)
        }
    }

    private fun startCoroutineTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (true) {
                delay(1000)
                val state = _timerState.value
                if (state is TimerState.Running) {
                    val newRemaining = state.timeRemainingSeconds - 1
                    if (newRemaining <= 0) {
                        _timerState.value = TimerState.Finished
                        break
                    } else {
                        _timerState.value = TimerState.Running(newRemaining, state.totalTimeSeconds)
                    }
                } else {
                    break
                }
            }
        }
    }
}
