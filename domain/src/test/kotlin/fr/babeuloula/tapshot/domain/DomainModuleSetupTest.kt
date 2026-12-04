package fr.babeuloula.tapshot.domain

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/**
 * Garde-fou du squelette : le module domaine doit rester du Kotlin JVM pur (SPEC §5.1).
 * Le test d'architecture complet arrive avec TS-6.
 */
class DomainModuleSetupTest {
    @Test
    fun `android framework is not on the domain classpath`() {
        assertThrows<ClassNotFoundException> {
            Class.forName("android.content.Context")
        }
    }
}
