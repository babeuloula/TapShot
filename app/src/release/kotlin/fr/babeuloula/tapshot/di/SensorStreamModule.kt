package fr.babeuloula.tapshot.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.babeuloula.tapshot.data.sensor.AndroidSensorStream
import fr.babeuloula.tapshot.domain.port.SensorStream

/** Release : la détection écoute les vrais capteurs du téléphone. */
@Module
@InstallIn(SingletonComponent::class)
abstract class SensorStreamModule {
    @Binds
    abstract fun bindSensorStream(stream: AndroidSensorStream): SensorStream
}
