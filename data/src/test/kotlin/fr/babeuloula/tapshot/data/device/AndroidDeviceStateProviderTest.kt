package fr.babeuloula.tapshot.data.device

import android.app.KeyguardManager
import android.content.Context
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import fr.babeuloula.tapshot.domain.model.DeviceState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AndroidDeviceStateProviderTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val keyguardManager = context.getSystemService(KeyguardManager::class.java)
    private val provider = AndroidDeviceStateProvider(audioManager, keyguardManager)

    @Test
    fun `sees a call or a ringing phone in the audio mode`() {
        listOf(
            AudioManager.MODE_RINGTONE,
            AudioManager.MODE_IN_CALL,
            AudioManager.MODE_IN_COMMUNICATION,
            AudioManager.MODE_CALL_SCREENING,
            AudioManager.MODE_CALL_REDIRECT,
            AudioManager.MODE_COMMUNICATION_REDIRECT,
        ).forEach { assertTrue("mode $it", isCallMode(it)) }
    }

    @Test
    fun `sees no call in the normal audio mode`() {
        assertFalse(isCallMode(AudioManager.MODE_NORMAL))
    }

    @Test
    fun `reads the call and the lock screen from Android`() {
        assertEquals(DeviceState(isInCall = false, isLocked = false), provider.current())

        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        shadowOf(keyguardManager).setKeyguardLocked(true)

        assertEquals(DeviceState(isInCall = true, isLocked = true), provider.current())
    }
}
