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
import fr.babeuloula.tapshot.domain.usecase.ObserveTileState
import fr.babeuloula.tapshot.domain.usecase.RefreshServiceState
import fr.babeuloula.tapshot.domain.usecase.ToggleEnabled

/**
 * Use cases du domaine pour l'état du service, l'activation et la tuile, construits sur les ports (le domaine
 * n'a pas d'annotation d'injection). Ceux des réglages sont dans [SettingsUseCasesModule], ceux de la
 * calibration et de la zone de test dans [TrialModule].
 */
@Module
@InstallIn(SingletonComponent::class)
object DomainModule {
    @Provides
    fun provideObserveServiceState(repository: ServiceStatusRepository) = ObserveServiceState(repository)

    @Provides
    fun provideRefreshServiceState(repository: ServiceStatusRepository) = RefreshServiceState(repository)

    @Provides
    fun provideObserveTileState(
        serviceStatus: ServiceStatusRepository,
        settings: SettingsRepository,
    ) = ObserveTileState(serviceStatus, settings)

    @Provides
    fun provideToggleEnabled(settings: SettingsRepository) = ToggleEnabled(settings)

    @Provides
    fun provideCompleteOnboarding(repository: SettingsRepository) = CompleteOnboarding(repository)

    @Provides
    fun provideIsExemptFromBatteryOptimization(status: BatteryOptimizationStatus) =
        IsExemptFromBatteryOptimization(status)
}
