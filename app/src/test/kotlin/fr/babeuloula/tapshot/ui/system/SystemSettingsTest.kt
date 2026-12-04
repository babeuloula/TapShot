package fr.babeuloula.tapshot.ui.system

import android.app.Application
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.net.Uri
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** Ouverture des écrans des réglages d'Android, avec repli quand un constructeur en a retiré un. */
@RunWith(RobolectricTestRunner::class)
class SystemSettingsTest {
    private val application = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `opens the requested settings screen in a new task`() {
        application.openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)

        val intent = shadowOf(application).nextStartedActivity
        assertEquals(Settings.ACTION_ACCESSIBILITY_SETTINGS, intent.action)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }

    @Test
    fun `opens the battery optimization list without asking for a permission`() {
        application.openBatteryOptimizationSettings()

        val intent = shadowOf(application).nextStartedActivity
        assertEquals(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS, intent.action)
        assertNull(intent.data)
    }

    @Test
    fun `opens the app info of TapShot`() {
        application.openAppDetails()

        val intent = shadowOf(application).nextStartedActivity
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, intent.action)
        assertEquals(Uri.fromParts("package", application.packageName, null), intent.data)
    }

    @Test
    fun `falls back to the general settings when the screen does not exist`() {
        shadowOf(application).checkActivities(true)
        val settings =
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply { packageName = "com.android.settings" }
            }
        shadowOf(application.packageManager).addResolveInfoForIntent(Intent(Settings.ACTION_SETTINGS), settings)

        application.openAppDetails()

        assertEquals(Settings.ACTION_SETTINGS, shadowOf(application).nextStartedActivity.action)
    }

    @Test
    fun `opens the language of TapShot`() {
        application.openAppLocaleSettings()

        val intent = shadowOf(application).nextStartedActivity
        assertEquals(Settings.ACTION_APP_LOCALE_SETTINGS, intent.action)
        assertEquals(Uri.fromParts("package", application.packageName, null), intent.data)
    }

    @Test
    fun `opens a web page in the browser`() {
        application.openWebPage("https://github.com/babeuloula/TapShot")

        val intent = shadowOf(application).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(Uri.parse("https://github.com/babeuloula/TapShot"), intent.data)
    }

    @Test
    fun `does nothing without a browser`() {
        shadowOf(application).checkActivities(true)

        application.openWebPage("https://github.com/babeuloula/TapShot")

        assertNull(shadowOf(application).nextStartedActivity)
    }
}
