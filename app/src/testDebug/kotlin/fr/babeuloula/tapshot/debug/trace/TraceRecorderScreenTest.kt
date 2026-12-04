package fr.babeuloula.tapshot.debug.trace

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.babeuloula.tapshot.domain.fixtures.trace.TraceScenario
import fr.babeuloula.tapshot.ui.theme.TapShotTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TraceRecorderScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val events = mutableListOf<TraceRecorderEvent>()

    @Test
    fun `offers every scenario and starts a recording`() {
        show(TraceRecorderUiState())

        compose.onNodeWithText("Walking, phone in hand").performScrollTo().performClick()
        compose.onNodeWithText("Start recording").performScrollTo().performClick()

        assertEquals(listOf(TraceRecorderEvent.SelectScenario(TraceScenario.WALKING), TraceRecorderEvent.Start), events)
    }

    @Test
    fun `locks the scenario and counts the samples while recording`() {
        show(TraceRecorderUiState(isRecording = true, sampleCount = 1200))

        compose.onNodeWithText("Recording… 1200 samples").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("−").assertIsNotEnabled()
        compose.onNodeWithText("Stop and save").performScrollTo().performClick()

        assertEquals(listOf(TraceRecorderEvent.Stop), events)
    }

    @Test
    fun `offers to share the saved trace`() {
        show(TraceRecorderUiState(savedTrace = "walking-20261204-100000.csv", sampleCount = 400))

        compose.onNodeWithText("Saved walking-20261204-100000.csv (400 samples)").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Share the trace").performScrollTo().performClick()

        assertEquals(listOf(TraceRecorderEvent.Share), events)
    }

    @Test
    fun `replays a saved trace and goes back to the sensors`() {
        show(
            TraceRecorderUiState(
                traces = listOf("walking-20261204-100000.csv"),
                replaying = "walking-20261204-100000.csv",
            ),
        )

        compose
            .onNodeWithText(
                "Replaying walking-20261204-100000.csv instead of the sensors",
            ).performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Replay").performScrollTo().performClick()
        compose.onNodeWithText("Back to the real sensors").performScrollTo().performClick()

        assertEquals(
            listOf(TraceRecorderEvent.Replay("walking-20261204-100000.csv"), TraceRecorderEvent.StopReplay),
            events,
        )
    }

    private fun show(state: TraceRecorderUiState) {
        compose.setContent {
            TapShotTheme(
                dynamicColor = false,
            ) { TraceRecorderScreen(state, onEvent = { events += it }) }
        }
    }
}
