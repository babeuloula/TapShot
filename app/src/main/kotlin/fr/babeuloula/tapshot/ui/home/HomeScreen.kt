package fr.babeuloula.tapshot.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.babeuloula.tapshot.R
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.ui.theme.TapShotTheme
import kotlin.math.roundToInt

/** Écran principal relié à son ViewModel ; l'état du service est relu à chaque retour au premier plan. */
@Composable
fun HomeRoute(
    navigation: HomeNavigation,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onEvent(HomeEvent.Resumed) }
    HomeScreen(state, viewModel::onEvent, navigation)
}

/**
 * Écran principal (SPEC §4.2) : état du geste, interrupteur général, nombre de taps, calibration et
 * zone de test. Sans état : tout vient de [state]. Rien ne s'affiche sous le titre tant que l'état n'est
 * pas lu ([state] `null`).
 */
@Composable
fun HomeScreen(
    state: HomeUiState?,
    onEvent: (HomeEvent) -> Unit,
    navigation: HomeNavigation,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(text = stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state != null) {
                StatusCard(state.status, navigation.onOpenActivation)
                EnabledSwitch(state.enabled) { onEvent(HomeEvent.ChangeEnabled(it)) }
                TapCountChoice(state.tapCount) { onEvent(HomeEvent.SelectTapCount(it)) }
                SensitivitySlider(state.sensitivity) { onEvent(HomeEvent.SelectSensitivity(it)) }
                CalibrationSection(state, navigation.onOpenCalibration)
                OutlinedButton(onClick = navigation.onOpenTestZone, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.home_try))
                }
            }
        }
    }
}

/** Carte d'état : actif, en pause, ou service à (ré)activer avec le lien vers l'activation. */
@Composable
private fun StatusCard(
    status: GestureStatus,
    onOpenActivation: () -> Unit,
) {
    val colors =
        when (status) {
            GestureStatus.ACTIVE -> {
                CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            }

            GestureStatus.PAUSED -> {
                CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            }

            GestureStatus.SERVICE_STOPPED, GestureStatus.SERVICE_DISABLED -> {
                CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            }
        }
    Card(colors = colors, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = stringResource(status.label), style = MaterialTheme.typography.bodyLarge)
            if (status == GestureStatus.SERVICE_STOPPED || status == GestureStatus.SERVICE_DISABLED) {
                Button(onClick = onOpenActivation, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.home_open_activation))
                }
            }
        }
    }
}

/** Interrupteur général : le même état que la tuile des réglages rapides (SPEC §4.2). */
@Composable
private fun EnabledSwitch(
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(value = enabled, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(stringResource(R.string.home_enabled), style = MaterialTheme.typography.titleMedium)
        Switch(checked = enabled, onCheckedChange = null)
    }
}

/** Choix 2 taps / 3 taps, en boutons segmentés Material 3. */
@Composable
private fun TapCountChoice(
    selected: TapCount,
    onSelect: (TapCount) -> Unit,
) {
    Text(stringResource(R.string.home_tap_count), style = MaterialTheme.typography.titleMedium)
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        TapCount.entries.forEachIndexed { index, tapCount ->
            SegmentedButton(
                selected = tapCount == selected,
                onClick = { onSelect(tapCount) },
                shape = SegmentedButtonDefaults.itemShape(index, TapCount.entries.size),
            ) {
                Text(pluralStringResource(R.plurals.tap_count, tapCount.taps, tapCount.taps))
            }
        }
    }
}

/**
 * Curseur de sensibilité à cinq crans (SPEC §3.4) : vers la droite, plus sensible (seuil plus bas,
 * ADR 0008). Seul un changement de cran est transmis, pas chaque position du doigt.
 */
@Composable
private fun SensitivitySlider(
    sensitivity: Sensitivity,
    onSelect: (Sensitivity) -> Unit,
) {
    val description =
        stringResource(R.string.home_sensitivity_step, sensitivity.step + 1, Sensitivity.MAX_STEP + 1)
    Text(stringResource(R.string.home_sensitivity), style = MaterialTheme.typography.titleMedium)
    Slider(
        value = sensitivity.step.toFloat(),
        onValueChange = { value ->
            val step = value.roundToInt()
            if (step != sensitivity.step) onSelect(Sensitivity(step))
        },
        valueRange = Sensitivity.MIN_STEP.toFloat()..Sensitivity.MAX_STEP.toFloat(),
        steps = Sensitivity.MAX_STEP - Sensitivity.MIN_STEP - 1,
        modifier = Modifier.semantics { stateDescription = description },
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(stringResource(R.string.home_sensitivity_low), style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.home_sensitivity_high), style = MaterialTheme.typography.bodySmall)
    }
}

/** Où en est la calibration, et le bouton pour la (re)faire (SPEC §3.4). */
@Composable
private fun CalibrationSection(
    state: HomeUiState,
    onOpenCalibration: () -> Unit,
) {
    val taps = pluralStringResource(R.plurals.tap_count, state.tapCount.taps, state.tapCount.taps)
    val status =
        when {
            state.calibrationOutdated -> stringResource(R.string.home_calibration_outdated, taps)
            state.calibrated -> stringResource(R.string.home_calibration_done, taps)
            else -> stringResource(R.string.home_calibration_none)
        }
    Text(
        text = status,
        style = MaterialTheme.typography.bodyMedium,
        color =
            if (state.calibrationOutdated) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
    )
    OutlinedButton(onClick = onOpenCalibration, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(if (state.calibrated) R.string.home_recalibrate else R.string.home_calibrate))
    }
}

/** Message de chaque état du geste. */
private val GestureStatus.label: Int
    get() =
        when (this) {
            GestureStatus.ACTIVE -> R.string.service_state_running
            GestureStatus.PAUSED -> R.string.gesture_paused
            GestureStatus.SERVICE_STOPPED -> R.string.service_state_stopped
            GestureStatus.SERVICE_DISABLED -> R.string.service_state_disabled
        }

@PreviewLightDark
@Composable
private fun HomeScreenPreview() {
    TapShotTheme(dynamicColor = false) {
        HomeScreen(HomeUiState(ServiceState.RUNNING, calibrated = true), onEvent = {}, navigation = HomeNavigation())
    }
}

@PreviewLightDark
@Composable
private fun HomeScreenServiceOffPreview() {
    TapShotTheme(dynamicColor = false) {
        HomeScreen(HomeUiState(ServiceState.DISABLED), onEvent = {}, navigation = HomeNavigation())
    }
}
