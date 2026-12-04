package fr.babeuloula.tapshot.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.babeuloula.tapshot.domain.gate.GateKeeper
import fr.babeuloula.tapshot.domain.gate.allGates
import fr.babeuloula.tapshot.domain.port.DeviceStateProvider
import fr.babeuloula.tapshot.domain.port.GestureAction
import fr.babeuloula.tapshot.domain.port.HapticFeedback
import fr.babeuloula.tapshot.domain.port.ScreenStateMonitor
import fr.babeuloula.tapshot.domain.port.SensorStream
import fr.babeuloula.tapshot.domain.port.SettingsRepository
import fr.babeuloula.tapshot.domain.port.TestMode
import fr.babeuloula.tapshot.domain.service.GestureResponse
import fr.babeuloula.tapshot.domain.usecase.RunGestureDetection
import fr.babeuloula.tapshot.service.ScreenshotAction
import kotlinx.coroutines.CoroutineDispatcher

/**
 * Assemblage de la détection (SPEC §5.6) : le domaine n'utilise pas d'annotation d'injection, ses
 * services et use cases sont donc construits ici, à partir des ports liés par `:data` et `:app`.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DetectionModule {
    @Binds
    abstract fun bindGestureAction(action: ScreenshotAction): GestureAction

    /** Fournisseurs des objets du domaine. */
    companion object {
        @Provides
        fun provideGateKeeper(deviceState: DeviceStateProvider): GateKeeper = GateKeeper(allGates(), deviceState)

        @Provides
        fun provideGestureResponse(
            haptic: HapticFeedback,
            action: GestureAction,
            testMode: TestMode,
        ): GestureResponse = GestureResponse(haptic, action, testMode)

        @Provides
        fun provideRunGestureDetection(
            settings: SettingsRepository,
            screen: ScreenStateMonitor,
            sensors: SensorStream,
            gateKeeper: GateKeeper,
            response: GestureResponse,
            @DefaultDispatcher dispatcher: CoroutineDispatcher,
        ): RunGestureDetection = RunGestureDetection(settings, screen, sensors, gateKeeper, response, dispatcher)
    }
}
