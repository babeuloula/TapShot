package fr.babeuloula.tapshot.ui.testzone

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.babeuloula.tapshot.R
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.ui.theme.TapShotTheme
import kotlin.math.abs

/** Zone de test reliée à son ViewModel : détection et mode test tant que l'écran est au premier plan. */
@Composable
fun TestZoneRoute(viewModel: TestZoneViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        viewModel.onEvent(TestZoneEvent.Started)
        onStopOrDispose { viewModel.onEvent(TestZoneEvent.Stopped) }
    }
    TestZoneScreen(state)
}

/**
 * Zone de test (SPEC §4.5) : un point par tap de la séquence, la progression, l'issue du geste et, en
 * debug, le signal Z. Sans état : tout vient de [state].
 */
@Composable
fun TestZoneScreen(
    state: TestZoneUiState,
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
            Text(stringResource(R.string.test_zone_title), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.test_zone_intro), style = MaterialTheme.typography.bodyLarge)
            SequenceDots(state.tapCount, state.progress)
            Text(
                stringResource(R.string.test_zone_progress, state.progress, state.tapCount.taps),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            state.outcome?.let { Outcome(it) }
            Text(
                pluralStringResource(R.plurals.test_zone_recognized_count, state.recognized, state.recognized),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (state.showSignal) SignalGraph(state.signal)
        }
    }
}

/** Un point par tap du geste, allumé quand le tap compte dans la séquence en cours. */
@Composable
private fun SequenceDots(
    tapCount: TapCount,
    progress: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
    ) {
        repeat(tapCount.taps) { index ->
            val lit = index < progress
            Box(
                Modifier
                    .size(DOT)
                    .background(
                        if (lit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        CircleShape,
                    ),
            )
        }
    }
}

@Composable
private fun Outcome(outcome: TestZoneOutcome) {
    val (text, color) =
        when (outcome) {
            TestZoneOutcome.Recognized -> {
                stringResource(R.string.test_zone_recognized) to MaterialTheme.colorScheme.primary
            }

            is TestZoneOutcome.Blocked -> {
                stringResource(R.string.test_zone_blocked, stringResource(outcome.gate.label)) to
                    MaterialTheme.colorScheme.error
            }

            TestZoneOutcome.Abandoned -> {
                stringResource(R.string.test_zone_abandoned) to MaterialTheme.colorScheme.onSurfaceVariant
            }
        }
    Text(text, style = MaterialTheme.typography.titleLarge, color = color)
}

/** Mini graphe du signal Z filtré (debug), centré sur zéro, à l'échelle de sa plus grande valeur. */
@Composable
private fun SignalGraph(signal: List<Float>) {
    val description = stringResource(R.string.test_zone_signal_description)
    val line = MaterialTheme.colorScheme.primary
    val axis = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(GRAPH_HEIGHT)
                .semantics { contentDescription = description },
    ) {
        val middle = size.height / 2
        drawLine(axis, Offset(0f, middle), Offset(size.width, middle))
        if (signal.size < 2) return@Canvas
        val scale = middle / maxOf(signal.maxOf { abs(it) }, MIN_SCALE)
        val step = size.width / (signal.size - 1)
        val path = Path()
        signal.forEachIndexed { index, z ->
            val point = Offset(index * step, middle - z * scale)
            if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
        }
        drawPath(path, line, style = Stroke(width = STROKE))
    }
}

/** Libellé de chaque garde-fou, dans une phrase « Geste bloqué : … ». */
private val GateId.label: Int
    get() =
        when (this) {
            GateId.IN_CALL -> R.string.gate_in_call
            GateId.POCKET -> R.string.gate_pocket
            GateId.FLAT -> R.string.gate_flat
            GateId.LOCK_SCREEN -> R.string.gate_lock_screen
        }

private val DOT = 28.dp
private val GRAPH_HEIGHT = 120.dp
private const val STROKE = 3f

/** Échelle minimale du graphe, en m/s² : le bruit seul n'occupe pas toute la hauteur. */
private const val MIN_SCALE = 2f

/** Un tap au milieu d'un signal calme, pour l'aperçu : des valeurs d'exemple, pas des seuils. */
@Suppress("MagicNumber")
private val PREVIEW_SIGNAL = listOf(0f, 0.1f, -0.1f, 0f, 6f, -4f, 2.5f, -1.5f, 0.8f, -0.3f, 0.1f, 0f, -0.1f, 0f)

@PreviewLightDark
@Composable
private fun TestZonePreview() {
    TapShotTheme(dynamicColor = false) {
        TestZoneScreen(
            TestZoneUiState(
                tapCount = TapCount.THREE,
                progress = 3,
                outcome = TestZoneOutcome.Blocked(GateId.POCKET),
                recognized = 2,
                showSignal = true,
                signal = PREVIEW_SIGNAL,
            ),
        )
    }
}
