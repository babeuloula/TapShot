package fr.babeuloula.tapshot.ui.testzone

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.ui.theme.TapShotTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Chaque état de la zone de test (SPEC §4.5). */
@RunWith(RobolectricTestRunner::class)
class TestZoneScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `explains that no screenshot is taken`() {
        show(TestZoneUiState())

        compose.onNodeWithText("No screenshot is taken", substring = true).assertIsDisplayed()
        compose.onNodeWithText("0 gestures recognized").assertIsDisplayed()
    }

    @Test
    fun `shows the progress of the sequence`() {
        show(TestZoneUiState(tapCount = TapCount.THREE, progress = 2))

        compose.onNodeWithText("2/3").assertIsDisplayed()
    }

    @Test
    fun `shows a recognized gesture`() {
        show(
            TestZoneUiState(
                tapCount = TapCount.TWO,
                progress = 2,
                outcome = TestZoneOutcome.Recognized,
                recognized = 1,
            ),
        )

        compose.onNodeWithText("Gesture recognized").assertIsDisplayed()
        compose.onNodeWithText("1 gesture recognized").assertIsDisplayed()
    }

    @Test
    fun `names the gate that blocked the gesture`() {
        mapOf(
            GateId.IN_CALL to "Gesture blocked: a call is in progress",
            GateId.POCKET to "Gesture blocked: the phone is in a pocket",
            GateId.FLAT to "Gesture blocked: the phone lies flat",
            GateId.LOCK_SCREEN to "Gesture blocked: the screen is locked",
        ).forEach { (gate, text) ->
            show(TestZoneUiState(outcome = TestZoneOutcome.Blocked(gate)))

            compose.onNodeWithText(text).assertIsDisplayed()
        }
    }

    @Test
    fun `explains an abandoned sequence`() {
        show(TestZoneUiState(outcome = TestZoneOutcome.Abandoned))

        compose.onNodeWithText("Sequence abandoned", substring = true).assertIsDisplayed()
    }

    @Test
    fun `draws the signal only when asked`() {
        show(TestZoneUiState(showSignal = true, signal = listOf(0f, 5f, -3f, 0f)))
        compose.onNodeWithContentDescription("Signal of the Z axis").performScrollTo().assertIsDisplayed()

        show(TestZoneUiState(showSignal = false))
        compose.onNodeWithContentDescription("Signal of the Z axis").assertDoesNotExist()
    }

    private var state = androidx.compose.runtime.mutableStateOf(TestZoneUiState())
    private var composed = false

    private fun show(newState: TestZoneUiState) {
        state.value = newState
        if (!composed) {
            composed = true
            compose.setContent { TapShotTheme(dynamicColor = false) { TestZoneScreen(state.value) } }
        }
        compose.waitForIdle()
    }
}
