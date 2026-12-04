package fr.babeuloula.tapshot.buildlogic

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Lecture des permissions demandées par un manifeste Android fusionné (SPEC §13).
 *
 * Seules les permissions **demandées** comptent (`uses-permission`, `uses-permission-sdk-23`) :
 * l'attribut `android:permission` d'un service (`BIND_ACCESSIBILITY_SERVICE`, `BIND_QUICK_SETTINGS_TILE`)
 * protège le composant et ne donne aucun droit à l'application.
 */
object ManifestPermissions {
    private const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"
    private val REQUEST_TAGS = listOf("uses-permission", "uses-permission-sdk-23")

    /** Permissions demandées par le manifeste [manifest], triées et sans doublon. */
    fun requested(manifest: File): List<String> {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val document = factory.newDocumentBuilder().parse(manifest)
        return REQUEST_TAGS
            .flatMap { tag ->
                val nodes = document.getElementsByTagName(tag)
                (0 until nodes.length).map { (nodes.item(it) as Element).getAttributeNS(ANDROID_NAMESPACE, "name") }
            }.distinct()
            .sorted()
    }

    /** Permissions de [requested] absentes de la liste blanche [allowed]. */
    fun unexpected(
        requested: List<String>,
        allowed: Collection<String>,
    ): List<String> = requested.filterNot { it in allowed }
}
