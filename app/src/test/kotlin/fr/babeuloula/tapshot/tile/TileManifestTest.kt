package fr.babeuloula.tapshot.tile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** La tuile est déclarée pour le système seul, sans permission demandée (SPEC §4, point 5, §13). */
class TileManifestTest {
    private val service: Element =
        DocumentBuilderFactory
            .newInstance()
            .newDocumentBuilder()
            .parse(File(MANIFEST))
            .getElementsByTagName("service")
            .let { services -> (0 until services.length).map { services.item(it) as Element } }
            .single { it.getAttribute("android:name") == ".tile.TapShotTileService" }

    @Test
    fun `only the system can bind the tile`() {
        assertEquals("android.permission.BIND_QUICK_SETTINGS_TILE", service.getAttribute("android:permission"))
        assertEquals("true", service.getAttribute("android:exported"))
    }

    @Test
    fun `answers the quick settings tile action, with an icon and a name`() {
        val action = service.getElementsByTagName("action").item(0) as Element

        assertEquals("android.service.quicksettings.action.QS_TILE", action.getAttribute("android:name"))
        assertEquals("@drawable/ic_tile", service.getAttribute("android:icon"))
        assertNotNull(service.getAttribute("android:label").takeIf { it.isNotEmpty() })
    }

    @Test
    fun `is announced as a switch`() {
        val meta = service.getElementsByTagName("meta-data").item(0) as Element

        assertEquals("android.service.quicksettings.TOGGLEABLE_TILE", meta.getAttribute("android:name"))
        assertEquals("true", meta.getAttribute("android:value"))
    }

    private companion object {
        // Relatif au module :app, dossier de travail des tests unitaires Gradle.
        const val MANIFEST = "src/main/AndroidManifest.xml"
    }
}
