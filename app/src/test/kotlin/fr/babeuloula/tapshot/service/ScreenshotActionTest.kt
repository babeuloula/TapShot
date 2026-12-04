package fr.babeuloula.tapshot.service

import android.accessibilityservice.AccessibilityService
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Capture d'écran demandée au service connecté ; un échec ne lève jamais (SPEC §3.6). */
@RunWith(RobolectricTestRunner::class)
class ScreenshotActionTest {
    private val connection = AccessibilityConnection()
    private val action = ScreenshotAction(connection)

    @Test
    fun `asks the connected service for a screenshot`() =
        runTest {
            val requested = mutableListOf<Int>()
            connection.attach {
                requested += it
                true
            }

            assertTrue(action.perform())
            assertEquals(listOf(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT), requested)
        }

    @Test
    fun `reports a screenshot refused by the system, such as on a secure screen`() =
        runTest {
            connection.attach { false }

            assertFalse(action.perform())
        }

    @Test
    fun `does nothing without a connected service`() =
        runTest {
            assertFalse(action.perform())
        }

    @Test
    fun `the connection forgets the service once detached`() {
        connection.attach { true }
        assertTrue(connection.isAttached)

        connection.detach()

        assertFalse(connection.isAttached)
        assertEquals(null, connection.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT))
    }
}
