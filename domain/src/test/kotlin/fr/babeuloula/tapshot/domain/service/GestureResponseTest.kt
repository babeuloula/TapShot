package fr.babeuloula.tapshot.domain.service

import fr.babeuloula.tapshot.domain.fixtures.FakeTestMode
import fr.babeuloula.tapshot.domain.fixtures.FeedbackLog
import fr.babeuloula.tapshot.domain.fixtures.RecordingGestureAction
import fr.babeuloula.tapshot.domain.fixtures.RecordingHapticFeedback
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GestureResponseTest {
    private val log = FeedbackLog()
    private val action = RecordingGestureAction(log)
    private val testMode = FakeTestMode()
    private val response = GestureResponse(RecordingHapticFeedback(log), action, testMode)

    @Test
    fun `vibrates then takes the action`() =
        runTest {
            assertTrue(response.respond(withVibration = true))
            assertEquals(listOf(FeedbackLog.VIBRATION, FeedbackLog.ACTION), log.calls)
        }

    @Test
    fun `takes the action alone when the vibration is off`() =
        runTest {
            response.respond(withVibration = false)

            assertEquals(listOf(FeedbackLog.ACTION), log.calls)
        }

    @Test
    fun `reports an action refused by the system`() =
        runTest {
            action.result = false

            assertFalse(response.respond(withVibration = true))
        }

    @Test
    fun `does not respond in test mode`() =
        runTest {
            testMode.enter()

            assertFalse(response.respond(withVibration = true))
            assertEquals(emptyList<String>(), log.calls)

            testMode.leave()
            assertTrue(response.respond(withVibration = true))
        }
}
