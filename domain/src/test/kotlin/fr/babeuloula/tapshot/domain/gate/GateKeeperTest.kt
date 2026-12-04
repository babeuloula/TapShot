package fr.babeuloula.tapshot.domain.gate

import fr.babeuloula.tapshot.domain.fixtures.FakeDeviceStateProvider
import fr.babeuloula.tapshot.domain.fixtures.FakeGestureGate
import fr.babeuloula.tapshot.domain.model.DeviceState
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.Posture
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class GateKeeperTest {
    private val deviceState = FakeDeviceStateProvider(DeviceState(isInCall = true, isLocked = false))
    private val inCall = FakeGestureGate(GateId.IN_CALL)
    private val flat = FakeGestureGate(GateId.FLAT)
    private val keeper = GateKeeper(setOf(flat, inCall), deviceState)

    @Test
    fun `lets the gesture through when no gate blocks`() {
        assertNull(keeper.blockingGate(GateId.entries.toSet(), Posture.UNKNOWN))
    }

    @Test
    fun `reports the first blocking gate, in the order of the gate ids`() {
        inCall.blocking = true
        flat.blocking = true

        assertEquals(GateId.IN_CALL, keeper.blockingGate(GateId.entries.toSet(), Posture.UNKNOWN))
    }

    @Test
    fun `ignores the gates disabled in the settings`() {
        inCall.blocking = true

        assertNull(keeper.blockingGate(setOf(GateId.FLAT), Posture.UNKNOWN))
        assertEquals(0, inCall.contexts.size)
    }

    @Test
    fun `gives the gates the device state and the posture of the moment`() {
        val posture = Posture(proximityNear = true, isLyingFlat = false)
        keeper.blockingGate(setOf(GateId.IN_CALL), posture)

        assertEquals(GateContext(DeviceState(isInCall = true, isLocked = false), posture), inCall.contexts.single())
    }

    @Test
    fun `does not read the device state when every gate is disabled`() {
        assertNull(keeper.blockingGate(emptySet(), Posture.UNKNOWN))
        assertEquals(0, deviceState.reads)
    }
}
