// Module domaine : Kotlin JVM pur, sans aucune dépendance Android (SPEC §5.1).
// Toute la logique de détection du geste y vit et se teste sans téléphone.
plugins {
    alias(libs.plugins.tapshot.jvm.library)
}

dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
