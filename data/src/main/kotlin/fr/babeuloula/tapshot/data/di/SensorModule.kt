package fr.babeuloula.tapshot.data.di

import android.content.Context
import android.hardware.SensorManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/**
 * Service des capteurs d'Android. `SensorStream` est lié dans `:app`, par variante : les vrais
 * capteurs en release, une source qui peut aussi rejouer une trace en debug (SPEC §5.6, ADR 0016).
 */
@Module
@InstallIn(SingletonComponent::class)
object SensorModule {
    @Provides
    fun provideSensorManager(
        @ApplicationContext context: Context,
    ): SensorManager = requireNotNull(context.getSystemService(SensorManager::class.java))
}
