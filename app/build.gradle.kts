// Module application : point d'entrée Android, UI, service d'accessibilité et assemblage DI (SPEC §5.4).
import fr.babeuloula.tapshot.buildlogic.AppVersion
import java.util.Properties

plugins {
    alias(libs.plugins.tapshot.android.application)
    alias(libs.plugins.tapshot.android.hilt)
    alias(libs.plugins.tapshot.android.compose)
    alias(libs.plugins.tapshot.android.robolectric)
    // Routes de navigation typées (@Serializable).
    alias(libs.plugins.kotlin.serialization)
}

// Numéro de version : le nombre de commits, pour qu'un nouveau build s'installe par-dessus l'ancien
// (ADR 0026). 1 si Git est absent ou si l'historique est tronqué (clone superficiel de la CI).
val commitCount: Int =
    AppVersion.codeFrom(
        providers
            .exec {
                commandLine("git", "rev-list", "--count", "HEAD")
                isIgnoreExitValue = true
            }.standardOutput.asText
            .get(),
    )

// Nom de version : le dernier tag Git vX.Y.Z (1.2.0 sur le tag, 1.2.0-dev.5 après), 0.0.0-dev sans
// tag (`AppVersion` de build-logic). Les tags de pré-version vX.Y.Z-dev.N ne comptent pas : ils
// nomment un build debug, pas une version.
val versionFromTag: String =
    AppVersion.nameFrom(
        providers
            .exec {
                commandLine("git", "describe", "--tags", "--long", "--match", "v[0-9]*", "--exclude", "v*-dev*")
                isIgnoreExitValue = true
            }.standardOutput.asText
            .get(),
    )

// Clé de signature des releases, hors dépôt (ADR 0026, docs/release.md) : `keystore.properties` à la
// racine, ignoré par Git (storeFile, storePassword, keyAlias, keyPassword). Sans lui, la release n'est
// pas signée : elle se construit (CI), mais ne s'installe pas.
val releaseKey: Properties? =
    rootProject
        .file("keystore.properties")
        .takeIf { it.isFile }
        ?.let { file -> Properties().apply { file.inputStream().use { load(it) } } }

android {
    namespace = "fr.babeuloula.tapshot"

    defaultConfig {
        applicationId = "fr.babeuloula.tapshot"
        versionCode = commitCount
        versionName = versionFromTag
    }

    signingConfigs {
        if (releaseKey != null) {
            create("release") {
                storeFile = file(releaseKey.getProperty("storeFile"))
                storePassword = releaseKey.getProperty("storePassword")
                keyAlias = releaseKey.getProperty("keyAlias")
                keyPassword = releaseKey.getProperty("keyPassword")
            }
        }
    }

    // Pas de bloc chiffré des dépendances dans l'APK (TS-35) : F-Droid le refuse, car seul Google peut le
    // lire. La liste des bibliothèques reste lisible dans gradle/libs.versions.toml.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            if (releaseKey != null) signingConfig = signingConfigs.getByName("release")
        }
    }
}

// Tests propres à la variante release (src/testRelease) : AGP 9 n'active les tests unitaires que pour
// debug. On les active pour release, en ne rejouant que les tests de src/testRelease : le reste de la
// suite tourne déjà en debug.
androidComponents {
    beforeVariants(selector().withBuildType("release")) {
        it.hostTests[com.android.build.api.variant.HostTestBuilder.UNIT_TEST_TYPE]?.enable = true
    }
}
tasks.matching { it.name == "testReleaseUnitTest" }.withType<Test>().configureEach {
    filter.includeTestsMatching("fr.babeuloula.tapshot.release.*")
}

dependencies {
    implementation(project(":domain"))
    // :data n'est utilisé que pour le câblage DI (règle vérifiée par le test d'architecture, TS-6).
    implementation(project(":data"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.core)

    // Format des traces et signaux du domaine pour les outils développeur (SPEC §10) : jamais en release.
    debugImplementation(testFixtures(project(":domain")))

    testImplementation(libs.junit4)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.test.core)
    // Tests Hilt sur la JVM : Robolectric fournit le framework Android.
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
    // Builders, fakes et FixedClock du domaine (SPEC §10).
    testImplementation(testFixtures(project(":domain")))
    // Activité hôte des tests Compose d'un écran seul (createComposeRule), debug seulement.
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
