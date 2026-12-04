package fr.babeuloula.tapshot.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.babeuloula.tapshot.domain.gate.GateKeeper
import fr.babeuloula.tapshot.domain.port.SensorStream
import fr.babeuloula.tapshot.domain.port.SettingsRepository
import fr.babeuloula.tapshot.domain.port.TestMode
import fr.babeuloula.tapshot.domain.service.CalibrationCalculator
import fr.babeuloula.tapshot.domain.usecase.HoldTestMode
import fr.babeuloula.tapshot.domain.usecase.RunCalibration
import fr.babeuloula.tapshot.domain.usecase.TryGesture
import kotlinx.coroutines.CoroutineDispatcher
import java.time.Clock

/** Use cases des écrans où l'on essaie le geste, en mode test : calibration et zone de test (ADR 0023, 0024). */
@Module
@InstallIn(SingletonComponent::class)
object TrialModule {
    @Provides
    fun provideHoldTestMode(testMode: TestMode) = HoldTestMode(testMode)

    @Provides
    fun provideRunCalibration(
        sensors: SensorStream,
        clock: Clock,
        @DefaultDispatcher dispatcher: CoroutineDispatcher,
    ) = RunCalibration(sensors, CalibrationCalculator(clock), dispatcher)

    @Provides
    fun provideTryGesture(
        settings: SettingsRepository,
        sensors: SensorStream,
        gateKeeper: GateKeeper,
        @DefaultDispatcher dispatcher: CoroutineDispatcher,
    ) = TryGesture(settings, sensors, gateKeeper, dispatcher)
}
