package fr.babeuloula.tapshot.domain.port

/** Retour haptique quand le geste est reconnu (SPEC §3.6). */
fun interface HapticFeedback {
    /** Fait vibrer brièvement le téléphone. */
    fun gestureRecognized()
}
