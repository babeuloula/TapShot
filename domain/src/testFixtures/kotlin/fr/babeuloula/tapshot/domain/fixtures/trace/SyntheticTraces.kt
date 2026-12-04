package fr.babeuloula.tapshot.domain.fixtures.trace

import fr.babeuloula.tapshot.domain.fixtures.Gravity
import fr.babeuloula.tapshot.domain.fixtures.Signal
import fr.babeuloula.tapshot.domain.fixtures.TapSide
import fr.babeuloula.tapshot.domain.fixtures.Vector3
import fr.babeuloula.tapshot.domain.fixtures.aProximitySample
import fr.babeuloula.tapshot.domain.fixtures.aTap
import fr.babeuloula.tapshot.domain.fixtures.pickUp
import fr.babeuloula.tapshot.domain.fixtures.screenTyping
import fr.babeuloula.tapshot.domain.fixtures.stillNoise
import fr.babeuloula.tapshot.domain.fixtures.walking
import fr.babeuloula.tapshot.domain.model.SensorSample
import java.io.File
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Traces synthétiques, une par scénario de la SPEC §10, en attendant les traces réelles (décision de
 * Jérémy du 2026-12-04) : elles servent de base aux tests de rejeu et se régénèrent à l'identique
 * par `./gradlew :domain:generateSyntheticTraces`.
 */
object SyntheticTraces {
    /** Appareil indiqué dans l'en-tête des traces synthétiques. */
    const val DEVICE: String = "Synthetic signals (TapShot test fixtures)"

    /** Préfixe du nom de fichier des traces synthétiques. */
    const val FILE_PREFIX: String = "synthetic-"

    /** Toutes les traces synthétiques. */
    fun all(): List<SensorTrace> =
        listOf(
            gestures(TraceScenario.TWO_TAPS),
            gestures(TraceScenario.THREE_TAPS),
            trace(TraceScenario.TYPING, screenTyping(10.seconds, amplitude = 6f).samples()),
            trace(TraceScenario.WALKING, walking(10.seconds).samples()),
            trace(TraceScenario.ON_TABLE, onTable(8.seconds).samples(gravity = Gravity.FLAT)),
            trace(TraceScenario.TAPPING_TABLE, tappingTable().samples(gravity = Gravity.FLAT)),
            trace(TraceScenario.POCKET, pocket()),
            trace(
                TraceScenario.PICK_UP,
                (pickUp(at = 3.seconds, duration = 8.seconds) + stillNoise(8.seconds)).samples(gravity = Vector3.ZERO),
            ),
        )

    /** Nom de fichier de la trace synthétique de [scenario]. */
    fun fileName(scenario: TraceScenario): String = "$FILE_PREFIX${scenario.name.lowercase()}.csv"

    /** Écrit toutes les traces synthétiques dans [directory]. */
    fun writeTo(directory: File) {
        directory.mkdirs()
        all().forEach { trace ->
            File(directory, fileName(trace.scenario)).bufferedWriter().use { SensorTraceCsv.write(trace, it) }
        }
    }

    /**
     * Cinq gestes au dos du téléphone tenu en main, toutes les 3 s : amplitudes et intervalles
     * variés, premiers taps décalés par rapport à l'échantillonnage.
     */
    private fun gestures(scenario: TraceScenario): SensorTrace {
        val taps = scenario.tapCount.taps
        val gestures =
            GESTURE_RHYTHMS
                .mapIndexed { index, (gapMs, amplitude) ->
                    val first = (1_000 + index * 3_000 + index * 2).milliseconds
                    (0 until taps).map { aTap(at = first + (gapMs * it).milliseconds, amplitude = amplitude) }
                }.flatten()
        val signal = gestures.fold(stillNoise(16.seconds)) { signal, tap -> signal + tap }
        return trace(scenario, signal.samples(), expected = GESTURE_RHYTHMS.size)
    }

    private fun onTable(duration: Duration) = stillNoise(duration, noise = 0.02f, rotationNoise = 0.002f)

    /** Téléphone posé sur la table, sur laquelle on tape trois fois au rythme du geste, trois fois de suite. */
    private fun tappingTable(): Signal {
        val knocks =
            (0 until 3).flatMap { pattern ->
                (0 until 3).map { aTap(at = (2_000 + pattern * 3_000 + it * 250).milliseconds, amplitude = 5f) }
            }
        return knocks.fold(onTable(12.seconds)) { signal, knock -> signal + knock }
    }

    /**
     * Téléphone en poche (debout, proximité couverte) qui se fait cogner trois fois au rythme du geste,
     * par exemple contre des clés.
     */
    private fun pocket(): List<SensorSample> {
        val knocks = (0 until 3).map { aTap(at = (3_000 + it * 250).milliseconds, amplitude = 6f, side = TapSide.BACK) }
        val signal = knocks.fold(stillNoise(6.seconds, noise = 0.08f)) { s, knock -> s + knock }
        val motion = signal.samples(gravity = Vector3(0f, Gravity.G, 0f))
        return (listOf(aProximitySample(0L, near = true)) + motion).sortedBy { it.timestampNanos }
    }

    private fun trace(
        scenario: TraceScenario,
        samples: List<SensorSample>,
        expected: Int = 0,
    ) = SensorTrace(scenario, scenario.tapCount, expected, DEVICE, samples)

    /** Intervalle entre les taps (ms) et amplitude (m/s²) de chacun des cinq gestes. */
    private val GESTURE_RHYTHMS =
        listOf(200 to 5f, 260 to 6f, 320 to 7f, 380 to 8f, 240 to 4.5f)
}

/** Point d'entrée de `./gradlew :domain:generateSyntheticTraces` : écrit les traces dans le dossier donné. */
fun main(args: Array<String>) {
    SyntheticTraces.writeTo(File(args.single()))
}
