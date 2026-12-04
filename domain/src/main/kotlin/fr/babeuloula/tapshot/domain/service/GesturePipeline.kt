package fr.babeuloula.tapshot.domain.service

import fr.babeuloula.tapshot.domain.gate.GateKeeper
import fr.babeuloula.tapshot.domain.model.DetectionConfig
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.GestureEvent
import fr.babeuloula.tapshot.domain.model.SensorSample
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Assemble toute la chaîne de détection (SPEC §3.1) : échantillons → filtre passe-haut → taps
 * candidats → séquence → garde-fous. Point d'entrée unique et testable du service.
 *
 * Les garde-fous ne sont évalués qu'au moment où le geste est reconnu ; le premier qui bloque
 * remplace [GestureEvent.GestureDetected] par [GestureEvent.GestureBlocked].
 *
 * @param config paramètres de la détection.
 * @param enabledGates garde-fous activés dans les réglages.
 * @param gateKeeper évalue ces garde-fous au moment du geste.
 */
class GesturePipeline(
    private val config: DetectionConfig,
    private val enabledGates: Set<GateId>,
    private val gateKeeper: GateKeeper,
) {
    /**
     * Événements produits par [samples]. Chaque collecte repart de zéro : nouvelle gravité, aucune
     * séquence en cours (passage écran éteint puis allumé, SPEC §14).
     */
    fun events(samples: Flow<SensorSample>): Flow<GestureEvent> =
        flow {
            val detector = TapCandidateDetector(config)
            val recognizer = TapSequenceRecognizer(config)
            val posture = PostureTracker(config)
            samples.collect { sample ->
                posture.onSample(sample)
                detector.onSample(sample)?.let { tap ->
                    recognizer.onTap(tap).forEach { emit(applyGates(it, posture)) }
                }
                recognizer.onTime(sample.timestampNanos)?.let { emit(it) }
            }
        }

    private fun applyGates(
        event: GestureEvent,
        posture: PostureTracker,
    ): GestureEvent {
        if (event !is GestureEvent.GestureDetected) return event
        return gateKeeper
            .blockingGate(enabledGates, posture.posture(event.timestampNanos))
            ?.let { GestureEvent.GestureBlocked(event.timestampNanos, it) } ?: event
    }
}
