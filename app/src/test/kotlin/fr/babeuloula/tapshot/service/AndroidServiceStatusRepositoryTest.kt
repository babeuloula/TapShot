package fr.babeuloula.tapshot.service

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import fr.babeuloula.tapshot.domain.model.ServiceState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLooper

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AndroidServiceStatusRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val connection = AccessibilityConnection()
    private val repository = AndroidServiceStatusRepository(context, connection)
    private val service = ComponentName(context, TapShotAccessibilityService::class.java)

    @Test
    fun `finds the service in the enabled list, long or short form`() {
        assertTrue(isServiceEnabled("com.other/.Service:${service.flattenToString()}", service))
        assertTrue(isServiceEnabled(service.flattenToShortString(), service))
        assertFalse(isServiceEnabled("com.other/.Service", service))
        assertFalse(isServiceEnabled(null, service))
        assertFalse(isServiceEnabled("", service))
    }

    @Test
    fun `tells disabled, stopped and running apart`() =
        runTest {
            val states = mutableListOf<ServiceState>()
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) { repository.observeState().collect { states += it } }

            enableInSettings(true)
            connection.attach { true }
            connection.detach()
            enableInSettings(false)
            job.cancel()

            assertEquals(
                listOf(
                    ServiceState.DISABLED,
                    ServiceState.STOPPED,
                    ServiceState.RUNNING,
                    ServiceState.STOPPED,
                    ServiceState.DISABLED,
                ),
                states,
            )
        }

    @Test
    fun `reads the settings again on refresh`() =
        runTest {
            val states = mutableListOf<ServiceState>()
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) { repository.observeState().collect { states += it } }

            // Écrit sans prévenir l'observateur : seule la relecture demandée le voit.
            Settings.Secure.putString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                service.flattenToString(),
            )
            repository.refresh()
            job.cancel()

            assertEquals(ServiceState.STOPPED, states.last())
        }

    private fun enableInSettings(enabled: Boolean) {
        Settings.Secure.putString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            if (enabled) service.flattenToString() else "",
        )
        ShadowLooper.idleMainLooper()
    }
}
