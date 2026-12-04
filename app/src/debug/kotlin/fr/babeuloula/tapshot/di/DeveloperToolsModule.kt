package fr.babeuloula.tapshot.di

import android.content.Context
import android.os.Build
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fr.babeuloula.tapshot.debug.trace.TraceFileStore
import fr.babeuloula.tapshot.debug.trace.TraceRecorderViewModel
import java.io.File
import javax.inject.Named

/** Outils développeur, debug seulement (SPEC §10) : dossier des traces et description de l'appareil. */
@Module
@InstallIn(SingletonComponent::class)
object DeveloperToolsModule {
    @Provides
    @Named(TraceFileStore.TRACES_DIRECTORY)
    fun provideTracesDirectory(
        @ApplicationContext context: Context,
    ): File = File(context.filesDir, TraceFileStore.TRACES_DIRECTORY)

    @Provides
    @Named(TraceRecorderViewModel.DEVICE)
    fun provideTraceDevice(): String = "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.SDK_INT})"
}
