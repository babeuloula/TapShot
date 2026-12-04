package fr.babeuloula.tapshot.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.babeuloula.tapshot.data.sensor.AndroidSensorStream
import fr.babeuloula.tapshot.debug.replay.SwitchableSensorStream
import fr.babeuloula.tapshot.domain.port.SensorStream
import javax.inject.Named

/**
 * Debug : la détection écoute une source commutable, qui rejoue une trace à la demande (SPEC §5.6) ;
 * l'enregistreur de traces, lui, écoute toujours les vrais capteurs ([DEVICE_SENSORS]).
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class SensorStreamModule {
    @Binds
    abstract fun bindSensorStream(stream: SwitchableSensorStream): SensorStream

    @Binds
    @Named(DEVICE_SENSORS)
    abstract fun bindDeviceSensors(stream: AndroidSensorStream): SensorStream

    /** Qualificateurs. */
    companion object {
        /** Les vrais capteurs du téléphone, même pendant un rejeu. */
        const val DEVICE_SENSORS: String = "deviceSensors"
    }
}
