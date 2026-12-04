package fr.babeuloula.tapshot.ui.about

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.babeuloula.tapshot.AppInfo
import fr.babeuloula.tapshot.DeveloperOptions
import javax.inject.Inject

/** « À propos et confidentialité » (SPEC §4.2, §13) : un état fixe, tiré de l'application installée. */
@HiltViewModel
class AboutViewModel
    @Inject
    constructor(
        appInfo: AppInfo,
        developerOptions: DeveloperOptions,
    ) : ViewModel() {
        /** État de l'écran. */
        val uiState: AboutUiState =
            AboutUiState(
                version = appInfo.version,
                repository = appInfo.repository,
                developerTools = developerOptions.developerTools,
            )
    }

/**
 * État de « À propos ».
 *
 * @property version nom de version.
 * @property repository adresse du dépôt du code source.
 * @property developerTools activité des outils développeur, `null` en release.
 */
data class AboutUiState(
    val version: String,
    val repository: String = AppInfo.REPOSITORY,
    val developerTools: String? = null,
)
