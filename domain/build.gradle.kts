// Module domaine : Kotlin JVM pur, sans aucune dépendance Android (SPEC §5.1).
// Toute la logique de détection du geste y vit et se teste sans téléphone.
plugins {
    alias(libs.plugins.tapshot.jvm.library)
    // Signaux synthétiques et fixtures (src/testFixtures) partagés avec les tests de :data et :app (SPEC §10).
    // Propre à ce module : aucun autre ne publie de fixtures, d'où l'absence de convention.
    `java-test-fixtures`
}

dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.junit.jupiter.params)
    testRuntimeOnly(libs.junit.platform.launcher)
}
