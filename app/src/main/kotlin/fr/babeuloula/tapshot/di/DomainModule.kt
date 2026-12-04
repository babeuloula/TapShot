package fr.babeuloula.tapshot.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.babeuloula.tapshot.domain.gate.GateKeeper
import fr.babeuloula.tapshot.domain.port.BatteryOptimizationStatus
import fr.babeuloula.tapshot.domain.port.SensorStream
import fr.babeuloula.tapshot.domain.port.ServiceStatusRepository
import fr.babeuloula.tapshot.domain.port.SettingsRepository
import fr.babeuloula.tapshot.domain.port.TestMode
import fr.babeuloula.tapshot.domain.service.CalibrationCalculator
import fr.babeuloula.tapshot.domain.usecase.CompleteOnboarding
import fr.babeuloula.tapshot.domain.usecase.HoldTestMode
import fr.babeuloula.tapshot.domain.usecase.IsExemptFromBatteryOptimization
import fr.babeuloula.tapshot.domain.usecase.ObserveServiceState
import fr.babeuloula.tapshot.domain.usecase.ObserveSettings
import fr.babeuloula.tapshot.domain.usecase.RefreshServiceState
import fr.babeuloula.tapshot.domain.usecase.RunCalibration
import fr.babeuloula.tapshot.domain.usecase.SaveCalibration
import fr.babeuloula.tapshot.domain.usecase.TryGesture
import kotlinx.coroutines.CoroutineDispatcher
import java.time.Clock

/** Use cases du domaine utilisés par les écrans, construits sur les ports (le domaine n'a pas d'annotation d'injection). */
@Module
@InstallIn(SingletonComponent::class)
object DomainModule {
    @Provides
    fun provideObserveServiceState(repository: ServiceStatusRepository) = ObserveServiceState(repository)

    @Provides
    fun provideRefreshServiceState(repository: ServiceStatusRepository) = RefreshServiceState(repository)

    @Provides
    fun provideObserveSettings(repository: SettingsRepository) = ObserveSettings(repository)

    @Provides
    fun provideIsExemptFromBatteryOptimization(status: BatteryOptimizationStatus) =
        IsExemptFromBatteryOptimization(status)

    @Provides
    fun provideSaveCalibration(repository: SettingsRepository) = SaveCalibration(repository)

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

    @Provides
    fun provideCompleteOnboarding(repository: SettingsRepository) = CompleteOnboarding(repository)
}
