package fr.babeuloula.tapshot.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fr.babeuloula.tapshot.data.settings.DataStoreSettingsRepository
import fr.babeuloula.tapshot.domain.port.SettingsRepository
import javax.inject.Singleton

/**
 * Câblage des réglages : un seul DataStore pour toute l'application (DataStore refuse deux
 * instances sur le même fichier), lu par `DataStoreSettingsRepository`.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class SettingsModule {
    @Binds
    abstract fun bindSettingsRepository(repository: DataStoreSettingsRepository): SettingsRepository

    /** Fournisseur du DataStore. */
    companion object {
        /** Fichier `settings.preferences_pb` dans le stockage privé de l'application. */
        private const val FILE_NAME = "settings"

        @Provides
        @Singleton
        fun provideSettingsDataStore(
            @ApplicationContext context: Context,
        ): DataStore<Preferences> = PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(FILE_NAME) }
    }
}
