package fr.babeuloula.tapshot.service

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InMemoryTestModeTest {
    private val testMode = InMemoryTestMode()

    @Test
    fun `is active while at least one screen holds it`() =
        runTest {
            assertFalse(testMode.isActive().first())

            testMode.enter()
            testMode.enter()
            testMode.leave()
            assertTrue(testMode.isActive().first())

            testMode.leave()
            assertFalse(testMode.isActive().first())
        }

    @Test
    fun `an extra leave never makes the count negative`() =
        runTest {
            testMode.leave()
            testMode.enter()

            assertTrue(testMode.isActive().first())
        }
}
