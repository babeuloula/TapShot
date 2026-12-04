package fr.babeuloula.tapshot.domain.fixtures.trace

import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.TapCount

/**
 * Trace de capteurs étiquetée (SPEC §10, niveau 2) : des échantillons bruts et ce qu'ils contiennent.
 *
 * @property scenario situation enregistrée.
 * @property tapCount nombre de taps du geste pendant l'enregistrement.
 * @property expectedGestures nombre de gestes que la détection doit y reconnaître.
 * @property device appareil qui l'a enregistrée (fabricant, modèle, version d'Android).
 * @property samples échantillons dans l'ordre de leur arrivée.
 */
data class SensorTrace(
    val scenario: TraceScenario,
    val tapCount: TapCount,
    val expectedGestures: Int,
    val device: String,
    val samples: List<SensorSample>,
) {
    init {
        require(expectedGestures >= 0) { "Expected gestures cannot be negative, was $expectedGestures" }
    }
}
