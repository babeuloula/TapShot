package fr.babeuloula.tapshot.domain.model

/** Capteur à l'origine d'un échantillon (SPEC §3.2, §3.5). */
enum class SensorType {
    /** Accéléromètre brut, gravité comprise, en m/s² (`TYPE_ACCELEROMETER`). */
    ACCELEROMETER,

    /** Gyroscope, vitesse angulaire en rad/s (`TYPE_GYROSCOPE`). */
    GYROSCOPE,

    /**
     * Capteur de proximité, ramené à deux états par `:data` : `x` vaut [SensorSample.PROXIMITY_NEAR]
     * quand un objet est proche (téléphone en poche), [SensorSample.PROXIMITY_FAR] sinon.
     */
    PROXIMITY,
}
