package fr.babeuloula.tapshot.debug.replay

import fr.babeuloula.tapshot.di.SensorStreamModule
import fr.babeuloula.tapshot.domain.fixtures.ReplaySensorStream
import fr.babeuloula.tapshot.domain.fixtures.trace.SensorTrace
import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType
import fr.babeuloula.tapshot.domain.port.SensorStream
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/**
 * Source des capteurs de la version debug (SPEC §5.6) : les vrais capteurs, ou le rejeu d'une trace
 * enregistrée, au rythme de ses horodatages. La détection branchée dessus passe aussitôt de l'un à
 * l'autre, sans redémarrer.
 */
@Singleton
class SwitchableSensorStream
    @Inject
    constructor(
        @param:Named(SensorStreamModule.DEVICE_SENSORS) private val device: SensorStream,
    ) : SensorStream {
        private val replayed = MutableStateFlow<TraceReplaying?>(null)

        /** Trace en cours de rejeu, `null` pour les vrais capteurs. */
        val replaying: StateFlow<TraceReplaying?> = replayed.asStateFlow()

        @OptIn(ExperimentalCoroutinesApi::class)
        override fun samples(): Flow<SensorSample> =
            replayed.flatMapLatest { replay ->
                replay?.let { ReplaySensorStream(it.trace.samples).samples() } ?: device.samples()
            }

        override fun availableSensors(): Set<SensorType> = device.availableSensors()

        /** Rejoue [trace], rangée sous [name], à la place des vrais capteurs. */
        fun replay(
            name: String,
            trace: SensorTrace,
        ) {
            replayed.value = TraceReplaying(name, trace)
        }

        /** Revient aux vrais capteurs. */
        fun useDevice() {
            replayed.value = null
        }
    }

/**
 * Trace rejouée à la place des capteurs.
 *
 * @property name nom du fichier de la trace.
 * @property trace trace rejouée.
 */
data class TraceReplaying(
    val name: String,
    val trace: SensorTrace,
)
