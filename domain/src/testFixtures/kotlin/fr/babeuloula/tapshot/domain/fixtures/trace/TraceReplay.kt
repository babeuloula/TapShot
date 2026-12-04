package fr.babeuloula.tapshot.domain.fixtures.trace

import fr.babeuloula.tapshot.domain.fixtures.FakeDeviceStateProvider
import fr.babeuloula.tapshot.domain.gate.GateKeeper
import fr.babeuloula.tapshot.domain.gate.GestureGate
import fr.babeuloula.tapshot.domain.gate.allGates
import fr.babeuloula.tapshot.domain.model.DetectionConfig
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.GestureEvent
import fr.babeuloula.tapshot.domain.service.GesturePipeline
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.toList

/**
 * Rejoue une trace dans le vrai pipeline (SPEC §10, niveau 3) : configuration par défaut pour son
 * nombre de taps, tous les garde-fous actifs, téléphone ni en appel ni verrouillé.
 */
object TraceReplay {
    /** Rejoue [trace] et compte les gestes reconnus et bloqués. */
    suspend fun replay(
        trace: SensorTrace,
        config: DetectionConfig = DetectionConfig(tapCount = trace.tapCount),
        gates: Set<GestureGate> = allGates(),
    ): ReplayResult {
        val pipeline = GesturePipeline(config, GateId.entries.toSet(), GateKeeper(gates, FakeDeviceStateProvider()))
        val events = pipeline.events(trace.samples.asFlow()).toList()
        return ReplayResult(
            scenario = trace.scenario,
            expected = trace.expectedGestures,
            detected = events.count { it is GestureEvent.GestureDetected },
            blocked = events.count { it is GestureEvent.GestureBlocked },
        )
    }
}

/**
 * Résultat du rejeu d'une trace.
 *
 * @property scenario scénario de la trace.
 * @property expected gestures attendus (qui doivent déclencher l'action).
 * @property detected gestes reconnus et laissés passer par les garde-fous.
 * @property blocked gestes reconnus mais bloqués par un garde-fou.
 */
data class ReplayResult(
    val scenario: TraceScenario,
    val expected: Int,
    val detected: Int,
    val blocked: Int,
) {
    /** Gestes en trop : l'action se serait déclenchée sans raison. */
    val falsePositives: Int
        get() = (detected - expected).coerceAtLeast(0)

    /** Gestes manqués. */
    val falseNegatives: Int
        get() = (expected - detected).coerceAtLeast(0)
}
