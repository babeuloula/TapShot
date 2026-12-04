package fr.babeuloula.tapshot.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.test.core.app.ApplicationProvider
import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.SensorBuilder
import org.robolectric.shadows.SensorEventBuilder
import org.robolectric.shadows.ShadowSensorManager

/**
 * Enregistrement et désenregistrement des capteurs sous Robolectric, dont le `SensorManager` garde
 * la liste de ses écouteurs. La réception de vrais échantillons est vérifiée sur émulateur
 * (`AndroidSensorStreamInstrumentedTest`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AndroidSensorStreamTest {
    private val sensorManager =
        ApplicationProvider.getApplicationContext<Context>().getSystemService(SensorManager::class.java)
    private val shadow: ShadowSensorManager = shadowOf(sensorManager)

    @Test
    fun `lists the sensors present on the device`() {
        install(Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_PROXIMITY)

        assertEquals(
            setOf(SensorType.ACCELEROMETER, SensorType.PROXIMITY),
            AndroidSensorStream(sensorManager).availableSensors(),
        )
    }

    @Test
    fun `listens only while collected, then unregisters`() =
        runTest {
            install(Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GYROSCOPE)
            val job =
                launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { AndroidSensorStream(sensorManager).samples().collect {} }

            assertTrue(shadow.listeners.isNotEmpty())
            job.cancel()
            job.join()

            assertTrue(shadow.listeners.isEmpty())
        }

    @Test
    fun `delivers the events of the sensors as domain samples`() =
        runTest {
            val accelerometer = install(Sensor.TYPE_ACCELEROMETER).single()
            val received =
                async(UnconfinedTestDispatcher(testScheduler)) { AndroidSensorStream(sensorManager).samples().first() }
            val event =
                SensorEventBuilder
                    .newBuilder(accelerometer, floatArrayOf(0f, 0f, 9.81f))
                    .setTimestamp(123L)
                    .build()

            shadow.sendSensorEventToListeners(event)

            assertEquals(SensorSample(SensorType.ACCELEROMETER, 123L, 0f, 0f, 9.81f), received.await())
        }

    private fun install(vararg types: Int): List<Sensor> =
        types.map { type ->
            SensorBuilder
                .newBuilder()
                .setType(type)
                .build()
                .also { shadow.addSensor(it) }
        }
}
