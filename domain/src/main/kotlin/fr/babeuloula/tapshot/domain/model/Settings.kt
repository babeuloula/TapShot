package fr.babeuloula.tapshot.domain.model

/**
 * Réglages de l'utilisateur (SPEC §6), tels qu'enregistrés.
 *
 * @property enabled geste actif ; faux quand il est en pause (tuile, interrupteur général).
 * @property tapCount nombre de taps du geste.
 * @property sensitivity cran de sensibilité.
 * @property hapticEnabled vibration quand le geste est reconnu.
 * @property enabledGates garde-fous actifs ; tous par défaut (SPEC §3.5, §16).
 * @property calibration dernière calibration, absente tant qu'elle n'a pas été faite.
 * @property onboardingDone parcours d'activation déjà terminé une fois.
 */
data class Settings(
    val enabled: Boolean = true,
    val tapCount: TapCount = TapCount.DEFAULT,
    val sensitivity: Sensitivity = Sensitivity.DEFAULT,
    val hapticEnabled: Boolean = true,
    val enabledGates: Set<GateId> = GateId.entries.toSet(),
    val calibration: CalibrationResult? = null,
    val onboardingDone: Boolean = false,
) {
    /**
     * Vrai quand la calibration a été faite pour l'autre nombre de taps : son seuil sert encore, mais
     * pas son intervalle maximal ; l'application propose de recalibrer (SPEC §3.4, §14).
     */
    val calibrationOutdated: Boolean
        get() = calibration != null && calibration.tapCount != tapCount

    /** Configuration de détection qui découle de ces réglages. */
    fun detectionConfig(): DetectionConfig = DetectionConfig.from(tapCount, sensitivity, calibration)
}
