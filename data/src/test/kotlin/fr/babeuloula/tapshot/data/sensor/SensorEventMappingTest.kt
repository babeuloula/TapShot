package fr.babeuloula.tapshot.data.sensor

import android.hardware.Sensor
import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SensorEventMappingTest {
    @Test
    fun `keeps the three axes and the timestamp of the accelerometer and the gyroscope`() {
        assertEquals(
            SensorSample(SensorType.ACCELEROMETER, 42L, 0.1f, 9.7f, 1.2f),
            sensorSampleOf(Sensor.TYPE_ACCELEROMETER, 42L, floatArrayOf(0.1f, 9.7f, 1.2f), proximityMaxRange = 5f),
        )
        assertEquals(
            SensorSample(SensorType.GYROSCOPE, 43L, 0.01f, -0.02f, 0.03f),
            sensorSampleOf(Sensor.TYPE_GYROSCOPE, 43L, floatArrayOf(0.01f, -0.02f, 0.03f), proximityMaxRange = 5f),
        )
    }

    @Test
    fun `turns a proximity distance below the maximum range into near`() {
        val near = sensorSampleOf(Sensor.TYPE_PROXIMITY, 1L, floatArrayOf(0f), proximityMaxRange = 5f)
        val far = sensorSampleOf(Sensor.TYPE_PROXIMITY, 2L, floatArrayOf(5f), proximityMaxRange = 5f)

        assertEquals(SensorSample(SensorType.PROXIMITY, 1L, SensorSample.PROXIMITY_NEAR, 0f, 0f), near)
        assertEquals(SensorSample(SensorType.PROXIMITY, 2L, SensorSample.PROXIMITY_FAR, 0f, 0f), far)
    }

    @Test
    fun `reads a binary proximity sensor whose range is one`() {
        assertEquals(SensorSample.PROXIMITY_NEAR, sensorSampleOf(Sensor.TYPE_PROXIMITY, 1L, floatArrayOf(0f), 1f)?.x)
        assertEquals(SensorSample.PROXIMITY_FAR, sensorSampleOf(Sensor.TYPE_PROXIMITY, 1L, floatArrayOf(1f), 1f)?.x)
    }

    @Test
    fun `ignores the sensors the detection does not use`() {
        assertNull(sensorSampleOf(Sensor.TYPE_LIGHT, 1L, floatArrayOf(120f), proximityMaxRange = 5f))
    }

    @Test
    fun `maps every domain sensor to its android type`() {
        assertEquals(
            listOf(Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GYROSCOPE, Sensor.TYPE_PROXIMITY),
            SensorType.entries.map { it.androidType },
        )
    }
}
