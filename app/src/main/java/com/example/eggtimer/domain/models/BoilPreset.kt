package com.example.eggtimer.domain.models

import androidx.annotation.StringRes
import com.example.eggtimer.R

enum class BoilPreset(
    @StringRes val titleResId: Int,
    val imageStep: Int
) {
    RAW(R.string.preset_raw, 0),
    VERY_SOFT(R.string.preset_very_soft, 1),
    SOFT(R.string.preset_soft, 2),
    MEDIUM_SOFT(R.string.preset_medium_soft, 3),
    MEDIUM(R.string.preset_medium, 4),
    MEDIUM_HARD(R.string.preset_medium_hard, 5),
    HARD_SOFT(R.string.preset_hard_soft, 6),
    HARD(R.string.preset_hard, 7),
    OVERCOOKED(R.string.preset_overcooked, 8)
}
