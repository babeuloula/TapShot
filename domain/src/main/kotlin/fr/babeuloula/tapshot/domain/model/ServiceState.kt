package fr.babeuloula.tapshot.domain.model

/** État du service d'accessibilité, sans lequel le geste ne peut rien faire (SPEC §4.2, §5.5). */
enum class ServiceState {
    /** Le service n'est pas activé dans les réglages d'accessibilité : à activer (epic 6). */
    DISABLED,

    /**
     * Le service est activé dans les réglages mais ne tourne pas : arrêté par le système, par une
     * optimisation de batterie agressive ou un arrêt forcé (SPEC §14).
     */
    STOPPED,

    /** Le service tourne : le geste fonctionne. */
    RUNNING,
}
