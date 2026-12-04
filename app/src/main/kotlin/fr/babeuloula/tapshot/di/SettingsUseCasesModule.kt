package fr.babeuloula.tapshot.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.babeuloula.tapshot.domain.gate.allGates
import fr.babeuloula.tapshot.domain.port.SensorStream
import fr.babeuloula.tapshot.domain.port.SettingsRepository
import fr.babeuloula.tapshot.domain.usecase.ObserveSettings
import fr.babeuloula.tapshot.domain.usecase.SaveCalibration
import fr.babeuloula.tapshot.domain.usecase.SetEnabled
import fr.babeuloula.tapshot.domain.usecase.SetGateEnabled
import fr.babeuloula.tapshot.domain.usecase.SetHapticEnabled
import fr.babeuloula.tapshot.domain.usecase.SetSensitivity
import fr.babeuloula.tapshot.domain.usecase.SetTapCount
import fr.babeuloula.tapshot.domain.usecase.UnavailableGates

/** Use cases des réglages (SPEC §6) : lecture, modification, garde-fous disponibles sur l'appareil. */
@Module
@InstallIn(SingletonComponent::class)
object SettingsUseCasesModule {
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
    fun provideSetHapticEnabled(repository: SettingsRepository) = SetHapticEnabled(repository)

    @Provides
    fun provideSaveCalibration(repository: SettingsRepository) = SaveCalibration(repository)

    @Provides
    fun provideUnavailableGates(sensors: SensorStream) = UnavailableGates(allGates(), sensors)
}
