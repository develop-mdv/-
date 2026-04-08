package ru.eggtimer.app.domain.repositories

import ru.eggtimer.app.domain.models.BoilPreset
import ru.eggtimer.app.domain.models.EggSize
import ru.eggtimer.app.domain.models.EggTemperature
import ru.eggtimer.app.domain.models.TimerState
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
