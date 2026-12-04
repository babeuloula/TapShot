package fr.babeuloula.tapshot.data.di

import android.content.Context
import android.hardware.SensorManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fr.babeuloula.tapshot.data.sensor.AndroidSensorStream
import fr.babeuloula.tapshot.domain.port.SensorStream

/** Câblage des capteurs : `SensorStream` lu sur le `SensorManager` d'Android (SPEC §5.3). */
@Module
@InstallIn(SingletonComponent::class)
abstract class SensorModule {
    @Binds
    abstract fun bindSensorStream(stream: AndroidSensorStream): SensorStream

    /** Fournisseurs des services système. */
    companion object {
        @Provides
        fun provideSensorManager(
            @ApplicationContext context: Context,
        ): SensorManager = requireNotNull(context.getSystemService(SensorManager::class.java))
    }
}
