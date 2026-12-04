package fr.babeuloula.tapshot.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.babeuloula.tapshot.domain.port.ServiceStatusRepository
import fr.babeuloula.tapshot.service.AndroidServiceStatusRepository

/** État du service d'accessibilité, lu par l'interface (SPEC §5.5). */
@Module
@InstallIn(SingletonComponent::class)
abstract class ServiceModule {
    @Binds
    abstract fun bindServiceStatusRepository(repository: AndroidServiceStatusRepository): ServiceStatusRepository
}
