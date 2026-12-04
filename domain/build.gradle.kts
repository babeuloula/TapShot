// Module domaine : Kotlin JVM pur, sans aucune dépendance Android (SPEC §5.1).
// Toute la logique de détection du geste y vit et se teste sans téléphone.
plugins {
    alias(libs.plugins.tapshot.jvm.library)
    // Signaux synthétiques et fixtures (src/testFixtures) partagés avec les tests de :data et :app (SPEC §10).
    // Propre à ce module : aucun autre ne publie de fixtures, d'où l'absence de convention.
    `java-test-fixtures`
}

dependencies {
    // Flow dans les signatures publiques des ports et des use cases : exposé en api.
    api(libs.kotlinx.coroutines.core)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.junit.jupiter.params)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    // Les fakes des ports (testFixtures) exposent des Flow et des MutableStateFlow.
    testFixturesApi(libs.kotlinx.coroutines.core)
}

// Régénère les traces synthétiques versionnées (SPEC §10) ; SyntheticTracesTest vérifie qu'elles sont à jour.
tasks.register<JavaExec>("generateSyntheticTraces") {
    group = "verification"
    description = "Writes the synthetic sensor traces into src/test/resources/traces."
    classpath = sourceSets["testFixtures"].runtimeClasspath
    mainClass.set("fr.babeuloula.tapshot.domain.fixtures.trace.SyntheticTracesKt")
    args(
        layout.projectDirectory
            .dir("src/test/resources/traces")
            .asFile.absolutePath,
    )
}
