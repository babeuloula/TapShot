package fr.babeuloula.tapshot.ui.about

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import fr.babeuloula.tapshot.R
import fr.babeuloula.tapshot.ui.system.openAppLocaleSettings
import fr.babeuloula.tapshot.ui.system.openWebPage
import fr.babeuloula.tapshot.ui.theme.TapShotTheme

/** « À propos » relié à son ViewModel ; les liens ouvrent le navigateur, le choix de langue, les outils. */
@Composable
fun AboutRoute(viewModel: AboutViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val state = viewModel.uiState
    AboutScreen(
        state = state,
        actions =
            AboutActions(
                onOpenRepository = { context.openWebPage(state.repository) },
                onOpenLanguage = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) context.openAppLocaleSettings()
                },
                onOpenDeveloperTools = {
                    state.developerTools?.let {
                        context.startActivity(
                            Intent().setClassName(context, it).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                },
            ),
    )
}

/**
 * « À propos et confidentialité » (SPEC §4.2, §13) : version, licence et code source, ce que TapShot
 * fait et ne fait pas, chaque permission et pourquoi, la langue et, en debug, les outils développeur.
 * Sans état : tout vient de [state].
 *
 * @param sdkInt version d'Android, injectable pour les tests ; le choix de langue par application
 * n'existe qu'à partir d'Android 13.
 */
@Composable
fun AboutScreen(
    state: AboutUiState,
    actions: AboutActions,
    modifier: Modifier = Modifier,
    sdkInt: Int = Build.VERSION.SDK_INT,
) {
    Scaffold(modifier = modifier.fillMaxSize()) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.about_title), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.about_version, state.version), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.about_license), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = actions.onOpenRepository, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.about_source_code))
            }
            Section(R.string.about_privacy_title, PRIVACY)
            Section(R.string.about_permissions_title, PERMISSIONS)
            Text(stringResource(R.string.about_language_title), style = MaterialTheme.typography.titleMedium)
            if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
                OutlinedButton(onClick = actions.onOpenLanguage, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.about_language_choose))
                }
            } else {
                Text(stringResource(R.string.about_language_system), style = MaterialTheme.typography.bodyMedium)
            }
            if (state.developerTools != null) {
                OutlinedButton(onClick = actions.onOpenDeveloperTools, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.about_developer_tools))
                }
            }
        }
    }
}

/**
 * Actions de « À propos ».
 *
 * @property onOpenRepository ouvre le dépôt du code source dans le navigateur.
 * @property onOpenLanguage ouvre le choix de langue de l'application (Android 13+).
 * @property onOpenDeveloperTools ouvre les outils développeur (debug).
 */
data class AboutActions(
    val onOpenRepository: () -> Unit = {},
    val onOpenLanguage: () -> Unit = {},
    val onOpenDeveloperTools: () -> Unit = {},
)

@Composable
private fun Section(
    title: Int,
    lines: List<Int>,
) {
    Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
    lines.forEach { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium) }
}

/** Ce que TapShot ne fait pas (SPEC §0, §13). */
private val PRIVACY =
    listOf(
        R.string.about_privacy_network,
        R.string.about_privacy_screen,
        R.string.about_privacy_screenshots,
        R.string.about_privacy_settings,
    )

/** Chaque accès demandé, et pourquoi. */
private val PERMISSIONS =
    listOf(
        R.string.about_permission_vibrate,
        R.string.about_permission_accessibility,
        R.string.about_permission_sensors,
    )

@PreviewLightDark
@Composable
private fun AboutScreenPreview() {
    TapShotTheme(dynamicColor = false) {
        AboutScreen(AboutUiState(version = "1.0.0"), AboutActions())
    }
}
