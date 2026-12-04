package fr.babeuloula.tapshot.ui.about

import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.babeuloula.tapshot.ui.theme.TapShotTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** « À propos et confidentialité » (SPEC §4.2, §13), en anglais et en français. */
@RunWith(RobolectricTestRunner::class)
class AboutScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<String>()
    private val actions =
        AboutActions(
            onOpenRepository = { opened += "repository" },
            onOpenLanguage = { opened += "language" },
            onOpenDeveloperTools = { opened += "tools" },
        )

    @Test
    fun `shows the version, the license and links to the source code`() {
        show(AboutUiState(version = "1.2.3"))

        compose.onNodeWithText("TapShot 1.2.3").assertIsDisplayed()
        compose.onNodeWithText("Apache 2.0", substring = true).assertIsDisplayed()
        compose.onNodeWithText("See the source code").performClick()

        assertEquals(listOf("repository"), opened)
    }

    @Test
    fun `reminds what TapShot never does`() {
        show(AboutUiState(version = "1.0.0"))

        compose.onNodeWithText("no Internet access", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("never reads your screen", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `lists each permission and why`() {
        show(AboutUiState(version = "1.0.0"))

        compose.onNodeWithText("Vibration:", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Accessibility service", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("no permission needed", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `chooses the language of the app from Android 13`() {
        show(AboutUiState(version = "1.0.0"), sdkInt = Build.VERSION_CODES.TIRAMISU)

        compose.onNodeWithText("Choose the language of TapShot").performScrollTo().performClick()

        assertEquals(listOf("language"), opened)
    }

    @Test
    fun `follows the language of the phone before Android 13`() {
        show(AboutUiState(version = "1.0.0"), sdkInt = Build.VERSION_CODES.Q)

        compose.onNodeWithText("TapShot follows the language of the phone.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Choose the language of TapShot").assertDoesNotExist()
    }

    @Test
    fun `links to the developer tools only when the build has them`() {
        show(AboutUiState(version = "1.0.0", developerTools = "tools.Activity"))
        compose.onNodeWithText("Developer tools").performScrollTo().performClick()
        assertEquals(listOf("tools"), opened)
    }

    @Test
    fun `has no developer tools in a release`() {
        show(AboutUiState(version = "1.0.0", developerTools = null))

        compose.onNodeWithText("Developer tools").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `speaks French`() {
        show(AboutUiState(version = "1.0.0"))

        compose.onNodeWithText("À propos et confidentialité").assertIsDisplayed()
        compose.onNodeWithText("Logiciel libre sous licence Apache 2.0.").assertIsDisplayed()
        compose.onNodeWithText("n'a pas accès à Internet", substring = true).performScrollTo().assertIsDisplayed()
    }

    private fun show(
        state: AboutUiState,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ) {
        compose.setContent {
            TapShotTheme(dynamicColor = false) { AboutScreen(state, actions, sdkInt = sdkInt) }
        }
    }
}
