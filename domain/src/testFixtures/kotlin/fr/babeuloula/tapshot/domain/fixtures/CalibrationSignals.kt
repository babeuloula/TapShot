package fr.babeuloula.tapshot.domain.fixtures

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * L'étape des taps d'une calibration (SPEC §3.4) : [gestures] gestes de [taps] taps au dos, séparés
 * de [between], sur un fond de téléphone tenu en main de bruit [noise]. Le geste `g` (à partir de 0)
 * a ses taps espacés de `gapOf(g)` et d'amplitude `amplitudeOf(g)` : les deux varient d'un geste à
 * l'autre pour simuler une main irrégulière.
 */
fun aCalibrationSession(
    taps: Int,
    gestures: Int = 5,
    gapOf: (gesture: Int) -> Duration = { 250.milliseconds },
    amplitudeOf: (gesture: Int) -> Float = { 6f },
    between: Duration = 2.seconds,
    noise: Float = 0.05f,
): Signal {
    var at = 1.seconds
    val shocks = mutableListOf<Signal>()
    repeat(gestures) { gesture ->
        repeat(taps) { tap -> shocks += aTap(at = at + gapOf(gesture) * tap, amplitude = amplitudeOf(gesture)) }
        at += gapOf(gesture) * (taps - 1) + between
    }
    return shocks.fold(stillNoise(duration = at, noise = noise)) { signal, shock -> signal + shock }
}
