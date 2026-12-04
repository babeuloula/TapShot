package fr.babeuloula.tapshot.data.device

import android.content.Context
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Collections

/**
 * Le vrai écran de l'émulateur, éteint puis rallumé par `input keyevent` : le moniteur suit ses
 * changements (SPEC §5.3). Noms en lowerCamelCase : le DEX n'accepte les espaces qu'à partir de l'API 30.
 */
@RunWith(AndroidJUnit4::class)
class AndroidScreenStateMonitorInstrumentedTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val powerManager = context.getSystemService(PowerManager::class.java)
    private val monitor = AndroidScreenStateMonitor(context, powerManager)

    @After
    fun wakeUp() {
        shell("input keyevent KEYCODE_WAKEUP")
    }

    @Test
    fun startsFromTheCurrentScreenState() =
        runBlocking {
            shell("input keyevent KEYCODE_WAKEUP")
            assertTrue(eventually { powerManager.isInteractive })

            assertEquals(true, monitor.isScreenOn().first())
        }

    @Test
    fun followsTheScreenTurningOffThenOn() =
        runBlocking {
            shell("input keyevent KEYCODE_WAKEUP")
            val states = Collections.synchronizedList(mutableListOf<Boolean>())
            val job = launch(Dispatchers.Default) { monitor.isScreenOn().collect { states += it } }
            assertTrue(eventually { states.isNotEmpty() })

            shell("input keyevent KEYCODE_SLEEP")
            assertTrue("Screen off not seen: $states", eventually { states.lastOrNull() == false })
            // Un réveil envoyé pendant la mise en veille de l'affichage peut être perdu par l'émulateur :
            // on attend la veille complète, puis on renvoie le réveil tant que l'écran ne s'allume pas.
            assertTrue(eventually { !powerManager.isInteractive })
            val woken =
                (1..WAKE_ATTEMPTS).any {
                    shell("input keyevent KEYCODE_WAKEUP")
                    eventually { states.lastOrNull() == true }
                }
            assertTrue("Screen on not seen: $states", woken)
            job.cancel()

            assertEquals(listOf(true, false, true), states.toList())
        }

    private fun shell(command: String) {
        val descriptor = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { it.readBytes() }
    }

    private fun eventually(condition: () -> Boolean): Boolean =
        runBlocking {
            runCatching {
                withTimeout(TIMEOUT_MS) {
                    while (!condition()) kotlinx.coroutines.delay(POLL_MS)
                }
            }.isSuccess
        }

    private companion object {
        const val TIMEOUT_MS = 5_000L
        const val POLL_MS = 100L

        /** Réveils envoyés au plus avant de conclure que l'écran ne se rallume pas. */
        const val WAKE_ATTEMPTS = 3
    }
}
