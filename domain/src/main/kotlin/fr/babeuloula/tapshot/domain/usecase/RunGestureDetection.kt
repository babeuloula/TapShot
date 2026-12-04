package fr.babeuloula.tapshot.domain.usecase

import fr.babeuloula.tapshot.domain.gate.GateKeeper
import fr.babeuloula.tapshot.domain.model.DetectionConfig
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.GestureEvent
import fr.babeuloula.tapshot.domain.port.ScreenStateMonitor
import fr.babeuloula.tapshot.domain.port.SensorStream
import fr.babeuloula.tapshot.domain.port.SettingsRepository
import fr.babeuloula.tapshot.domain.service.GesturePipeline
import fr.babeuloula.tapshot.domain.service.GestureResponse
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach

/**
 * Fait tourner la détection du geste tant que le service vit (SPEC §3.5, §5.5) et déclenche
 * la réponse au geste : vibration (si activée) **puis** action ([GestureResponse], SPEC §3.6).
 *
 * - **Écoute** : les capteurs ne sont écoutés que lorsque le geste est activé et l'écran allumé ;
 *   sinon aucun capteur n'est enregistré.
 * - **Configuration** : la détection repart avec la nouvelle configuration à chaque changement de
 *   réglage (nombre de taps, sensibilité, calibration, garde-fous, vibration).
 * - La détection tourne sur [detectionDispatcher] ; la réponse au geste a lieu dans le contexte de
 *   celui qui collecte.
 *
 * Le flux renvoyé contient tous les événements de la détection, pour la zone de test.
 *
 * @param gateKeeper évalue les garde-fous activés dans les réglages au moment du geste.
 */
class RunGestureDetection(
    private val settingsRepository: SettingsRepository,
    private val screenStateMonitor: ScreenStateMonitor,
    private val sensorStream: SensorStream,
    private val gateKeeper: GateKeeper,
    private val gestureResponse: GestureResponse,
    private val detectionDispatcher: CoroutineDispatcher,
) {
    /** Événements de la détection ; la collecte fait vivre l'écoute des capteurs. */
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<GestureEvent> =
        combine(settingsRepository.observeSettings(), screenStateMonitor.isScreenOn()) { settings, screenOn ->
            settings.takeIf { it.enabled && screenOn }?.let {
                Detection(it.detectionConfig(), it.enabledGates, it.hapticEnabled)
            }
        }.distinctUntilChanged()
            .flatMapLatest { detection -> detection?.let(::eventsOf) ?: emptyFlow() }

    private fun eventsOf(detection: Detection): Flow<GestureEvent> =
        GesturePipeline(detection.config, detection.enabledGates, gateKeeper)
            .events(sensorStream.samples())
            .flowOn(detectionDispatcher)
            .onEach { event ->
                if (event is GestureEvent.GestureDetected) {
                    gestureResponse.respond(
                        withVibration = detection.hapticEnabled,
                    )
                }
            }

    /** Ce qui, dans les réglages, change la détection en cours. */
    private data class Detection(
        val config: DetectionConfig,
        val enabledGates: Set<GateId>,
        val hapticEnabled: Boolean,
    )
}
