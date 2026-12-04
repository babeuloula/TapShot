package fr.babeuloula.tapshot.buildlogic

import org.gradle.api.GradleException
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.File

/**
 * Vérifie la liste blanche des permissions (SPEC §13) sur des manifestes fusionnés d'exemple :
 * permissions demandées lues, protections de services ignorées, permission en trop refusée.
 */
class ManifestPermissionsTest {
    @TempDir
    lateinit var dir: File

    @Test
    fun `reads requested permissions, sdk 23 ones included, sorted and without duplicates`() {
        val manifest =
            manifest(
                """
                <uses-permission android:name="android.permission.VIBRATE" />
                <uses-permission-sdk-23 android:name="android.permission.INTERNET" />
                <uses-permission android:name="android.permission.VIBRATE" />
                """,
            )

        assertEquals(
            listOf("android.permission.INTERNET", "android.permission.VIBRATE"),
            ManifestPermissions.requested(manifest),
        )
    }

    @Test
    fun `ignores permissions that only protect a component`() {
        val manifest =
            manifest(
                """
                <application>
                    <service android:name=".Tile" android:permission="android.permission.BIND_QUICK_SETTINGS_TILE" />
                    <service android:name=".A11y" android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE" />
                </application>
                """,
            )

        assertEquals(emptyList<String>(), ManifestPermissions.requested(manifest))
    }

    @Test
    fun `lists requested permissions outside the allowlist`() {
        val unexpected =
            ManifestPermissions.unexpected(
                requested = listOf("android.permission.INTERNET", "android.permission.VIBRATE"),
                allowed = ProjectConfig.ALLOWED_PERMISSIONS,
            )

        assertEquals(listOf("android.permission.INTERNET"), unexpected)
    }

    @Test
    fun `allows only vibration`() {
        assertEquals(listOf("android.permission.VIBRATE"), ProjectConfig.ALLOWED_PERMISSIONS)
    }

    @Test
    fun `the check fails and names every permission in excess`() {
        val task =
            checkTask(
                manifest(
                    """
                    <uses-permission android:name="android.permission.INTERNET" />
                    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
                    <uses-permission android:name="android.permission.VIBRATE" />
                    """,
                ),
            )

        val error = assertThrows<GradleException> { task.check() }

        assertTrue("  - android.permission.INTERNET" in error.message.orEmpty(), error.message)
        assertTrue("  - android.permission.POST_NOTIFICATIONS" in error.message.orEmpty(), error.message)
        assertTrue("VIBRATE\n" !in error.message.orEmpty(), error.message)
    }

    @Test
    fun `the check passes and reports the requested permissions when all are allowed`() {
        val task = checkTask(manifest("""<uses-permission android:name="android.permission.VIBRATE" />"""))

        task.check()

        assertEquals("android.permission.VIBRATE\n", task.report.get().asFile.readText())
    }

    private fun checkTask(manifest: File): CheckManifestPermissionsTask {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        return project.tasks.register("check", CheckManifestPermissionsTask::class.java).get().apply {
            mergedManifest.set(manifest)
            allowedPermissions.set(ProjectConfig.ALLOWED_PERMISSIONS)
            report.set(File(dir, "report.txt"))
        }
    }

    private fun manifest(body: String): File =
        File(dir, "AndroidManifest.xml").apply {
            writeText(
                """
                <?xml version="1.0" encoding="utf-8"?>
                <manifest xmlns:android="http://schemas.android.com/apk/res/android" package="fr.example">
                $body
                </manifest>
                """.trimIndent(),
            )
        }
}
