package fr.babeuloula.tapshot.domain.port

import fr.babeuloula.tapshot.domain.model.CalibrationResult
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.Settings
import fr.babeuloula.tapshot.domain.model.TapCount
import kotlinx.coroutines.flow.Flow

/** Réglages enregistrés de l'utilisateur (SPEC §6), conservés d'un redémarrage à l'autre. */
interface SettingsRepository {
    /** Réglages actuels, puis chacun de leurs changements. */
    fun observeSettings(): Flow<Settings>

    /** Active le geste, ou le met en pause. */
    suspend fun setEnabled(enabled: Boolean)

    /** Change le nombre de taps du geste. */
    suspend fun setTapCount(tapCount: TapCount)

    /** Change le cran de sensibilité. */
    suspend fun setSensitivity(sensitivity: Sensitivity)

    /** Active ou coupe la vibration du geste reconnu. */
    suspend fun setHapticEnabled(enabled: Boolean)

    /** Active ou désactive le garde-fou [gate]. */
    suspend fun setGateEnabled(
        gate: GateId,
        enabled: Boolean,
    )

    /** Enregistre une calibration, qui remplace la précédente. */
    suspend fun saveCalibration(calibration: CalibrationResult)

    /** Note que le parcours d'activation a été terminé une fois. */
    suspend fun setOnboardingDone()
}
