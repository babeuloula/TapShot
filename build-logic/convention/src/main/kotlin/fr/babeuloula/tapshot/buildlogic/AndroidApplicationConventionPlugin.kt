package fr.babeuloula.tapshot.buildlogic

import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * Convention du module application : SDK, JVM et API cible, et liste blanche des permissions du
 * manifeste fusionné de la release (SPEC §13), vérifiée par la tâche `quality`.
 */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")
            val android = extensions.getByType(ApplicationExtension::class.java)
            configureKotlinAndroid(android)
            android.defaultConfig.targetSdk = ProjectConfig.TARGET_SDK
            registerReleasePermissionsCheck()
        }
    }

    /** `checkReleaseManifestPermissions` lit le manifeste fusionné de la release ; `quality` en dépend. */
    private fun Project.registerReleasePermissionsCheck() {
        val check =
            tasks.register(PERMISSIONS_CHECK_TASK, CheckManifestPermissionsTask::class.java) {
                group = "verification"
                description = "Fails if the merged release manifest requests a permission outside the allowlist."
                allowedPermissions.set(ProjectConfig.ALLOWED_PERMISSIONS)
                report.set(layout.buildDirectory.file("reports/permissions/release.txt"))
            }
        val components = extensions.getByType(ApplicationAndroidComponentsExtension::class.java)
        components.onVariants(components.selector().withBuildType("release")) { variant ->
            check.configure { mergedManifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST)) }
        }
        tasks.named(QualityConventionPlugin.QUALITY_TASK).configure { dependsOn(check) }
    }

    internal companion object {
        /** Vérification des permissions de la release, lancée par `quality`. */
        const val PERMISSIONS_CHECK_TASK: String = "checkReleaseManifestPermissions"
    }
}
