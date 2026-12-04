package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.port.SensorStream
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * Capteurs simulés : le test envoie des échantillons ([send]) à qui les écoute, et sait à tout moment
 * si quelqu'un les écoute ([isListening]), comme un vrai `SensorManager` enregistré ou non.
 */
class FakeSensorStream : SensorStream {
    private val flow = MutableSharedFlow<SensorSample>(extraBufferCapacity = BUFFER)

    /** Vrai tant qu'au moins un collecteur écoute les capteurs. */
    val isListening: Boolean
        get() = flow.subscriptionCount.value > 0

    override fun samples(): Flow<SensorSample> = flow

    /** Envoie [samples] aux collecteurs actuels ; perdus si personne n'écoute, comme sur un téléphone. */
    fun send(samples: List<SensorSample>) {
        samples.forEach { check(flow.tryEmit(it)) { "Sensor buffer overflow" } }
    }

    private companion object {
        /** Plus d'une minute d'échantillons à 400 par seconde. */
        const val BUFFER = 32_768
    }
}
