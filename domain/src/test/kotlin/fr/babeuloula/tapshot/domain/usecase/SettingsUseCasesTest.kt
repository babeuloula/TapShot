package fr.babeuloula.tapshot.domain.usecase

import fr.babeuloula.tapshot.domain.fixtures.FakeSettingsRepository
import fr.babeuloula.tapshot.domain.model.CalibrationResult
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.Settings
import fr.babeuloula.tapshot.domain.model.TapCount
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsUseCasesTest {
    private val repository = FakeSettingsRepository()

    @Test
    fun `each setter changes only its own setting`() =
        runTest {
            SetEnabled(repository)(false)
            SetTapCount(repository)(TapCount.TWO)
            SetSensitivity(repository)(Sensitivity(0))
            SetHapticEnabled(repository)(false)
            SetGateEnabled(repository)(GateId.FLAT, false)

            assertEquals(
                Settings(
                    enabled = false,
                    tapCount = TapCount.TWO,
                    sensitivity = Sensitivity(0),
                    hapticEnabled = false,
                    enabledGates = GateId.entries.toSet() - GateId.FLAT,
                ),
                repository.settings.value,
            )
        }

    @Test
    fun `saves a calibration`() =
        runTest {
            val calibration = CalibrationResult(4f, 0.1f, 400.milliseconds, TapCount.THREE, Instant.EPOCH)

            SaveCalibration(repository)(calibration)

            assertEquals(calibration, repository.settings.value.calibration)
        }

    @Test
    fun `completes the onboarding`() =
        runTest {
            CompleteOnboarding(repository)()

            assertEquals(true, repository.settings.value.onboardingDone)
        }

    @Test
    fun `observes only real changes`() =
        runTest {
            val seen = mutableListOf<Settings>()
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    ObserveSettings(repository)().collect {
                        seen +=
                            it
                    }
                }

            SetEnabled(repository)(true)
            SetEnabled(repository)(false)
            job.cancel()

            assertEquals(2, seen.size)
            assertFalse(seen.last().enabled)
        }
}
