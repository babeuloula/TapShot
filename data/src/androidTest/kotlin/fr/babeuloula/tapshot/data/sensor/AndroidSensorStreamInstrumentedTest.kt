package fr.babeuloula.tapshot.data.sensor

import android.content.Context
import android.hardware.SensorManager
import android.os.ParcelFileDescriptor
import android.os.Process
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import fr.babeuloula.tapshot.domain.model.SensorType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Vrais capteurs de l'appareil ou de l'émulateur (SPEC §5.3) : des échantillons arrivent pendant la
 * collecte, et `dumpsys sensorservice` ne liste plus aucune connexion du paquet une fois la collecte
 * arrêtée. Les noms sont en lowerCamelCase : le DEX n'accepte les espaces qu'à partir de l'API 30.
 */
@RunWith(AndroidJUnit4::class)
class AndroidSensorStreamInstrumentedTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val stream = AndroidSensorStream(context.getSystemService(SensorManager::class.java))

    @Test
    fun findsTheAccelerometer() {
        assertTrue(SensorType.ACCELEROMETER in stream.availableSensors())
    }

    @Test
    fun receivesAccelerometerSamplesInTimestampOrder() =
        runBlocking {
            val samples =
                withTimeout(TIMEOUT_MS) {
                    stream
                        .samples()
                        .filter { it.type == SensorType.ACCELEROMETER }
                        .take(SAMPLES)
                        .toList()
                }

            assertEquals(SAMPLES, samples.size)
            assertTrue(samples.zipWithNext().all { (a, b) -> b.timestampNanos > a.timestampNanos })
        }

    @Test
    fun releasesTheSensorsWhenTheCollectionStops() =
        runBlocking {
            val job = launch(Dispatchers.Default) { stream.samples().collect {} }
            assertTrue("No sensor connection while collecting", eventually { hasSensorConnection() })

            job.cancel()
            job.join()

            assertTrue(
                "Sensor connection still open after the collection stopped",
                eventually { !hasSensorConnection() },
            )
            assertFalse(hasSensorConnection())
        }

    /**
     * Vrai si `dumpsys sensorservice` liste une connexion active ouverte par ce processus. Chaque
     * connexion y figure sur une ligne « écouteur | WakeLockRefCount n | uid n | … ».
     */
    private fun hasSensorConnection(): Boolean {
        val owner = "| uid ${Process.myUid()} |"
        return shell("dumpsys sensorservice").lineSequence().any { "WakeLockRefCount" in it && owner in it }
    }

    private fun shell(command: String): String {
        val descriptor = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().use { it.readText() }
    }

    private fun eventually(condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + TIMEOUT_MS
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return true
            Thread.sleep(POLL_MS)
        }
        return false
    }

    private companion object {
        const val SAMPLES = 50
        const val TIMEOUT_MS = 5_000L
        const val POLL_MS = 100L
    }
}
