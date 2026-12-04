package fr.babeuloula.tapshot.ui.activation

import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
 * Parcours d'activation relié à son ViewModel : ouvre les réglages d'accessibilité, relit l'état du
 * service au retour, et appelle [onActivated] dès que le service tourne.
 */
@Composable
fun ActivationRoute(
    onActivated: () -> Unit,
    viewModel: ActivationViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onEvent(ActivationEvent.Resumed) }
    LaunchedEffect(viewModel) {
        viewModel.uiEffects.collect { effect ->
            when (effect) {
                ActivationEffect.OpenAccessibilitySettings -> {
                    context.openSystemSettings(
                        Settings.ACTION_ACCESSIBILITY_SETTINGS,
                    )
                }

                ActivationEffect.Activated -> {
                    onActivated()
                }
            }
        }
    }
    ActivationScreen(state, viewModel::onEvent)
}

/**
 * Activation du service (SPEC §4.1) : pourquoi l'accessibilité, ce que TapShot ne fait pas, et le
 * chemin vers les réglages. Sans état : tout vient de [state].
 */
@Composable
fun ActivationScreen(
    state: ActivationUiState,
    onEvent: (ActivationEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier.fillMaxSize()) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.activation_title), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.activation_why), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.activation_promises_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.activation_promise_screen), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.activation_promise_network), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.activation_promise_permissions), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.activation_steps), style = MaterialTheme.typography.bodyMedium)
            if (state.serviceState == ServiceState.STOPPED) {
                Text(
                    stringResource(R.string.activation_stopped),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(
                onClick = { onEvent(ActivationEvent.OpenAccessibilitySettings) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.activation_open_settings))
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun ActivationScreenPreview() {
    TapShotTheme(dynamicColor = false) {
        ActivationScreen(ActivationUiState(ServiceState.DISABLED), onEvent = {})
    }
}
