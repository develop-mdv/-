package com.example.eggtimer.domain.models

sealed class TimerState {
    object Idle : TimerState()
    data class Running(val timeRemainingSeconds: Int, val totalTimeSeconds: Int) : TimerState()
    data class Paused(val timeRemainingSeconds: Int, val totalTimeSeconds: Int) : TimerState()
    object Finished : TimerState()
}
