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
    fun provideCompleteOnboarding(repository: SettingsRepository) = CompleteOnboarding(repository)
}
