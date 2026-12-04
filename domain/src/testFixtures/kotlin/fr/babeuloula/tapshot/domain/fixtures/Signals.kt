package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType
import java.util.Random
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

/*
 * Signaux synthétiques des scénarios de la SPEC §10 : tap au dos ou côté écran, téléphone immobile
 * en main, marche, frappe au clavier. Les formes sont simples mais reprennent ce qui distingue ces
 * scénarios pour la détection : un tap est un choc bref et amorti, dominant sur Z, dont le premier
 * pic part vers l'utilisateur s'il vient du dos ; la marche donne des pics larges sur tous les axes,
 * avec de la rotation ; la frappe au clavier, des chocs dans l'autre sens.
 */

/** Fréquence d'oscillation d'un choc : ses pics successifs sont espacés de 10 ms. */
private const val TAP_FREQUENCY_HZ = 50.0

/** Constante d'amortissement d'un choc. */
private val TAP_DAMPING = 10.milliseconds

/** Durée au-delà de laquelle un choc est éteint (moins de 1 % de son amplitude). */
val TAP_DURATION: Duration = 60.milliseconds

/** Délai entre le début d'un choc et son premier pic (quart de période). */
val TAP_PEAK_DELAY: Duration = 5.milliseconds

/** Part de l'amplitude d'un tap qui se retrouve sur les axes X et Y. */
private const val TAP_CROSS_AXIS = 0.15f

/** Rotation provoquée par un tap franc, en rad/s : faible, le téléphone ne tourne presque pas. */
private const val TAP_ROTATION = 0.2f

/**
 * Un tap à l'instant [at] : oscillation amortie de 50 Hz dont le premier pic, d'amplitude
 * [amplitude] sur l'axe Z, arrive 5 ms après [at] dans le sens donné par [side].
 */
fun aTap(
    at: Duration,
    amplitude: Float = 6f,
    side: TapSide = TapSide.BACK,
): Signal =
    Signal(
        start = at,
        end = at + TAP_DURATION,
        acceleration = { t ->
            val shape = side.zSign * amplitude * dampedShock(t - at)
            Vector3(TAP_CROSS_AXIS * shape, TAP_CROSS_AXIS * shape, shape)
        },
        rotation = { t -> Vector3(TAP_ROTATION * dampedShock(t - at), 0f, 0f) },
    )

/** Forme d'un choc normalisée : 0 au départ, 1 au premier pic (5 ms), puis pics alternés amortis. */
private fun dampedShock(elapsed: Duration): Float {
    val seconds = elapsed.toDouble(DurationUnit.SECONDS)
    val sincePeak = (elapsed - TAP_PEAK_DELAY).toDouble(DurationUnit.SECONDS)
    val damping = exp(-sincePeak / TAP_DAMPING.toDouble(DurationUnit.SECONDS))
    return (damping * sin(2 * PI * TAP_FREQUENCY_HZ * seconds)).toFloat()
}

/**
 * Téléphone tenu immobile : bruit gaussien d'écart-type [noise] m/s² sur chaque axe de
 * l'accéléromètre (et [rotationNoise] rad/s sur le gyroscope), reproductible grâce à [seed].
 */
fun stillNoise(
    duration: Duration,
    start: Duration = Duration.ZERO,
    noise: Float = 0.05f,
    rotationNoise: Float = 0.01f,
    seed: Long = 42L,
): Signal =
    Signal(
        start = start,
        end = start + duration,
        acceleration = { t -> gaussian(seed, t) * noise },
        rotation = { t -> gaussian(seed + 1, t) * rotationNoise },
    )

/** Vecteur de trois valeurs gaussiennes, reproductible pour un même [seed] et un même instant. */
private fun gaussian(
    seed: Long,
    t: Duration,
): Vector3 {
    val random = Random(seed * 31 + t.inWholeNanoseconds)
    return Vector3(random.nextGaussian().toFloat(), random.nextGaussian().toFloat(), random.nextGaussian().toFloat())
}

/** Cadence de la marche : deux pas par seconde. */
private const val STEP_RATE_HZ = 2.0

/** Durée de l'impact d'un pas : un pic large, bien plus long qu'un tap. */
private val STEP_IMPACT = 80.milliseconds

/**
 * Marche, téléphone en main : un balancement lent sur Y et Z, un impact large à chaque pas, plus
 * fort sur Y que sur Z, et une rotation de la main.
 *
 * @param impact amplitude de l'impact d'un pas, en m/s².
 */
