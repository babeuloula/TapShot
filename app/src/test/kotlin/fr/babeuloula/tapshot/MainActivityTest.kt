package fr.babeuloula.tapshot

import android.app.Application
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import dagger.hilt.android.HiltAndroidApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** `MainActivity` affiche l'interface Compose d'un bord à l'autre de l'écran, avec le retour prédictif. */
@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `shows the app name and what it does`() {
        composeRule.onNodeWithText("TapShot").assertIsDisplayed()
        composeRule.onNodeWithText("Tap the back of your phone to take a screenshot.").assertIsDisplayed()
    }

    /**
     * `enableEdgeToEdge` rend la barre d'état transparente. La couleur n'est plus appliquée par
     * Android depuis l'API 35, mais les tests tournent sur l'API 34, où elle reste lisible.
     */
    @Suppress("DEPRECATION")
    @Test
    fun `draws behind transparent system bars`() {
        assertEquals(Color.TRANSPARENT, composeRule.activity.window.statusBarColor)
    }

    @Test
    fun `opts into predictive back`() {
        val application = parse(File(MANIFEST)).getElementsByTagName("application").item(0)

        assertEquals(
            "true",
            application.attributes.getNamedItem("android:enableOnBackInvokedCallback")?.nodeValue,
        )
    }

    @Test
    fun `is a component activity and the application is the root of the hilt graph`() {
        assertTrue(ComponentActivity::class.java.isAssignableFrom(MainActivity::class.java))
        assertTrue(Application::class.java.isAssignableFrom(TapShotApplication::class.java))
        assertTrue(TapShotApplication::class.java.isAnnotationPresent(HiltAndroidApp::class.java))
    }

    private fun parse(file: File) = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)

    private companion object {
        // Relatif au module :app, dossier de travail des tests unitaires Gradle.
        const val MANIFEST = "src/main/AndroidManifest.xml"
    }
}
