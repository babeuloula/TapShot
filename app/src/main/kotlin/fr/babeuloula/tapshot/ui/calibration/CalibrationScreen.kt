package fr.babeuloula.tapshot.ui.calibration

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.babeuloula.tapshot.R
import fr.babeuloula.tapshot.domain.model.CalibrationOutcome
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.model.Verification
import fr.babeuloula.tapshot.domain.usecase.RunCalibration
import fr.babeuloula.tapshot.ui.theme.TapShotTheme
import kotlin.math.roundToInt

/**
 * Calibration reliée à son ViewModel : le service passe en mode test tant que l'écran est au premier
 * plan, et [onDone] est appelé une fois la calibration enregistrée.
 */
@Composable
fun CalibrationRoute(
    onDone: () -> Unit,
    viewModel: CalibrationViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        viewModel.onEvent(CalibrationEvent.Started)
        onStopOrDispose { viewModel.onEvent(CalibrationEvent.Stopped) }
    }
    LaunchedEffect(viewModel) {
        viewModel.uiEffects.collect { effect ->
            when (effect) {
                CalibrationEffect.Saved -> onDone()
            }
        }
    }
    CalibrationScreen(state, viewModel::onEvent)
}

/** Calibration du geste (SPEC §3.4, §4.3), une étape à la fois. Sans état : tout vient de [state]. */
@Composable
fun CalibrationScreen(
    state: CalibrationUiState,
    onEvent: (CalibrationEvent) -> Unit,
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
            Text(stringResource(R.string.calibration_title), style = MaterialTheme.typography.headlineSmall)
            when (state.step) {
                CalibrationStep.INTRO -> IntroStep(state.tapCount, onEvent)
                CalibrationStep.STILL -> StillStep(state.stillProgress)
                CalibrationStep.GESTURES -> GesturesStep(state)
                CalibrationStep.VERIFY -> VerifyStep(state.verification, onEvent)
                CalibrationStep.FAILED -> FailedStep(state.failure, onEvent)
            }
        }
    }
}

@Composable
private fun IntroStep(
    tapCount: TapCount,
    onEvent: (CalibrationEvent) -> Unit,
) {
    Text(stringResource(R.string.calibration_intro), style = MaterialTheme.typography.bodyLarge)
    GestureAnimation(tapCount)
    Text(stringResource(R.string.calibration_no_screenshot), style = MaterialTheme.typography.bodyMedium)
    Button(onClick = { onEvent(CalibrationEvent.Start) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.calibration_start))
    }
}

@Composable
private fun StillStep(progress: Double) {
    Text(stringResource(R.string.calibration_still_title), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.calibration_still_hint), style = MaterialTheme.typography.bodyMedium)
    LinearProgressIndicator(progress = { progress.toFloat() }, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun GesturesStep(state: CalibrationUiState) {
    val taps = taps(state.tapCount)
    Text(
        pluralStringResource(
            R.plurals.calibration_gestures_title,
            state.requiredGestures,
            taps,
            state.requiredGestures,
        ),
        style = MaterialTheme.typography.titleMedium,
    )
    Text(stringResource(R.string.calibration_gestures_hint), style = MaterialTheme.typography.bodyMedium)
    GestureAnimation(state.tapCount)
    Text(
        pluralStringResource(R.plurals.calibration_taps_detected, state.taps, state.taps),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(
        stringResource(
            R.string.calibration_gesture_progress,
            state.gestures.coerceAtMost(state.requiredGestures),
            state.requiredGestures,
        ),
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
private fun VerifyStep(
    verification: Verification?,
    onEvent: (CalibrationEvent) -> Unit,
) {
    Text(stringResource(R.string.calibration_verify_title), style = MaterialTheme.typography.titleMedium)
    val attempts = verification?.attempts ?: 0
    val successes = verification?.successes ?: 0
    val required = verification?.required ?: RunCalibration.VERIFICATION_ATTEMPTS
    Text(
        pluralStringResource(R.plurals.calibration_verify_hint, required, required),
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(
        pluralStringResource(R.plurals.calibration_verify_score, successes, successes, attempts),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.primary,
    )
    if (verification?.isComplete == true) {
        Text(
            stringResource(R.string.calibration_verify_rate, (PERCENT * successes / required.toDouble()).roundToInt()),
            style = MaterialTheme.typography.titleMedium,
        )
        if (successes < required) {
            Text(stringResource(R.string.calibration_verify_missed), style = MaterialTheme.typography.bodyMedium)
        }
        Button(onClick = { onEvent(CalibrationEvent.Save) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.calibration_save))
        }
    }
    OutlinedButton(onClick = { onEvent(CalibrationEvent.Restart) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.calibration_restart))
    }
}

@Composable
private fun FailedStep(
    failure: CalibrationOutcome.NotEnoughGestures?,
    onEvent: (CalibrationEvent) -> Unit,
) {
    Text(
        stringResource(R.string.calibration_failed_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.error,
    )
    if (failure != null) {
        Text(
            pluralStringResource(R.plurals.calibration_failed, failure.found, failure.found, failure.required),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    Button(onClick = { onEvent(CalibrationEvent.Restart) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.calibration_restart))
    }
}

private const val PERCENT = 100

@PreviewLightDark
@Composable
private fun IntroPreview() {
    TapShotTheme(dynamicColor = false) {
        CalibrationScreen(CalibrationUiState(tapCount = TapCount.THREE), onEvent = {})
    }
}

@PreviewLightDark
@Composable
private fun GesturesPreview() {
    TapShotTheme(dynamicColor = false) {
        CalibrationScreen(CalibrationUiState(step = CalibrationStep.GESTURES, taps = 7, gestures = 3), onEvent = {})
    }
}

@PreviewLightDark
@Composable
private fun VerifyPreview() {
    TapShotTheme(dynamicColor = false) {
        CalibrationScreen(
            CalibrationUiState(
                step = CalibrationStep.VERIFY,
                verification = Verification(attempts = 3, successes = 2, required = 3),
            ),
            onEvent = {},
        )
    }
}
