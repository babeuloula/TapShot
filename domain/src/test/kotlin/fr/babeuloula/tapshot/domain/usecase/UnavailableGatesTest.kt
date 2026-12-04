package fr.babeuloula.tapshot.domain.usecase

import fr.babeuloula.tapshot.domain.fixtures.FakeSensorStream
import fr.babeuloula.tapshot.domain.gate.allGates
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.SensorType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class UnavailableGatesTest {
    @Test
    fun `every gate is available on a phone with all its sensors`() {
        assertEquals(emptySet<GateId>(), UnavailableGates(allGates(), FakeSensorStream())())
    }

    @Test
    fun `the pocket gate is unavailable without a proximity sensor`() {
        val sensors = FakeSensorStream(sensors = setOf(SensorType.ACCELEROMETER, SensorType.GYROSCOPE))

        assertEquals(setOf(GateId.POCKET), UnavailableGates(allGates(), sensors)())
    }

    @Test
    fun `the flat gate stays available without a gyroscope`() {
        val sensors = FakeSensorStream(sensors = setOf(SensorType.ACCELEROMETER, SensorType.PROXIMITY))

        assertEquals(emptySet<GateId>(), UnavailableGates(allGates(), sensors)())
    }
}
