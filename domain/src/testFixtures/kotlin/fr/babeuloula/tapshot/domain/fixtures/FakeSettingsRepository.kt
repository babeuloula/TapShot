package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.model.CalibrationResult
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.Settings
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.port.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Réglages en mémoire.
 *
 * @param settings réglages initiaux, ceux par défaut sinon.
 */
class FakeSettingsRepository(
    settings: Settings = Settings(),
) : SettingsRepository {
    /** Réglages courants, que le test peut lire ou changer. */
    val settings: MutableStateFlow<Settings> = MutableStateFlow(settings)

    override fun observeSettings(): Flow<Settings> = settings

    override suspend fun setEnabled(enabled: Boolean) = update { it.copy(enabled = enabled) }

    override suspend fun setTapCount(tapCount: TapCount) = update { it.copy(tapCount = tapCount) }

    override suspend fun setSensitivity(sensitivity: Sensitivity) = update { it.copy(sensitivity = sensitivity) }

    override suspend fun setHapticEnabled(enabled: Boolean) = update { it.copy(hapticEnabled = enabled) }

    override suspend fun setGateEnabled(
        gate: GateId,
        enabled: Boolean,
    ) = update { it.copy(enabledGates = if (enabled) it.enabledGates + gate else it.enabledGates - gate) }

    override suspend fun saveCalibration(calibration: CalibrationResult) = update { it.copy(calibration = calibration) }

    override suspend fun setOnboardingDone() = update { it.copy(onboardingDone = true) }

    /** Change les réglages comme le ferait l'utilisateur. */
    fun update(transform: (Settings) -> Settings) {
        settings.value = transform(settings.value)
    }
}
