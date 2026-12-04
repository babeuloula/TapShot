package fr.babeuloula.tapshot.domain.model

/**
 * Position du téléphone au moment du geste, lue par le domaine dans le flux des capteurs (ADR 0007).
 *
 * @property proximityNear vrai si le capteur de proximité voit un objet proche (poche), faux sinon,
 * `null` si l'appareil n'en a pas ou s'il n'a encore rien mesuré.
 * @property isLyingFlat vrai si le téléphone est posé à plat (écran vers le haut ou le bas) et
 * immobile depuis un moment : on tape sur la table, pas sur le téléphone (SPEC §3.5).
 */
data class Posture(
    val proximityNear: Boolean?,
    val isLyingFlat: Boolean,
) {
    /** Postures remarquables. */
    companion object {
        /** Rien de connu : ni proximité, ni position à plat. */
        val UNKNOWN: Posture = Posture(proximityNear = null, isLyingFlat = false)
    }
}
