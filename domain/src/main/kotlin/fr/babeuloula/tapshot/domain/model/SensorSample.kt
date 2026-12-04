package fr.babeuloula.tapshot.domain.model

/**
 * Un échantillon de capteur (SPEC §5.2).
 *
 * L'horodatage est celui du capteur (`SensorEvent.timestamp`) : des nanosecondes d'une horloge
 * monotone, pas une date. Toute la détection se cale sur lui, jamais sur l'heure système (SPEC §3.1).
 *
 * @property type capteur d'origine.
 * @property timestampNanos instant de la mesure, en nanosecondes monotones.
 * @property x axe X du téléphone (vers la droite de l'écran).
 * @property y axe Y du téléphone (vers le haut de l'écran).
 * @property z axe Z du téléphone : sort de l'écran, vers l'utilisateur. Un tap au dos pousse le
 * téléphone vers l'utilisateur, donc dans le sens des Z positifs.
 */
data class SensorSample(
    val type: SensorType,
    val timestampNanos: Long,
    val x: Float,
    val y: Float,
    val z: Float,
) {
    /** Constantes de lecture du capteur de proximité. */
    companion object {
        /** Valeur `x` d'un échantillon de proximité quand un objet est proche. */
        const val PROXIMITY_NEAR: Float = 0f

        /** Valeur `x` d'un échantillon de proximité quand rien n'est proche. */
        const val PROXIMITY_FAR: Float = 1f
    }
}
