package fr.babeuloula.tapshot.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fr.babeuloula.tapshot.AppInfo

/** Informations sur l'application, lues dans le manifeste installé. */
@Module
@InstallIn(SingletonComponent::class)
object AppInfoModule {
    @Provides
    fun provideAppInfo(
        @ApplicationContext context: Context,
    ): AppInfo =
        AppInfo(
            version =
                context.packageManager
                    .getPackageInfo(context.packageName, 0)
                    .versionName
                    .orEmpty(),
        )
}
