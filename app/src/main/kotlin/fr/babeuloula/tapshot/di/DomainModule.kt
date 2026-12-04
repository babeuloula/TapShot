package fr.babeuloula.tapshot.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.babeuloula.tapshot.domain.port.BatteryOptimizationStatus
import fr.babeuloula.tapshot.domain.port.ServiceStatusRepository
import fr.babeuloula.tapshot.domain.port.SettingsRepository
import fr.babeuloula.tapshot.domain.usecase.CompleteOnboarding
import fr.babeuloula.tapshot.domain.usecase.IsExemptFromBatteryOptimization
import fr.babeuloula.tapshot.domain.usecase.ObserveServiceState
import fr.babeuloula.tapshot.domain.usecase.ObserveSettings
import fr.babeuloula.tapshot.domain.usecase.RefreshServiceState
import fr.babeuloula.tapshot.domain.usecase.SaveCalibration
import fr.babeuloula.tapshot.domain.usecase.SetEnabled
import fr.babeuloula.tapshot.domain.usecase.SetGateEnabled
import fr.babeuloula.tapshot.domain.usecase.SetSensitivity
import fr.babeuloula.tapshot.domain.usecase.SetTapCount

/**
 * Use cases du domaine utilisés par les écrans pour l'état du service et les réglages, construits sur
 * les ports (le domaine n'a pas d'annotation d'injection). Ceux de la calibration et de la zone de
 * test sont dans [TrialModule].
 */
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
    fun provideSetEnabled(repository: SettingsRepository) = SetEnabled(repository)

    @Provides
    fun provideSetTapCount(repository: SettingsRepository) = SetTapCount(repository)

    @Provides
    fun provideSetSensitivity(repository: SettingsRepository) = SetSensitivity(repository)

    @Provides
    fun provideSetGateEnabled(repository: SettingsRepository) = SetGateEnabled(repository)

    @Provides
    fun provideSaveCalibration(repository: SettingsRepository) = SaveCalibration(repository)

    @Provides
    fun provideCompleteOnboarding(repository: SettingsRepository) = CompleteOnboarding(repository)

    @Provides
    fun provideIsExemptFromBatteryOptimization(status: BatteryOptimizationStatus) =
        IsExemptFromBatteryOptimization(status)
}
