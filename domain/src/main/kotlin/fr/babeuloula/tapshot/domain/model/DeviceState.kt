package fr.babeuloula.tapshot.domain.model

/**
 * Instantané de l'état du téléphone que `:data` fournit au moment où le geste est reconnu, pour les
 * garde-fous (SPEC §3.5). La proximité et la position du téléphone se lisent dans le flux des
 * capteurs, par le domaine lui-même (ADR 0007).
 *
 * @property isInCall appel téléphonique ou VoIP en cours, ou téléphone qui sonne.
 * @property isLocked écran de verrouillage affiché.
 */
data class DeviceState(
    val isInCall: Boolean,
    val isLocked: Boolean,
)
