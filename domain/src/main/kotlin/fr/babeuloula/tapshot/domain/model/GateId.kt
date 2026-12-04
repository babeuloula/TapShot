package fr.babeuloula.tapshot.domain.model

/**
 * Garde-fous évalués au moment où le geste est reconnu (SPEC §3.5, §16). Chacun se désactive dans
 * les réglages ; tous sont actifs par défaut.
 */
enum class GateId {
    /** Ignorer le geste pendant un appel ou une sonnerie. */
    IN_CALL,

    /** Ignorer le geste quand le téléphone est en poche (capteur de proximité « proche »). */
    POCKET,

    /** Ignorer le geste quand le téléphone est posé à plat et immobile (on tape sur la table). */
    FLAT,

    /** Ignorer le geste quand l'écran de verrouillage est affiché. */
    LOCK_SCREEN,
}
