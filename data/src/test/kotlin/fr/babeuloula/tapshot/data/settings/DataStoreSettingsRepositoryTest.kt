package fr.babeuloula.tapshot.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds

/** Intégration DataStore (SPEC §6) sur un vrai fichier : défauts, écriture et relecture, redémarrage. */
class DataStoreSettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scopes = mutableListOf<CoroutineScope>()
    private val file by lazy { File(folder.root, "settings.preferences_pb") }

    @After
    fun closeDataStores() {
        scopes.forEach { it.cancel() }
    }

    @Test
    fun `starts from the defaults of the specification`() =
        runBlocking {
            assertEquals(Settings(), repository().observeSettings().first())
        }

    @Test
    fun `writes then reads back every setting`() =
        runBlocking {
            val repository = repository()

            repository.setEnabled(false)
            repository.setTapCount(TapCount.TWO)
            repository.setSensitivity(Sensitivity(4))
            repository.setHapticEnabled(false)
            repository.setGateEnabled(GateId.POCKET, false)
            repository.setGateEnabled(GateId.LOCK_SCREEN, false)
            repository.setOnboardingDone()

            assertEquals(
                Settings(
                    enabled = false,
                    tapCount = TapCount.TWO,
                    sensitivity = Sensitivity(4),
                    hapticEnabled = false,
                    enabledGates = setOf(GateId.IN_CALL, GateId.FLAT),
                    onboardingDone = true,
                ),
                repository.observeSettings().first(),
            )
        }

    @Test
    fun `turns a gate back on`() =
        runBlocking {
            val repository = repository()
            repository.setGateEnabled(GateId.FLAT, false)
            repository.setGateEnabled(GateId.FLAT, true)

            assertEquals(GateId.entries.toSet(), repository.observeSettings().first().enabledGates)
        }

    @Test
    fun `has no calibration until one is saved, then keeps it`() =
        runBlocking {
            val repository = repository()
            assertNull(repository.observeSettings().first().calibration)

            repository.saveCalibration(CALIBRATION)

            assertEquals(CALIBRATION, repository.observeSettings().first().calibration)
        }

    @Test
    fun `keeps everything across a restart`() =
        runBlocking {
            val before = repository()
            before.setTapCount(TapCount.TWO)
            before.saveCalibration(CALIBRATION)
            scopes.removeAt(scopes.lastIndex).cancel()

            val after = repository().observeSettings().first()

            assertEquals(TapCount.TWO, after.tapCount)
            assertEquals(CALIBRATION, after.calibration)
        }

    @Test
    fun `stores the keys of the specification`() =
        runBlocking {
            val dataStore = dataStore()
            DataStoreSettingsRepository(dataStore).apply {
                setTapCount(TapCount.TWO)
                setSensitivity(Sensitivity(1))
                setGateEnabled(GateId.IN_CALL, false)
            }

            val stored =
                dataStore.data
                    .first()
                    .asMap()
                    .keys
                    .map { it.name }
                    .toSet()

            assertEquals(setOf("tap_count", "sensitivity_step", "gate_in_call"), stored)
        }

    @Test
    fun `falls back to the defaults for values it cannot read`() =
        runBlocking {
            val dataStore = dataStore()
            dataStore.edit {
                it[stringPreferencesKey("tap_count")] = "FOUR"
                it[intPreferencesKey("sensitivity_step")] = 9
            }

            val settings = DataStoreSettingsRepository(dataStore).observeSettings().first()

            assertEquals(TapCount.THREE, settings.tapCount)
            assertEquals(Sensitivity.DEFAULT, settings.sensitivity)
        }

    @Test
    fun `ignores an incomplete or inconsistent calibration`() =
        runBlocking {
            val dataStore = dataStore()
            val repository = DataStoreSettingsRepository(dataStore)
            dataStore.edit { it[floatPreferencesKey("calibration_threshold")] = 4f }
            assertNull(repository.observeSettings().first().calibration)

            repository.saveCalibration(CALIBRATION)
            dataStore.edit { it[longPreferencesKey("calibration_max_gap_ms")] = 2_000L }

            assertNull(repository.observeSettings().first().calibration)
        }

    private fun repository() = DataStoreSettingsRepository(dataStore())

    private fun dataStore(): DataStore<Preferences> {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob()).also { scopes += it }
        return PreferenceDataStoreFactory.create(scope = scope) { file }
    }

    private companion object {
        val CALIBRATION =
            CalibrationResult(
                threshold = 4.2f,
                noiseFloor = 0.11f,
                maxGap = 380.milliseconds,
                tapCount = TapCount.THREE,
                calibratedAt = Instant.parse("2026-12-04T10:00:00Z"),
            )
    }
}
