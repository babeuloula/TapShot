package fr.babeuloula.tapshot.data.sensor

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.HandlerThread
import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType
import fr.babeuloula.tapshot.domain.port.SensorStream
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject

/**
 * Capteurs d'Android en `Flow` (SPEC §5.3) : accéléromètre et gyroscope à ~200 Hz, proximité en
 * complément. Aucune permission : 200 Hz est le plafond autorisé sans
 * `HIGH_SAMPLING_RATE_SENSORS` depuis Android 12.
 *
 * Les capteurs ne sont enregistrés que pendant la collecte, et désenregistrés dans `awaitClose`
 * quoi qu'il arrive (annulation, erreur) : écran éteint, aucun capteur, aucune consommation.
 * Les événements arrivent sur un fil dédié, pas sur le fil principal de l'application.
 */
class AndroidSensorStream
    @Inject
    constructor(
        private val sensorManager: SensorManager,
    ) : SensorStream {
        override fun samples(): Flow<SensorSample> =
            callbackFlow {
                val sensors = SensorType.entries.mapNotNull { sensorManager.getDefaultSensor(it.androidType) }
                val proximityMaxRange = sensors.firstOrNull { it.type == Sensor.TYPE_PROXIMITY }?.maximumRange ?: 0f
                val thread = HandlerThread(THREAD_NAME).apply { start() }
                val listener =
                    object : SensorEventListener {
                        override fun onSensorChanged(event: SensorEvent) {
                            sensorSampleOf(event.sensor.type, event.timestamp, event.values, proximityMaxRange)
                                ?.let { trySend(it) }
                        }

                        override fun onAccuracyChanged(
                            sensor: Sensor,
                            accuracy: Int,
                        ) = Unit
                    }
                val handler = Handler(thread.looper)
                sensors.forEach { sensorManager.registerListener(listener, it, SAMPLING_PERIOD_US, handler) }
                awaitClose {
                    sensorManager.unregisterListener(listener)
                    thread.quitSafely()
                }
            }.buffer(SAMPLE_BUFFER, BufferOverflow.DROP_OLDEST)

        override fun availableSensors(): Set<SensorType> =
            SensorType.entries.filter { sensorManager.getDefaultSensor(it.androidType) != null }.toSet()

        internal companion object {
            /** Période demandée : 5 000 µs, soit 200 Hz. */
            const val SAMPLING_PERIOD_US: Int = 5_000

            /**
             * Échantillons gardés si la détection prend du retard : un peu plus d'une seconde à
             * 400 échantillons par seconde ; au-delà, les plus anciens sont perdus plutôt que la mémoire.
             */
            const val SAMPLE_BUFFER: Int = 512

            private const val THREAD_NAME = "TapShotSensors"
        }
    }
