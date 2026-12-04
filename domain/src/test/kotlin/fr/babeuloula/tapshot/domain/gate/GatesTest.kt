package fr.babeuloula.tapshot.domain.gate

import fr.babeuloula.tapshot.domain.model.DeviceState
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.Posture
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Chaque garde-fou ne bloque que dans sa situation (SPEC §3.5). */
class GatesTest {
    private val calm =
        GateContext(
            DeviceState(isInCall = false, isLocked = false),
            Posture(proximityNear = false, isLyingFlat = false),
        )

    @Test
    fun `the call gate blocks during a call or a ringing phone only`() {
        assertTrue(InCallGate().blocks(calm.copy(device = calm.device.copy(isInCall = true))))
        assertFalse(InCallGate().blocks(calm))
    }

    @Test
    fun `the pocket gate blocks when the proximity sensor is covered`() {
        assertTrue(PocketGate().blocks(calm.copy(posture = calm.posture.copy(proximityNear = true))))
        assertFalse(PocketGate().blocks(calm))
    }

    @Test
    fun `the pocket gate never blocks without proximity sensor`() {
        assertFalse(PocketGate().blocks(calm.copy(posture = calm.posture.copy(proximityNear = null))))
    }

    @Test
    fun `the flat gate blocks a phone lying flat and still`() {
        assertTrue(FlatGate().blocks(calm.copy(posture = calm.posture.copy(isLyingFlat = true))))
        assertFalse(FlatGate().blocks(calm))
    }

    @Test
    fun `the lock screen gate blocks on the lock screen only`() {
        assertTrue(LockScreenGate().blocks(calm.copy(device = calm.device.copy(isLocked = true))))
        assertFalse(LockScreenGate().blocks(calm))
    }

    @Test
    fun `there is exactly one gate per gate id`() {
        assertEquals(GateId.entries.toSet(), allGates().map { it.id }.toSet())
        assertEquals(GateId.entries.size, allGates().size)
    }
}
