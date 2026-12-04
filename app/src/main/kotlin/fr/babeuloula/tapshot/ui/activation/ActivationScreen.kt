package fr.babeuloula.tapshot.ui.activation

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import fr.babeuloula.tapshot.ui.system.openAppDetails
import fr.babeuloula.tapshot.ui.system.openBatteryOptimizationSettings
import fr.babeuloula.tapshot.ui.system.openSystemSettings
import fr.babeuloula.tapshot.ui.theme.TapShotTheme

/**
 * Parcours d'activation relié à son ViewModel : ouvre les réglages d'Android, relit l'état au
 * retour, et appelle [onActivated] à la fin du parcours.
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

                ActivationEffect.OpenAppDetails -> {
                    context.openAppDetails()
                }

                ActivationEffect.OpenBatterySettings -> {
                    context.openBatteryOptimizationSettings()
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
 * Parcours d'activation (SPEC §4.1) : activation du service, puis, s'il le faut, l'étape facultative
 * de la batterie. Sans état : tout vient de [state].
 *
 * @param sdkInt version d'Android, injectable pour les tests ; celle du téléphone par défaut. À partir
 * d'Android 13, l'écran ajoute l'étape des paramètres restreints.
 */
@Composable
fun ActivationScreen(
    state: ActivationUiState,
    onEvent: (ActivationEvent) -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (state.step) {
                ActivationStep.SERVICE -> ServiceStep(state, onEvent, sdkInt)
                ActivationStep.BATTERY -> BatteryStep(state.batteryExempt, onEvent)
            }
        }
    }
}

/** Activation du service : pourquoi, ce que TapShot ne fait pas, et le chemin vers les réglages. */
@Composable
private fun ServiceStep(
    state: ActivationUiState,
    onEvent: (ActivationEvent) -> Unit,
    sdkInt: Int,
) {
    Text(stringResource(R.string.activation_title), style = MaterialTheme.typography.headlineSmall)
    Text(stringResource(R.string.activation_why), style = MaterialTheme.typography.bodyLarge)
    Text(stringResource(R.string.activation_promises_title), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.activation_promise_screen), style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.activation_promise_network), style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.activation_promise_permissions), style = MaterialTheme.typography.bodyMedium)
    if (restrictsAccessibilitySettings(sdkInt)) {
        RestrictedSettingsStep(onOpenAppDetails = { onEvent(ActivationEvent.OpenAppDetails) })
    }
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

/**
 * Étape facultative de la batterie (SPEC §4.1, §14) : un constructeur agressif peut arrêter le
 * service d'une app optimisée. On ouvre la liste d'Android sans demander
 * `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` ; l'état est relu au retour.
 */
@Composable
private fun BatteryStep(
    exempt: Boolean,
    onEvent: (ActivationEvent) -> Unit,
) {
    Text(stringResource(R.string.battery_title), style = MaterialTheme.typography.headlineSmall)
    Text(stringResource(R.string.battery_why), style = MaterialTheme.typography.bodyLarge)
    Text(
        stringResource(if (exempt) R.string.battery_state_exempt else R.string.battery_state_optimized),
        style = MaterialTheme.typography.titleMedium,
        color = if (exempt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
    )
    if (exempt) {
        Button(onClick = { onEvent(ActivationEvent.LeaveBatteryStep) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.battery_continue))
        }
    } else {
        Text(stringResource(R.string.battery_steps), style = MaterialTheme.typography.bodyMedium)
        Button(onClick = { onEvent(ActivationEvent.OpenBatterySettings) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.battery_open_settings))
        }
        TextButton(onClick = { onEvent(ActivationEvent.LeaveBatteryStep) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.battery_skip))
        }
    }
}

/**
 * Étape des paramètres restreints (Android 13+) : une app installée hors d'un store ne peut pas
 * activer son service d'accessibilité tant qu'on ne l'y autorise pas depuis sa fiche.
 */
@Composable
private fun RestrictedSettingsStep(onOpenAppDetails: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.activation_restricted_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.activation_restricted_why), style = MaterialTheme.typography.bodyMedium)
        RESTRICTED_SETTINGS_STEPS.forEachIndexed { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.activation_step_number, index + 1),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(stringResource(step), style = MaterialTheme.typography.bodyMedium)
            }
        }
        OutlinedButton(onClick = onOpenAppDetails, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.activation_open_app_details))
        }
    }
}

/** Le chemin vers « Autoriser les paramètres restreints », dans l'ordre. */
private val RESTRICTED_SETTINGS_STEPS =
    listOf(
        R.string.activation_restricted_step_try,
        R.string.activation_restricted_step_app_info,
        R.string.activation_restricted_step_menu,
        R.string.activation_restricted_step_allow,
    )

/** Android 13 (API 33) bride l'accessibilité des apps installées hors d'un store. */
internal fun restrictsAccessibilitySettings(sdkInt: Int): Boolean = sdkInt >= Build.VERSION_CODES.TIRAMISU

@PreviewLightDark
@Composable
private fun ActivationScreenPreview() {
    TapShotTheme(dynamicColor = false) {
        ActivationScreen(ActivationUiState(ServiceState.DISABLED), onEvent = {})
    }
}

@PreviewLightDark
@Composable
private fun BatteryStepPreview() {
    TapShotTheme(dynamicColor = false) {
        ActivationScreen(ActivationUiState(ServiceState.RUNNING, ActivationStep.BATTERY), onEvent = {})
    }
}
