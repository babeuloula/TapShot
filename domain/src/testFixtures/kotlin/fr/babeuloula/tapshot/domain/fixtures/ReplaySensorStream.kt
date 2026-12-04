package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType
import fr.babeuloula.tapshot.domain.port.SensorStream
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration.Companion.nanoseconds

/**
 * Source de capteurs qui rejoue des échantillons enregistrés (SPEC §5.6, §10), au rythme de leurs
 * horodatages : branchée à la place des vrais capteurs en debug, elle fait passer une trace dans la
 * vraie détection sur l'appareil. Une fois la trace rejouée, la source reste ouverte, muette, comme
 * des capteurs qui ne mesurent plus rien.
 *
 * @param samples échantillons à rejouer, dans l'ordre.
 * @param realTime faux pour tout envoyer d'un coup (tests).
 */
class ReplaySensorStream(
    private val samples: List<SensorSample>,
    private val realTime: Boolean = true,
) : SensorStream {
    override fun samples(): Flow<SensorSample> =
        flow {
            var previous = samples.firstOrNull()?.timestampNanos
            samples.forEach { sample ->
                if (realTime &&
                    previous != null
                ) {
                    delay((sample.timestampNanos - previous).coerceAtLeast(0L).nanoseconds)
                }
                previous = sample.timestampNanos
                emit(sample)
            }
            awaitCancellation()
        }

    override fun availableSensors(): Set<SensorType> = samples.map { it.type }.toSet()
}
