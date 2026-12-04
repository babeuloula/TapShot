package fr.babeuloula.tapshot.domain.usecase

import fr.babeuloula.tapshot.domain.fixtures.FakeBatteryOptimizationStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class IsExemptFromBatteryOptimizationTest {
    @Test
    fun `reads the exemption at each call`() {
        val status = FakeBatteryOptimizationStatus(exempt = false)
        val isExempt = IsExemptFromBatteryOptimization(status)

        assertFalse(isExempt())
        status.exempt = true
        assertTrue(isExempt())
        assertEquals(2, status.reads)
    }
}
