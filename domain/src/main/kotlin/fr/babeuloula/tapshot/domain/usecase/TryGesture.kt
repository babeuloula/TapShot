package fr.babeuloula.tapshot.domain.usecase

import fr.babeuloula.tapshot.domain.gate.GateKeeper
import fr.babeuloula.tapshot.domain.model.DetectionConfig
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.SensorType
import fr.babeuloula.tapshot.domain.model.TrialEvent
import fr.babeuloula.tapshot.domain.port.SensorStream
import fr.babeuloula.tapshot.domain.port.SettingsRepository
import fr.babeuloula.tapshot.domain.service.GesturePipeline
import fr.babeuloula.tapshot.domain.service.HighPassFilter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

/**
 * Détection de la zone de test (SPEC §4.5) : la même chaîne que le service, avec les réglages et les
 * garde-fous actuels, mais sans réponse au geste. Elle tourne même quand le geste est en pause ou le
 * service arrêté : on vient justement comprendre pourquoi un geste ne marche pas.
 *
 * @param detectionDispatcher où tournent l'écoute et la détection.
 */
class TryGesture(
    private val settingsRepository: SettingsRepository,
    private val sensorStream: SensorStream,
    private val gateKeeper: GateKeeper,
    private val detectionDispatcher: CoroutineDispatcher,
) {
    /**
     * Événements de la détection, repartant à chaque changement de réglage ; avec [withSignal], aussi
     * l'axe Z filtré de chaque échantillon de l'accéléromètre, pour le mini graphe.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(withSignal: Boolean): Flow<TrialEvent> =
        settingsRepository
            .observeSettings()
            .map { Detection(it.detectionConfig(), it.enabledGates) }
            .distinctUntilChanged()
            .flatMapLatest { detection -> eventsOf(detection, withSignal) }
            .flowOn(detectionDispatcher)

    private fun eventsOf(
        detection: Detection,
        withSignal: Boolean,
    ): Flow<TrialEvent> =
        channelFlow {
            val filter = HighPassFilter(detection.config.highPassCutoffHz)
            val samples =
                sensorStream.samples().onEach { sample ->
                    if (withSignal && sample.type == SensorType.ACCELEROMETER) {
                        send(TrialEvent.Signal(sample.timestampNanos, filter.filter(sample).z))
                    }
                }
            GesturePipeline(detection.config, detection.enabledGates, gateKeeper)
                .events(samples)
                .collect { send(TrialEvent.Detection(it)) }
        }

    /** Ce qui, dans les réglages, change la détection. */
    private data class Detection(
        val config: DetectionConfig,
        val enabledGates: Set<GateId>,
    )
}