fun walking(
    duration: Duration,
    start: Duration = Duration.ZERO,
    impact: Float = 7f,
): Signal =
    Signal(
        start = start,
        end = start + duration,
        acceleration = { t ->
            val seconds = (t - start).toDouble(DurationUnit.SECONDS)
            val sway = sin(2 * PI * STEP_RATE_HZ * seconds).toFloat()
            val stepPhase = (seconds * STEP_RATE_HZ) % 1.0
            val stepSeconds = STEP_IMPACT.toDouble(DurationUnit.SECONDS) * STEP_RATE_HZ
            val strike = if (stepPhase < stepSeconds) sin(PI * stepPhase / stepSeconds).toFloat() * impact else 0f
            Vector3(0.3f * sway, 1.5f * sway + strike, 1.2f * sway + 0.6f * strike)
        },
        rotation = { t ->
            val seconds = (t - start).toDouble(DurationUnit.SECONDS)
            Vector3(0.8f * sin(2 * PI * STEP_RATE_HZ * seconds).toFloat(), 0.4f, 0.2f)
        },
    )

/** Intervalle moyen entre deux frappes au clavier. */
private val KEYSTROKE_INTERVAL = 160.milliseconds

/**
 * Frappe au clavier sur l'écran : des taps côté écran toutes les ~160 ms, d'amplitude
 * [amplitude], avec un léger décalage reproductible pour ne pas être parfaitement réguliers.
 */
fun screenTyping(
    duration: Duration,
    start: Duration = Duration.ZERO,
    amplitude: Float = 5f,
    seed: Long = 7L,
): Signal {
    val random = Random(seed)
    val strokes =
        generateSequence(start) { it + KEYSTROKE_INTERVAL + (random.nextInt(JITTER_MS) - JITTER_MS / 2).milliseconds }
            .takeWhile { it + TAP_DURATION <= start + duration }
            .map { aTap(at = it, amplitude = amplitude, side = TapSide.SCREEN) }
            .toList()
    return strokes.fold(stillNoise(duration, start)) { signal, stroke -> signal + stroke }
}

private const val JITTER_MS = 40

/**
 * Le geste complet : [count] taps au dos espacés de [gap], le premier à [firstAt], sur un fond de
 * téléphone immobile qui commence une seconde avant (calme exigé avant le premier tap, SPEC §3.3).
 */
fun aGesture(
    count: Int,
    firstAt: Duration = 1.seconds,
    gap: Duration = 250.milliseconds,
    amplitude: Float = 6f,
): Signal {
    val taps = (0 until count).map { aTap(at = firstAt + gap * it, amplitude = amplitude) }
    val background = stillNoise(duration = firstAt + gap * count + 1.seconds)
    return taps.fold(background) { signal, tap -> signal + tap }
}

/**
 * Le téléphone tourne dans la main (on le manipule, on le retourne) : rotation de [rate] rad/s
 * autour de l'axe X, sans accélération propre.
 */
fun handRotation(
    duration: Duration,
    start: Duration = Duration.ZERO,
    rate: Float = 3f,
): Signal =
    Signal(
        start = start,
        end = start + duration,
        acceleration = { Vector3.ZERO },
        rotation = { Vector3(rate, 0f, 0f) },
    )

/** Échantillon du capteur de proximité, déjà ramené à proche / loin par `:data` (ADR 0007). */
fun aProximitySample(
    timestampNanos: Long,
    near: Boolean,
): SensorSample =
    SensorSample(
        type = SensorType.PROXIMITY,
        timestampNanos = timestampNanos,
        x = if (near) SensorSample.PROXIMITY_NEAR else SensorSample.PROXIMITY_FAR,
        y = 0f,
        z = 0f,
    )

/** Durée du geste qui soulève le téléphone de la table. */
private val PICK_UP_DURATION = 600.milliseconds

/**
 * Prise en main d'un téléphone posé (SPEC §10) : la gravité passe de [Gravity.FLAT] à
 * [Gravity.IN_HAND] pendant 600 ms, avec un mouvement de la main et une rotation franche. À
 * échantillonner **sans gravité ajoutée** (`samples(gravity = Vector3.ZERO)`) : ce signal porte
 * lui-même la gravité, avant, pendant et après le geste.
 */
fun pickUp(
    at: Duration,
    duration: Duration,
): Signal =
    Signal(
        start = Duration.ZERO,
        end = duration,
        acceleration = { t ->
            val progress = ((t - at) / PICK_UP_DURATION).coerceIn(0.0, 1.0).toFloat()
            val gravity = Gravity.FLAT * (1 - progress) + Gravity.IN_HAND * progress
            val lift = if (t in at..(at + PICK_UP_DURATION)) sin(PI * progress).toFloat() * 3f else 0f
            gravity + Vector3(0.5f * lift, lift, 0.8f * lift)
        },
        rotation = { t -> if (t in at..(at + PICK_UP_DURATION)) Vector3(2f, 0.5f, 0.3f) else Vector3.ZERO },
    )
