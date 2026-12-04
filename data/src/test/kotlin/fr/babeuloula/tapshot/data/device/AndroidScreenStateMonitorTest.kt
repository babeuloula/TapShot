package fr.babeuloula.tapshot.data.device

import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLooper

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AndroidScreenStateMonitorTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val powerManager = context.getSystemService(PowerManager::class.java)
    private val monitor = AndroidScreenStateMonitor(context, powerManager)

    @Test
    fun `starts from the current screen state then follows the screen broadcasts`() =
        runTest {
            shadowOf(powerManager).setIsInteractive(false)
            val states = mutableListOf<Boolean>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { monitor.isScreenOn().collect { states += it } }

            broadcast(Intent.ACTION_SCREEN_ON)
            broadcast(Intent.ACTION_SCREEN_ON)
            broadcast(Intent.ACTION_SCREEN_OFF)
            job.cancel()

            assertEquals(listOf(false, true, false), states)
        }

    @Test
    fun `stops listening when the collection stops`() =
        runTest {
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { monitor.isScreenOn().collect {} }
            assertEquals(1, receiversFor(Intent.ACTION_SCREEN_OFF))

            job.cancel()

            assertEquals(0, receiversFor(Intent.ACTION_SCREEN_OFF))
        }

    private fun broadcast(action: String) {
        context.sendBroadcast(Intent(action))
        ShadowLooper.idleMainLooper()
    }

    private fun receiversFor(action: String): Int =
        shadowOf(context as android.app.Application).registeredReceivers.count { it.intentFilter.hasAction(action) }
}
