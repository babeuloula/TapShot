package fr.babeuloula.tapshot

import android.app.Application
import androidx.activity.ComponentActivity
import dagger.hilt.android.HiltAndroidApp
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests de fumée du module application. */
class MainActivityTest {
    @Test
    fun `main activity is a component activity`() {
        assertTrue(ComponentActivity::class.java.isAssignableFrom(MainActivity::class.java))
    }

    @Test
    fun `application is the root of the hilt graph`() {
        assertTrue(Application::class.java.isAssignableFrom(TapShotApplication::class.java))
        assertTrue(TapShotApplication::class.java.isAnnotationPresent(HiltAndroidApp::class.java))
    }
}
