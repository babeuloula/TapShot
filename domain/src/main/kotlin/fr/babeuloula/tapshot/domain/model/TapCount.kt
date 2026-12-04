package fr.babeuloula.tapshot.domain.model

/**
 * Nombre de taps du geste, réglable (SPEC §2, §3.3) : 3 par défaut, qui donne moins de faux positifs.
 *
 * @property taps nombre de taps à reconnaître.
 */
enum class TapCount(
    val taps: Int,
) {
    /** Double tap au dos. */
    TWO(2),

    /** Triple tap au dos, valeur par défaut. */
    THREE(3),
    ;

    /** Valeurs par défaut. */
    companion object {
        /** Nombre de taps par défaut (SPEC §16). */
        val DEFAULT: TapCount = THREE
    }
}
