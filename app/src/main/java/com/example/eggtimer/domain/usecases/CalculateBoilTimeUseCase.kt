package com.example.eggtimer.domain.usecases

import com.example.eggtimer.domain.models.BoilPreset
import com.example.eggtimer.domain.models.EggSize
import com.example.eggtimer.domain.models.EggTemperature
import javax.inject.Inject

class CalculateBoilTimeUseCase @Inject constructor() {

    private data class Anchors(val soft: Int, val mediumSoft: Int, val hard: Int)

    private val anchorsMap = mapOf(
        Pair(EggTemperature.FRIDGE, EggSize.CB) to Anchors(380, 450, 740),
        Pair(EggTemperature.FRIDGE, EggSize.C0) to Anchors(340, 410, 690),
        Pair(EggTemperature.FRIDGE, EggSize.C1) to Anchors(320, 380, 640),
        Pair(EggTemperature.FRIDGE, EggSize.C2) to Anchors(280, 340, 580),
        Pair(EggTemperature.FRIDGE, EggSize.C3) to Anchors(240, 300, 530),

        Pair(EggTemperature.ROOM, EggSize.CB) to Anchors(300, 370, 660),
        Pair(EggTemperature.ROOM, EggSize.C0) to Anchors(270, 340, 620),
        Pair(EggTemperature.ROOM, EggSize.C1) to Anchors(250, 310, 570),
        Pair(EggTemperature.ROOM, EggSize.C2) to Anchors(220, 280, 520),
        Pair(EggTemperature.ROOM, EggSize.C3) to Anchors(190, 250, 490)
    )

    operator fun invoke(
        preset: BoilPreset,
        size: EggSize,
        temperature: EggTemperature
    ): Int {
        if (preset == BoilPreset.RAW) return 0
        
        val anchors = anchorsMap[Pair(temperature, size)] ?: return 0
        
        val diffSoftMedSoft = anchors.mediumSoft - anchors.soft
        val diffMedSoftHard = anchors.hard - anchors.mediumSoft
        
        return when (preset) {
            BoilPreset.RAW -> 0
            BoilPreset.VERY_SOFT -> maxOf(0, anchors.soft - diffSoftMedSoft)
            BoilPreset.SOFT -> anchors.soft
            BoilPreset.MEDIUM_SOFT -> anchors.mediumSoft
            BoilPreset.MEDIUM -> anchors.mediumSoft + (diffMedSoftHard * 0.25).toInt()
            BoilPreset.MEDIUM_HARD -> anchors.mediumSoft + (diffMedSoftHard * 0.5).toInt()
            BoilPreset.HARD_SOFT -> anchors.mediumSoft + (diffMedSoftHard * 0.75).toInt()
            BoilPreset.HARD -> anchors.hard
            BoilPreset.OVERCOOKED -> anchors.hard + 120
        }
    }
}
