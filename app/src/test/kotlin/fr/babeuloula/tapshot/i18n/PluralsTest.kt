package fr.babeuloula.tapshot.i18n

import fr.babeuloula.tapshot.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Vérifie que les pluriels suivent les règles de chaque langue (SPEC §9). */
@RunWith(RobolectricTestRunner::class)
class PluralsTest {
    @Test
    @Config(qualifiers = "en")
    fun `uses singular and plural forms in English`() {
        assertEquals("1 tap", tapCount(1))
        assertEquals("3 taps", tapCount(3))
    }

    @Test
    @Config(qualifiers = "fr")
    fun `treats zero and one as singular in French`() {
        assertEquals("0 tap", tapCount(0))
        assertEquals("1 tap", tapCount(1))
        assertEquals("2 taps", tapCount(2))
    }

    private fun tapCount(count: Int): String =
        RuntimeEnvironment
            .getApplication()
            .resources
            .getQuantityString(R.plurals.tap_count, count, count)
}
