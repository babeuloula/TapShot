package fr.babeuloula.tapshot.ui.calibration

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.babeuloula.tapshot.domain.model.CalibrationOutcome
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.model.Verification
import fr.babeuloula.tapshot.ui.theme.TapShotTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Chaque étape de la calibration (SPEC §3.4, §4.3). */
@RunWith(RobolectricTestRunner::class)
class CalibrationScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val events = mutableListOf<CalibrationEvent>()

    @Test
    fun `explains the steps, shows the gesture and starts`() {
        show(CalibrationUiState(tapCount = TapCount.THREE))

        compose.onNodeWithText("hold the phone still for 3 seconds", substring = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Animation: 3 taps on the back of the phone").assertIsDisplayed()
        compose.onNodeWithText("No screenshot is taken", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Start").performScrollTo().performClick()

        assertEquals(listOf(CalibrationEvent.Start), events)
    }

    @Test
    fun `asks to hold the phone still`() {
        show(CalibrationUiState(step = CalibrationStep.STILL, stillProgress = 0.5))

        compose.onNodeWithText("Hold the phone still").assertIsDisplayed()
    }

    @Test
    fun `counts the taps and the gestures live`() {
        show(CalibrationUiState(step = CalibrationStep.GESTURES, tapCount = TapCount.TWO, taps = 7, gestures = 4))

        compose.onNodeWithText("Do the gesture, 2 taps on the back, 5 times").assertIsDisplayed()
        compose.onNodeWithText("7 taps detected").assertIsDisplayed()
        compose.onNodeWithText("Gesture 4 of 5").assertIsDisplayed()
        compose.onNodeWithContentDescription("Animation: 2 taps on the back of the phone").assertIsDisplayed()
    }

    @Test
    fun `a single tap is singular`() {
        show(CalibrationUiState(step = CalibrationStep.GESTURES, taps = 1, gestures = 1))

        compose.onNodeWithText("1 tap detected").assertIsDisplayed()
    }

    @Test
    fun `checks the calibration, without saving before the attempts are done`() {
        show(CalibrationUiState(step = CalibrationStep.VERIFY, verification = Verification(1, 1, 3)))

        compose.onNodeWithText("Do the gesture 3 times.").assertIsDisplayed()
        compose.onNodeWithText("1 of 1 attempts recognized").assertIsDisplayed()
        compose.onNodeWithText("Save").assertDoesNotExist()
        compose.onNodeWithText("Start again").performScrollTo().performClick()

        assertEquals(listOf(CalibrationEvent.Restart), events)
    }

    @Test
    fun `shows the success rate, then saves`() {
        show(CalibrationUiState(step = CalibrationStep.VERIFY, verification = Verification(3, 2, 3)))

        compose.onNodeWithText("Success rate: 67%").assertIsDisplayed()
        compose.onNodeWithText("Some attempts were missed", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Save").performScrollTo().performClick()

        assertEquals(listOf(CalibrationEvent.Save), events)
    }

    @Test
    fun `a perfect check needs no advice`() {
        show(CalibrationUiState(step = CalibrationStep.VERIFY, verification = Verification(3, 3, 3)))

        compose.onNodeWithText("Success rate: 100%").assertIsDisplayed()
        compose.onNodeWithText("Some attempts were missed", substring = true).assertDoesNotExist()
    }

    @Test
    fun `explains a failure and starts again`() {
        show(
            CalibrationUiState(
                step = CalibrationStep.FAILED,
                failure = CalibrationOutcome.NotEnoughGestures(found = 1, required = 3),
            ),
        )

        compose.onNodeWithText("Not enough gestures recognized").assertIsDisplayed()
        compose.onNodeWithText("1 complete gesture out of the 3 needed", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Start again").performScrollTo().performClick()

        assertEquals(listOf(CalibrationEvent.Restart), events)
    }

    private fun show(state: CalibrationUiState) {
        compose.setContent {
            TapShotTheme(dynamicColor = false) {
                CalibrationScreen(state, onEvent = { events += it })
            }
        }
    }
}
