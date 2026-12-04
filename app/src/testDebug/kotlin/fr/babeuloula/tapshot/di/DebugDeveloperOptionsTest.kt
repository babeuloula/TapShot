package fr.babeuloula.tapshot.di

import org.junit.Assert.assertTrue
import org.junit.Test

/** La variante debug montre les outils développeur. */
class DebugDeveloperOptionsTest {
    @Test
    fun `the debug build shows the signal graph`() {
        assertTrue(DeveloperOptionsModule.provideDeveloperOptions().signalGraph)
    }
}
