package fr.babeuloula.tapshot.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.babeuloula.tapshot.R
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.ui.theme.TapShotTheme

/**
 * Accueil relié à son ViewModel : l'état du service est relu à chaque retour dans l'application.
 *
 * @param onOpenActivation ouvre le parcours d'activation, quand le service ne tourne pas.
 */
@Composable
fun HomeRoute(
    onOpenActivation: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onEvent(HomeEvent.Resumed) }
    HomeScreen(state, onOpenActivation)
}

/**
 * Accueil provisoire de l'alpha : nom, rôle de l'application et état du service. L'activation
 * (epic 6) et l'écran principal (epic 8) prendront sa place.
 */
@Composable
fun HomeScreen(
    state: HomeUiState?,
    onOpenActivation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state?.let { ServiceStateCard(it.serviceState) }
            if (state != null && state.serviceState != ServiceState.RUNNING) {
                Button(onClick = onOpenActivation, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.home_open_activation))
                }
            }
        }
    }
}

@Composable
private fun ServiceStateCard(state: ServiceState) {
    val colors =
        when (state) {
            ServiceState.RUNNING -> {
                CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            }

            ServiceState.STOPPED, ServiceState.DISABLED -> {
                CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            }
        }
    Card(colors = colors, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(state.label),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(16.dp),
        )
    }
}

/** Message de chaque état du service. */
private val ServiceState.label: Int
    get() =
        when (this) {
            ServiceState.RUNNING -> R.string.service_state_running
            ServiceState.STOPPED -> R.string.service_state_stopped
            ServiceState.DISABLED -> R.string.service_state_disabled
        }

@PreviewLightDark
@Composable
private fun HomeScreenPreview() {
    TapShotTheme(dynamicColor = false) {
        HomeScreen(HomeUiState(ServiceState.STOPPED), onOpenActivation = {})
    }
}
