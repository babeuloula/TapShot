package fr.babeuloula.tapshot.debug.trace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import fr.babeuloula.tapshot.R
import fr.babeuloula.tapshot.domain.fixtures.trace.TraceScenario
import fr.babeuloula.tapshot.ui.theme.TapShotTheme

/**
 * Écran de l'enregistreur de traces (debug) : scénario, gestes attendus, démarrer / arrêter, partager.
 * Sans état : tout vient de [state], toute action part par [onEvent].
 */
@Composable
fun TraceRecorderScreen(
    state: TraceRecorderUiState,
    onEvent: (TraceRecorderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    KeepScreenOn(state.isRecording)
    Scaffold(modifier = modifier.fillMaxSize()) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.trace_title), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.trace_scenario), style = MaterialTheme.typography.titleMedium)
            ScenarioChoice(
                state.scenario,
                enabled = !state.isRecording,
            ) { onEvent(TraceRecorderEvent.SelectScenario(it)) }
            ExpectedGestures(state.expectedGestures, enabled = !state.isRecording) {
                onEvent(TraceRecorderEvent.ChangeExpectedGestures(it))
            }
            if (state.isRecording) {
                Text(stringResource(R.string.trace_samples, state.sampleCount))
                Button(onClick = { onEvent(TraceRecorderEvent.Stop) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.trace_stop))
                }
            } else {
                Button(onClick = { onEvent(TraceRecorderEvent.Start) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.trace_start))
                }
            }
            state.savedTrace?.let { name ->
                Text(stringResource(R.string.trace_saved, name, state.sampleCount))
                OutlinedButton(onClick = { onEvent(TraceRecorderEvent.Share) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.trace_share))
                }
            }
            ReplaySection(state, onEvent)
        }
    }
}

/** Rejeu d'une trace rangée dans la détection, à la place des vrais capteurs (SPEC §5.6). */
@Composable
private fun ReplaySection(
    state: TraceRecorderUiState,
    onEvent: (TraceRecorderEvent) -> Unit,
) {
    Text(stringResource(R.string.trace_replay_title), style = MaterialTheme.typography.titleMedium)
    val replaying = state.replaying
    if (replaying != null) {
        Text(stringResource(R.string.trace_replaying, replaying))
        Button(onClick = { onEvent(TraceRecorderEvent.StopReplay) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.trace_replay_stop))
        }
    } else if (state.traces.isEmpty()) {
        Text(stringResource(R.string.trace_replay_none))
    }
    state.traces.forEach { name ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = { onEvent(TraceRecorderEvent.Replay(name)) }, enabled = !state.isRecording) {
                Text(stringResource(R.string.trace_replay))
            }
        }
    }
}

@Composable
private fun ScenarioChoice(
    selected: TraceScenario,
    enabled: Boolean,
    onSelect: (TraceScenario) -> Unit,
) {
    Column(Modifier.selectableGroup()) {
        TraceScenario.entries.forEach { scenario ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = scenario == selected,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { onSelect(scenario) },
                        ).padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = scenario == selected, onClick = null, enabled = enabled)
                Text(stringResource(scenario.label), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun ExpectedGestures(
    count: Int,
    enabled: Boolean,
    onChange: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.trace_expected, count), modifier = Modifier.weight(1f))
        OutlinedButton(onClick = { onChange(count - 1) }, enabled = enabled && count > 0) { Text("−") }
        OutlinedButton(onClick = { onChange(count + 1) }, enabled = enabled) { Text("+") }
    }
}

/** Garde l'écran allumé pendant l'enregistrement : écran éteint, les capteurs s'arrêteraient. */
@Composable
private fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}

/** Libellé de chaque scénario. */
private val TraceScenario.label: Int
    get() =
        when (this) {
            TraceScenario.TWO_TAPS -> R.string.trace_scenario_two_taps
            TraceScenario.THREE_TAPS -> R.string.trace_scenario_three_taps
            TraceScenario.TYPING -> R.string.trace_scenario_typing
            TraceScenario.WALKING -> R.string.trace_scenario_walking
            TraceScenario.ON_TABLE -> R.string.trace_scenario_on_table
            TraceScenario.TAPPING_TABLE -> R.string.trace_scenario_tapping_table
            TraceScenario.POCKET -> R.string.trace_scenario_pocket
            TraceScenario.PICK_UP -> R.string.trace_scenario_pick_up
        }

@PreviewLightDark
@Composable
private fun TraceRecorderScreenPreview() {
    TapShotTheme(dynamicColor = false) {
        TraceRecorderScreen(
            TraceRecorderUiState(
                savedTrace = "three_taps-20261204-100000.csv",
                sampleCount = 4800,
            ),
            onEvent = {
            },
        )
    }
}
