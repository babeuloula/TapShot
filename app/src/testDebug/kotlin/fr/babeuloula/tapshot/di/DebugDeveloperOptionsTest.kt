package fr.babeuloula.tapshot.di

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** La variante debug montre les outils développeur. */
class DebugDeveloperOptionsTest {
    @Test
    fun `the debug build shows the signal graph`() {
        assertTrue(DeveloperOptionsModule.provideDeveloperOptions().signalGraph)
    }

    @Test
    fun `the debug build links to the trace recorder`() {
        assertEquals(
            "fr.babeuloula.tapshot.debug.trace.TraceRecorderActivity",
            DeveloperOptionsModule.provideDeveloperOptions().developerTools,
        )
    }
}
