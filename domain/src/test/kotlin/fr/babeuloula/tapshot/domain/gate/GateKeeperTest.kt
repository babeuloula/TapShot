package fr.babeuloula.tapshot.domain.gate

import fr.babeuloula.tapshot.domain.fixtures.FakeDeviceStateProvider
import fr.babeuloula.tapshot.domain.fixtures.FakeGestureGate
import fr.babeuloula.tapshot.domain.model.DeviceState
import fr.babeuloula.tapshot.domain.model.GateId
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
        assertNull(keeper.blockingGate(GateId.entries.toSet()))
    }

    @Test
    fun `reports the first blocking gate, in the order of the gate ids`() {
        inCall.blocking = true
        flat.blocking = true

        assertEquals(GateId.IN_CALL, keeper.blockingGate(GateId.entries.toSet()))
    }

    @Test
    fun `ignores the gates disabled in the settings`() {
        inCall.blocking = true

        assertNull(keeper.blockingGate(setOf(GateId.FLAT)))
        assertEquals(0, inCall.contexts.size)
    }

    @Test
    fun `gives the gates the device state of the moment`() {
        keeper.blockingGate(setOf(GateId.IN_CALL))

        assertEquals(DeviceState(isInCall = true, isLocked = false), inCall.contexts.single().device)
    }

    @Test
    fun `does not read the device state when every gate is disabled`() {
        assertNull(keeper.blockingGate(emptySet()))
        assertEquals(0, deviceState.reads)
    }
}
