package com.alad.app.core.text

import org.junit.Assert.assertTrue
import org.junit.Test

class QualityModeInstructionsTest {
    @Test fun fastModeRequestsImmediatePartialTranslation() {
        assertTrue(QualityModeInstructions.forMode("FAST").contains("minimal waiting"))
    }

    @Test fun accurateModeAvoidsGuessing() {
        assertTrue(QualityModeInstructions.forMode("ACCURATE").contains("do not guess"))
    }

    @Test fun autoModeBalancesSpeedAndAccuracy() {
        val instruction = QualityModeInstructions.forMode("AUTO")
        assertTrue(instruction.contains("prioritize speed"))
        assertTrue(instruction.contains("accurate meaning"))
    }
}
