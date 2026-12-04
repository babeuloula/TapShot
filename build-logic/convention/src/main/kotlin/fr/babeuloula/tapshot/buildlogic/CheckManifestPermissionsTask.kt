package fr.babeuloula.tapshot.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * Fait échouer le build si le manifeste fusionné demande une permission hors de la liste blanche
 * (SPEC §0 règle 3, §13), y compris une permission ajoutée par une bibliothèque.
 *
 * Le rapport écrit en sortie (les permissions demandées) rend la tâche « à jour » tant que le
 * manifeste et la liste blanche ne changent pas.
 */
@CacheableTask
abstract class CheckManifestPermissionsTask : DefaultTask() {
    /** Manifeste fusionné de la variante vérifiée. */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mergedManifest: RegularFileProperty

    /** Permissions autorisées (`android.permission.VIBRATE`…). */
    @get:Input
    abstract val allowedPermissions: ListProperty<String>

    /** Liste des permissions demandées, une par ligne. */
    @get:OutputFile
    abstract val report: RegularFileProperty

    /** Vérifie le manifeste et écrit le rapport, ou échoue en listant les permissions en trop. */
    @TaskAction
    fun check() {
        val manifest = mergedManifest.get().asFile
        val requested = ManifestPermissions.requested(manifest)
        val unexpected = ManifestPermissions.unexpected(requested, allowedPermissions.get())
        if (unexpected.isNotEmpty()) {
            throw GradleException(
                buildString {
                    appendLine("The merged manifest requests permissions outside the allowlist (SPEC §13):")
                    unexpected.forEach { appendLine("  - $it") }
                    appendLine("Allowed: ${allowedPermissions.get().joinToString()}.")
                    append("Remove it, or strip a library's one with tools:node=\"remove\" and an ADR. Manifest: $manifest")
                },
            )
        }
        report.get().asFile.writeText(requested.joinToString(separator = "\n", postfix = "\n"))
    }
}
