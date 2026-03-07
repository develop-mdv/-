package com.example.eggtimer.domain.models

import kotlinx.serialization.Serializable

@Serializable
data class HistoryItem(
    val id: Long, // timestamp
    val presetNameRes: Int,
    val size: EggSize,
    val temperature: EggTemperature,
    val finalTimeSeconds: Int
)
