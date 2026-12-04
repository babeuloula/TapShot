package fr.babeuloula.tapshot.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.babeuloula.tapshot.DeveloperOptions

/** Options développeur de la variante debug : tout est montré. */
@Module
@InstallIn(SingletonComponent::class)
object DeveloperOptionsModule {
    @Provides
    fun provideDeveloperOptions(): DeveloperOptions = DeveloperOptions(signalGraph = true)
}
