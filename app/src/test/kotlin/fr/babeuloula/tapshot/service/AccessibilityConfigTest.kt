package fr.babeuloula.tapshot.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Le service d'accessibilité est bridé (SPEC §0 règle 4, §5.5) : il ne lit pas l'écran, ne reçoit
 * aucun événement, et seul le système peut s'y lier. Chemins relatifs au module `:app`.
 */
class AccessibilityConfigTest {
    private val config = parse("src/main/res/xml/accessibility_service.xml").documentElement

    @Test
    fun `cannot read the content of the screen`() {
        assertEquals("false", config.android("canRetrieveWindowContent"))
    }

    @Test
    fun `listens to no accessibility event`() {
        assertNull(config.android("accessibilityEventTypes"))
        assertNull(config.android("packageNames"))
    }

    @Test
    fun `does not present itself as an accessibility tool and explains itself`() {
        assertEquals("false", config.android("isAccessibilityTool"))
        assertEquals("@string/a11y_service_description", config.android("description"))
        assertEquals("@string/a11y_service_summary", config.android("summary"))
    }

    @Test
    fun `only the system can bind the service`() {
        val services = parse("src/main/AndroidManifest.xml").getElementsByTagName("service")
        val service =
            (0 until services.length)
                .map { services.item(it) as Element }
                .single { it.android("name") == ".service.TapShotAccessibilityService" }

        assertEquals("android.permission.BIND_ACCESSIBILITY_SERVICE", service.android("permission"))
    }

    private fun Element.android(name: String): String? =
        getAttribute("android:$name").takeIf {
            hasAttribute("android:$name")
        }

    private fun parse(path: String) = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(path))
}
