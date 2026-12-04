package fr.babeuloula.tapshot.domain.service

import fr.babeuloula.tapshot.domain.model.DetectionConfig
import fr.babeuloula.tapshot.domain.model.GestureEvent

/**
 * Machine à états qui reconnaît le geste : [DetectionConfig.tapCount] taps candidats bien espacés
 * (SPEC §3.3).
 *
 * - L'intervalle entre deux taps (de pic à pic) doit rester dans `[minGap, maxGap]` : plus court,
 *   le tap est ignoré ; plus long, la séquence repart avec ce tap comme premier tap.
 * - Le premier tap n'ouvre une séquence que si le téléphone était calme juste avant : l'énergie
 *   mesurée par le détecteur reste sous `noiseFloor × quietFactor` (écarte la marche, les secousses).
 * - Au dernier tap, le geste est reconnu **aussitôt**, sans attendre un tap de plus, puis rien n'est
 *   détecté pendant le `cooldown` : la vibration et l'animation de capture ne redéclenchent pas, et
 *   un triple tap en mode 2 taps ne déclenche qu'une fois.
 *
 * Chaque étape est rendue en [GestureEvent] pour la zone de test : le tap candidat, la progression
 * (1/3, 2/3…), le geste, ou l'abandon d'une séquence restée sans suite ([onTime]).
 */
class TapSequenceRecognizer(
    private val config: DetectionConfig,
) {
    private val taps = config.tapCount.taps
    private val quietLimit = config.noiseFloor * config.quietFactor
    private var count = 0
    private var lastTapNanos = Long.MIN_VALUE
    private var cooldownUntilNanos = Long.MIN_VALUE
    private val abandonAfterNanos = (config.maxGap + config.maxFall * 2).inWholeNanoseconds

    /** Fait avancer la séquence d'un tap candidat ; renvoie les événements qui en découlent, dans l'ordre. */
    fun onTap(tap: DetectedTap): List<GestureEvent> {
        val t = tap.peakNanos
        val inSequence = count > 0
        // Lu seulement en cours de séquence : sinon lastTapNanos vaut Long.MIN_VALUE.
        val gap = t - lastTapNanos
        val candidate = GestureEvent.TapCandidate(t, tap.amplitude)
        return when {
            t < cooldownUntilNanos -> emptyList()
            inSequence && gap < config.minGap.inWholeNanoseconds -> emptyList()
            inSequence && gap <= config.maxGap.inWholeNanoseconds -> listOf(candidate) + advance(t)
            else -> listOf(candidate) + startSequence(tap)
        }
    }

    /**
     * Signale le temps qui passe (à chaque échantillon) : une séquence entamée dont le tap suivant
     * n'est pas venu dans `maxGap` est abandonnée, avec une progression remise à zéro.
     *
     * Un tap n'est confirmé par le détecteur qu'à la fin de son choc, jusqu'à `maxFall` après son
     * pic : l'abandon attend donc `maxGap` plus deux fois `maxFall`, pour qu'un tap dont le pic est
     * arrivé à temps ne soit jamais pris pour le début d'une nouvelle séquence.
     */
    fun onTime(nowNanos: Long): GestureEvent? {
        if (count == 0 || nowNanos - lastTapNanos <= abandonAfterNanos) return null
        count = 0
        return GestureEvent.SequenceProgress(nowNanos, 0, config.tapCount)
    }

    /** Oublie la séquence en cours et le cooldown (reprise de l'écoute après une pause). */
    fun reset() {
        count = 0
        lastTapNanos = Long.MIN_VALUE
        cooldownUntilNanos = Long.MIN_VALUE
    }

    /**
     * Premier tap, ou tap trop tardif qui fait repartir la séquence : il ne l'ouvre que si le
     * téléphone était calme juste avant.
     */
    private fun startSequence(tap: DetectedTap): List<GestureEvent> {
        count = 0
        return if (tap.precedingEnergy > quietLimit) emptyList() else advance(tap.peakNanos)
    }

    private fun advance(t: Long): List<GestureEvent> {
        count++
        lastTapNanos = t
        val progress = GestureEvent.SequenceProgress(t, count, config.tapCount)
        if (count < taps) return listOf(progress)
        count = 0
        cooldownUntilNanos = t + config.cooldown.inWholeNanoseconds
        return listOf(progress, GestureEvent.GestureDetected(t))
    }
}
