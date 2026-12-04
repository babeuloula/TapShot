package fr.babeuloula.tapshot.data.device

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AndroidHapticFeedbackTest {
    @Suppress("DEPRECATION")
    private val vibrator = ApplicationProvider.getApplicationContext<Context>().getSystemService(Vibrator::class.java)

    @Test
    fun `plays the short predefined click`() {
        AndroidHapticFeedback(vibrator).gestureRecognized()

        assertTrue(shadowOf(vibrator).isVibrating)
        assertEquals(VibrationEffect.EFFECT_CLICK, shadowOf(vibrator).effectId)
    }

    @Test
    fun `stays silent on a device without vibrator`() {
        shadowOf(vibrator).setHasVibrator(false)

        AndroidHapticFeedback(vibrator).gestureRecognized()

        assertFalse(shadowOf(vibrator).isVibrating)
    }
}
