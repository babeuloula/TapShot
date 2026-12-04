package fr.babeuloula.tapshot.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import fr.babeuloula.tapshot.domain.model.CalibrationResult
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.Settings
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.port.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

/**
 * Réglages enregistrés dans un DataStore Preferences (SPEC §6), avec les clés et défauts de la SPEC.
 *
 * La calibration est rangée en clés `calibration_*` (ADR 0013) : elle n'existe que si toutes ses
 * clés sont là et cohérentes ; une valeur illisible (version ancienne, fichier abîmé) retombe sur
 * le défaut au lieu de faire planter l'application.
 */
class DataStoreSettingsRepository
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : SettingsRepository {
        override fun observeSettings(): Flow<Settings> = dataStore.data.map(::settingsOf)

        override suspend fun setEnabled(enabled: Boolean) = edit { it[Keys.ENABLED] = enabled }

        override suspend fun setTapCount(tapCount: TapCount) = edit { it[Keys.TAP_COUNT] = tapCount.name }

        override suspend fun setSensitivity(sensitivity: Sensitivity) =
            edit {
                it[Keys.SENSITIVITY_STEP] =
                    sensitivity.step
            }

        override suspend fun setHapticEnabled(enabled: Boolean) = edit { it[Keys.HAPTIC_ENABLED] = enabled }

        override suspend fun setGateEnabled(
            gate: GateId,
            enabled: Boolean,
        ) = edit { it[Keys.gate(gate)] = enabled }

        override suspend fun saveCalibration(calibration: CalibrationResult) =
            edit {
                it[Keys.CALIBRATION_THRESHOLD] = calibration.threshold
                it[Keys.CALIBRATION_NOISE_FLOOR] = calibration.noiseFloor
                it[Keys.CALIBRATION_MAX_GAP_MS] = calibration.maxGap.inWholeMilliseconds
                it[Keys.CALIBRATION_TAP_COUNT] = calibration.tapCount.name
                it[Keys.CALIBRATION_DATE_MS] = calibration.calibratedAt.toEpochMilli()
            }

        override suspend fun setOnboardingDone() = edit { it[Keys.ONBOARDING_DONE] = true }

        private suspend fun edit(change: (MutablePreferences) -> Unit) {
            dataStore.edit(change)
        }
    }

/** Réglages lus dans [preferences], défauts de la SPEC §6 pour ce qui manque ou ne se lit pas. */
internal fun settingsOf(preferences: Preferences): Settings {
    val defaults = Settings()
    return Settings(
        enabled = preferences[Keys.ENABLED] ?: defaults.enabled,
        tapCount = preferences[Keys.TAP_COUNT].toTapCount() ?: defaults.tapCount,
        sensitivity =
            preferences[Keys.SENSITIVITY_STEP]
                ?.takeIf { it in Sensitivity.MIN_STEP..Sensitivity.MAX_STEP }
                ?.let(::Sensitivity) ?: defaults.sensitivity,
        hapticEnabled = preferences[Keys.HAPTIC_ENABLED] ?: defaults.hapticEnabled,
        enabledGates = GateId.entries.filter { preferences[Keys.gate(it)] ?: true }.toSet(),
        calibration = calibrationOf(preferences),
        onboardingDone = preferences[Keys.ONBOARDING_DONE] ?: defaults.onboardingDone,
    )
}

private fun calibrationOf(preferences: Preferences): CalibrationResult? =
    // Clé manquante (checkNotNull) ou valeur incohérente (require du modèle) : pas de calibration.
    runCatching {
        CalibrationResult(
            threshold = checkNotNull(preferences[Keys.CALIBRATION_THRESHOLD]),
            noiseFloor = checkNotNull(preferences[Keys.CALIBRATION_NOISE_FLOOR]),
            maxGap = checkNotNull(preferences[Keys.CALIBRATION_MAX_GAP_MS]).milliseconds,
            tapCount = checkNotNull(preferences[Keys.CALIBRATION_TAP_COUNT].toTapCount()),
            calibratedAt = Instant.ofEpochMilli(checkNotNull(preferences[Keys.CALIBRATION_DATE_MS])),
        )
    }.getOrNull()

private fun String?.toTapCount(): TapCount? = TapCount.entries.firstOrNull { it.name == this }

/** Clés du DataStore, celles de la SPEC §6. */
internal object Keys {
    val ENABLED = booleanPreferencesKey("enabled")
    val TAP_COUNT = stringPreferencesKey("tap_count")
    val SENSITIVITY_STEP = intPreferencesKey("sensitivity_step")
    val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
    val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    val CALIBRATION_THRESHOLD = floatPreferencesKey("calibration_threshold")
    val CALIBRATION_NOISE_FLOOR = floatPreferencesKey("calibration_noise_floor")
    val CALIBRATION_MAX_GAP_MS = longPreferencesKey("calibration_max_gap_ms")
    val CALIBRATION_TAP_COUNT = stringPreferencesKey("calibration_tap_count")
    val CALIBRATION_DATE_MS = longPreferencesKey("calibration_date_ms")

    /** Clé du garde-fou [gate] : `gate_in_call`, `gate_pocket`, `gate_flat`, `gate_lock_screen`. */
    fun gate(gate: GateId): Preferences.Key<Boolean> = booleanPreferencesKey("gate_${gate.name.lowercase()}")
}
