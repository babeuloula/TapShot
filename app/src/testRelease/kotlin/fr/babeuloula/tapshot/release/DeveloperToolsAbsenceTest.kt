package fr.babeuloula.tapshot.release

import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * Les outils développeur n'existent pas dans la release (SPEC §10). Le format des traces, emprunté
 * aux fixtures de test du domaine, n'y est que par `debugImplementation` ; il ne se vérifie pas ici,
 * car le classpath des tests (release compris) contient ces fixtures.
 */
class DeveloperToolsAbsenceTest {
    @Test
    fun `the trace recorder is not in the release`() {
        listOf(
            "fr.babeuloula.tapshot.debug.trace.TraceRecorderActivity",
            "fr.babeuloula.tapshot.debug.trace.TraceRecorderViewModel",
            "fr.babeuloula.tapshot.debug.trace.TraceFileStore",
            "fr.babeuloula.tapshot.di.DeveloperToolsModule",
            "fr.babeuloula.tapshot.debug.replay.SwitchableSensorStream",
        ).forEach { className ->
            assertThrows(className, ClassNotFoundException::class.java) { Class.forName(className) }
        }
    }
}
