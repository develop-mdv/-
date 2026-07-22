package ru.eggtimer.app.presentation.screens

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.eggtimer.app.domain.models.BoilPreset

class BoilPresetSelectionTest {
    @Test
    fun boilPresetSelectionItems_showMediumSoftAsAdditionalChoice() {
        assertEquals(
            listOf(
                BoilPreset.SOFT,
                BoilPreset.MEDIUM_SOFT,
                BoilPreset.MEDIUM,
                BoilPreset.HARD
            ),
            boilPresetSelectionItems
        )
    }
}
