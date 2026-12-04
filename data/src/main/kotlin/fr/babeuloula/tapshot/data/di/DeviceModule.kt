package fr.babeuloula.tapshot.data.di

import android.app.KeyguardManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.PowerManager
import android.os.Vibrator
import android.os.VibratorManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fr.babeuloula.tapshot.data.device.AndroidBatteryOptimizationStatus
import fr.babeuloula.tapshot.data.device.AndroidDeviceStateProvider
import fr.babeuloula.tapshot.data.device.AndroidHapticFeedback
import fr.babeuloula.tapshot.data.device.AndroidScreenStateMonitor
import fr.babeuloula.tapshot.domain.port.BatteryOptimizationStatus
import fr.babeuloula.tapshot.domain.port.DeviceStateProvider
import fr.babeuloula.tapshot.domain.port.HapticFeedback
import fr.babeuloula.tapshot.domain.port.ScreenStateMonitor

/**
 * Câblage de l'état du téléphone (appel, verrouillage, écran, SPEC §5.3), sans permission, et de la
 * vibration du geste reconnu (permission `VIBRATE`) et de l'optimisation de la batterie.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DeviceModule {
    @Binds
    abstract fun bindDeviceStateProvider(provider: AndroidDeviceStateProvider): DeviceStateProvider

    @Binds
    abstract fun bindScreenStateMonitor(monitor: AndroidScreenStateMonitor): ScreenStateMonitor

    @Binds
    abstract fun bindBatteryOptimizationStatus(status: AndroidBatteryOptimizationStatus): BatteryOptimizationStatus

    @Binds
    abstract fun bindHapticFeedback(feedback: AndroidHapticFeedback): HapticFeedback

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

        /** Vibreur par défaut : par `VibratorManager` depuis Android 12, directement avant. */
        @Provides
        fun provideVibrator(
            @ApplicationContext context: Context,
        ): Vibrator =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                requireNotNull(context.getSystemService(VibratorManager::class.java)).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                requireNotNull(context.getSystemService(Vibrator::class.java))
            }

        @Provides
        fun providePowerManager(
            @ApplicationContext context: Context,
        ): PowerManager = requireNotNull(context.getSystemService(PowerManager::class.java))
    }
}
