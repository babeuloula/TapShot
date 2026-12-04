package fr.babeuloula.tapshot.data.device

import android.content.Context
import android.os.PowerManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AndroidBatteryOptimizationStatusTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val powerManager = context.getSystemService(PowerManager::class.java)
    private val status = AndroidBatteryOptimizationStatus(powerManager, context)

    @Test
    fun `reads whether Android exempts this app from the battery optimization`() {
        assertFalse(status.isExempt())

        shadowOf(powerManager).setIgnoringBatteryOptimizations(context.packageName, true)

        assertTrue(status.isExempt())
    }

    @Test
    fun `the exemption of another app does not count`() {
        shadowOf(powerManager).setIgnoringBatteryOptimizations("com.example.other", true)

        assertFalse(status.isExempt())
    }
}
