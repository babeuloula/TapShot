package fr.babeuloula.tapshot.data.di

import android.app.KeyguardManager
import android.content.Context
import android.media.AudioManager
import android.os.PowerManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fr.babeuloula.tapshot.data.device.AndroidDeviceStateProvider
import fr.babeuloula.tapshot.data.device.AndroidScreenStateMonitor
import fr.babeuloula.tapshot.domain.port.DeviceStateProvider
import fr.babeuloula.tapshot.domain.port.ScreenStateMonitor

/** Câblage de l'état du téléphone : appel, verrouillage, écran (SPEC §5.3), sans permission. */
@Module
@InstallIn(SingletonComponent::class)
abstract class DeviceModule {
    @Binds
    abstract fun bindDeviceStateProvider(provider: AndroidDeviceStateProvider): DeviceStateProvider

    @Binds
    abstract fun bindScreenStateMonitor(monitor: AndroidScreenStateMonitor): ScreenStateMonitor

    /** Fournisseurs des services système. */
    companion object {
        @Provides
        fun provideAudioManager(
            @ApplicationContext context: Context,
        ): AudioManager = requireNotNull(context.getSystemService(AudioManager::class.java))

        @Provides
        fun provideKeyguardManager(
            @ApplicationContext context: Context,
        ): KeyguardManager = requireNotNull(context.getSystemService(KeyguardManager::class.java))

        @Provides
        fun providePowerManager(
            @ApplicationContext context: Context,
        ): PowerManager = requireNotNull(context.getSystemService(PowerManager::class.java))
    }
}
