package com.example.eggtimer.domain.repositories

import com.example.eggtimer.domain.models.BoilPreset
import com.example.eggtimer.domain.models.EggSize
import com.example.eggtimer.domain.models.EggTemperature
import com.example.eggtimer.domain.models.TimerState
import kotlinx.coroutines.flow.StateFlow

interface TimerManager {
    val timerState: StateFlow<TimerState>
    val currentPreset: StateFlow<BoilPreset?>
    val currentSize: StateFlow<EggSize?>
    val currentTemperature: StateFlow<EggTemperature?>

    fun startTimer(preset: BoilPreset, size: EggSize, temperature: EggTemperature, calculatedTimeSeconds: Int)
    fun pauseTimer()
    fun resumeTimer()
    fun resetTimer()
    fun addTime(seconds: Int)
}
