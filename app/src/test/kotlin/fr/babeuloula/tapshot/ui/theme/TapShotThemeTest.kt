package fr.babeuloula.tapshot.ui.theme

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/**
 * Vérifie les choix de couleurs, de typographie et de formes de `TapShotTheme`.
 *
 * Le thème est composé dans une `ComponentActivity` créée par Robolectric : ces tests lisent
 * seulement les valeurs fournies par `MaterialTheme`, sans interaction avec l'interface.
 */
@RunWith(RobolectricTestRunner::class)
class TapShotThemeTest {
    @Test
    fun `uses the light fallback palette when dynamic color is off`() {
        val colors = colorSchemeOf { TapShotTheme(darkTheme = false, dynamicColor = false, content = it) }

        assertEquals(LightColorScheme, colors)
    }

    @Test
    fun `uses the dark fallback palette when dynamic color is off`() {
        val colors = colorSchemeOf { TapShotTheme(darkTheme = true, dynamicColor = false, content = it) }

        assertEquals(DarkColorScheme, colors)
    }

    @Test
    fun `uses wallpaper based colors from Android 12`() {
        lateinit var expectedDark: ColorScheme
        lateinit var expectedLight: ColorScheme
        val dark =
            colorSchemeOf { content ->
                expectedDark = dynamicDarkColorScheme(LocalContext.current)
                TapShotTheme(darkTheme = true, content = content)
            }
        val light =
            colorSchemeOf { content ->
                expectedLight = dynamicLightColorScheme(LocalContext.current)
                TapShotTheme(darkTheme = false, content = content)
            }

        assertEquals(expectedDark.primary, dark.primary)
        assertEquals(expectedDark.surface, dark.surface)
        assertEquals(expectedLight.primary, light.primary)
        assertEquals(expectedLight.surface, light.surface)
    }

    @Test
    fun `falls back to the app palette before Android 12, even when dynamic color is asked`() {
        val light = colorSchemeOf { TapShotTheme(darkTheme = false, sdkInt = Build.VERSION_CODES.R, content = it) }
        val dark = colorSchemeOf { TapShotTheme(darkTheme = true, sdkInt = Build.VERSION_CODES.Q, content = it) }

        assertEquals(LightColorScheme, light)
        assertEquals(DarkColorScheme, dark)
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.Q])
    fun `renders with the fallback palette on Android 10`() {
        val colors = colorSchemeOf { TapShotTheme(darkTheme = false, content = it) }

        assertEquals(LightColorScheme, colors)
    }

    @Test
    fun `offers dynamic color from Android 12 only`() {
        assertFalse(supportsDynamicColor(Build.VERSION_CODES.Q))
        assertFalse(supportsDynamicColor(Build.VERSION_CODES.R))
        assertTrue(supportsDynamicColor(Build.VERSION_CODES.S))
        assertTrue(supportsDynamicColor(Build.VERSION_CODES.UPSIDE_DOWN_CAKE))
    }

    @Test
    @Config(qualifiers = "night")
    fun `follows the system dark mode by default`() {
        val colors = colorSchemeOf { TapShotTheme(dynamicColor = false, content = it) }

        assertEquals(DarkColorScheme, colors)
    }

    @Test
    @Config(qualifiers = "notnight")
    fun `follows the system light mode by default`() {
        val colors = colorSchemeOf { TapShotTheme(dynamicColor = false, content = it) }

        assertEquals(LightColorScheme, colors)
    }

    @Test
    fun `provides the app typography and shapes`() {
        lateinit var typography: Typography
        lateinit var shapes: Shapes
        compose {
            TapShotTheme {
                typography = MaterialTheme.typography
                shapes = MaterialTheme.shapes
            }
        }

        assertSame(TapShotTypography, typography)
        assertSame(TapShotShapes, shapes)
    }

    private fun colorSchemeOf(theme: @Composable (content: @Composable () -> Unit) -> Unit): ColorScheme {
        lateinit var colors: ColorScheme
        compose { theme { colors = MaterialTheme.colorScheme } }
        return colors
    }

    private fun compose(content: @Composable () -> Unit) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent(content = content)
        ShadowLooper.idleMainLooper()
    }
}
