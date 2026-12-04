package fr.babeuloula.tapshot.domain.usecase

import fr.babeuloula.tapshot.domain.model.CalibrationResult
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.Settings
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.port.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged

/** Réglages de l'utilisateur, émis à chaque changement réel (SPEC §5.2). */
class ObserveSettings(
    private val repository: SettingsRepository,
) {
    /** Réglages actuels puis chacun de leurs changements. */
    operator fun invoke(): Flow<Settings> = repository.observeSettings().distinctUntilChanged()
}

/** Active le geste ou le met en pause : même état que la tuile des réglages rapides (SPEC §4.2). */
class SetEnabled(
    private val repository: SettingsRepository,
) {
    /** Enregistre l'état du geste. */
    suspend operator fun invoke(enabled: Boolean) = repository.setEnabled(enabled)
}

/** Choisit 2 ou 3 taps (SPEC §3.3). */
class SetTapCount(
    private val repository: SettingsRepository,
) {
    /** Enregistre le nombre de taps. */
    suspend operator fun invoke(tapCount: TapCount) = repository.setTapCount(tapCount)
}

/** Règle la sensibilité sans refaire la calibration (SPEC §3.4). */
class SetSensitivity(
    private val repository: SettingsRepository,
) {
    /** Enregistre le cran de sensibilité. */
    suspend operator fun invoke(sensitivity: Sensitivity) = repository.setSensitivity(sensitivity)
}

/** Active ou coupe la vibration du geste reconnu (SPEC §3.6). */
class SetHapticEnabled(
    private val repository: SettingsRepository,
) {
    /** Enregistre le choix de la vibration. */
    suspend operator fun invoke(enabled: Boolean) = repository.setHapticEnabled(enabled)
}

/** Active ou désactive un garde-fou (SPEC §3.5). */
class SetGateEnabled(
    private val repository: SettingsRepository,
) {
    /** Enregistre l'état du garde-fou [gate]. */
    suspend operator fun invoke(
        gate: GateId,
        enabled: Boolean,
    ) = repository.setGateEnabled(gate, enabled)
}

/** Enregistre le résultat d'une calibration (SPEC §3.4). */
class SaveCalibration(
    private val repository: SettingsRepository,
) {
    /** Remplace la calibration précédente par [calibration]. */
    suspend operator fun invoke(calibration: CalibrationResult) = repository.saveCalibration(calibration)
}

/** Note que le parcours d'activation a abouti une fois : le service a tourné (SPEC §4.1, §6). */
class CompleteOnboarding(
    private val repository: SettingsRepository,
) {
    /** Enregistre la fin du parcours d'activation. */
    suspend operator fun invoke() = repository.setOnboardingDone()
}
