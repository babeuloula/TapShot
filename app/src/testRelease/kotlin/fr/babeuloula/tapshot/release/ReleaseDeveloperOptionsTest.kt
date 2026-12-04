package fr.babeuloula.tapshot.release

import fr.babeuloula.tapshot.di.DeveloperOptionsModule
import org.junit.Assert.assertFalse
import org.junit.Test

/** La release ne montre aucun outil développeur. */
class ReleaseDeveloperOptionsTest {
    @Test
    fun `the release shows no signal graph`() {
        assertFalse(DeveloperOptionsModule.provideDeveloperOptions().signalGraph)
    }
}
