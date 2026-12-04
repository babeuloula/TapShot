package fr.babeuloula.tapshot.domain.usecase

import fr.babeuloula.tapshot.domain.fixtures.FakeTestMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HoldTestModeTest {
    private val testMode = FakeTestMode()
    private val holdTestMode = HoldTestMode(testMode)

    @Test
    fun `holds the test mode until cancelled`() =
        runTest {
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { holdTestMode() }
            assertEquals(1, testMode.holders.value)

            job.cancel()

            assertEquals(0, testMode.holders.value)
        }

    @Test
    fun `two holders keep the test mode until both are gone`() =
        runTest {
            val first = launch(UnconfinedTestDispatcher(testScheduler)) { holdTestMode() }
            val second = launch(UnconfinedTestDispatcher(testScheduler)) { holdTestMode() }

            first.cancel()
            assertEquals(1, testMode.holders.value)
            second.cancel()
            assertEquals(0, testMode.holders.value)
        }
}
