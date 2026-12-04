package fr.babeuloula.tapshot

import android.app.Application
import android.graphics.Color
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import fr.babeuloula.tapshot.di.ServiceModule
import fr.babeuloula.tapshot.domain.fixtures.FakeServiceStatusRepository
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.port.ServiceStatusRepository
import fr.babeuloula.tapshot.domain.port.TestMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import javax.inject.Inject
import javax.xml.parsers.DocumentBuilderFactory

/**
 * `MainActivity` affiche l'interface Compose d'un bord à l'autre de l'écran, avec le retour prédictif,
 * et le parcours d'activation au premier lancement (SPEC §4.1), sur le vrai graphe Hilt où seul
 * l'état du service est simulé.
 */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
@UninstallModules(ServiceModule::class)
class MainActivityTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val service = FakeServiceStatusRepository(ServiceState.DISABLED)

    @BindValue
    @JvmField
    val serviceStatus: ServiceStatusRepository = service

    @Inject
    lateinit var testMode: TestMode

    @Test
    fun `guides the first launch through the activation, then moves on by itself once the service runs`() {
        exemptFromBatteryOptimization()
        composeRule.onNodeWithText("Turn on the TapShot service").assertIsDisplayed()

        service.state.value = ServiceState.RUNNING
        // La fin du parcours est enregistrée dans le vrai DataStore, hors du fil principal.
        composeRule.waitUntilExactlyOneExists(hasText("The gesture is active", substring = true), TIMEOUT_MS)

        composeRule.onNodeWithText("The gesture is active", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Turn on the TapShot service").assertDoesNotExist()
    }

    @Test
    fun `offers to exclude an optimized app from the battery optimization, a step the user can skip`() {
        // Le premier écran est choisi une fois : le service ne doit tourner qu'une fois l'activation affichée.
        composeRule.waitUntilExactlyOneExists(hasText("Turn on the TapShot service"), TIMEOUT_MS)
        service.state.value = ServiceState.RUNNING
        composeRule.waitUntilExactlyOneExists(hasText("Keep TapShot running (optional)"), TIMEOUT_MS)

        composeRule.onNodeWithText("Skip this step").performScrollTo().performClick()

        composeRule.onNodeWithText("The gesture is active", substring = true).assertIsDisplayed()
    }

    @Test
    fun `opens the calibration from home, in test mode until the user leaves it`() {
        hiltRule.inject()
        exemptFromBatteryOptimization()
        service.state.value = ServiceState.RUNNING
        composeRule.waitUntilExactlyOneExists(hasText("The gesture is active", substring = true), TIMEOUT_MS)

        composeRule.onNodeWithText("Calibrate the gesture").performScrollTo().performClick()

        composeRule.onNodeWithText("Start").assertIsDisplayed()
        assertTrue(runBlocking { testMode.isActive().first() })

        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithText("The gesture is active", substring = true).performScrollTo().assertIsDisplayed()
        assertFalse(runBlocking { testMode.isActive().first() })
    }

    private fun exemptFromBatteryOptimization() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(application.getSystemService(PowerManager::class.java))
            .setIgnoringBatteryOptimizations(application.packageName, true)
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

        // Le vrai DataStore écrit hors du fil principal ; 10 s laissent de la marge quand tous les tests
        // tournent en parallèle sur une machine chargée.
        const val TIMEOUT_MS = 10_000L
    }
}
