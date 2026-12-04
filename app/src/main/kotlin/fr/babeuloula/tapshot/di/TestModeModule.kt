package fr.babeuloula.tapshot.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.babeuloula.tapshot.domain.port.TestMode
import fr.babeuloula.tapshot.service.InMemoryTestMode

/** Mode test partagé par la calibration, la zone de test et le service (ADR 0023). */
@Module
@InstallIn(SingletonComponent::class)
abstract class TestModeModule {
    @Binds
    abstract fun bindTestMode(testMode: InMemoryTestMode): TestMode
}
