package fr.babeuloula.tapshot.data

import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * Vérifie que le module données est bien une bibliothèque Android : il doit voir le framework
 * pour implémenter les capteurs, DataStore et l'état de l'appareil (SPEC §5.3).
 */
class DataModuleSetupTest {
    @Test
    fun `android framework is on the data classpath`() {
        assertNotNull(Class.forName("android.hardware.SensorManager"))
    }
}
